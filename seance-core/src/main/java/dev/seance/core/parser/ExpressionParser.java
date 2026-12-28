package dev.seance.core.parser;

import java.math.BigDecimal;
import java.util.Optional;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.And;
import dev.seance.core.ast.BinOp;
import dev.seance.core.ast.BinaryOp;
import dev.seance.core.ast.Condition;
import dev.seance.core.ast.ConditionNameTest;
import dev.seance.core.ast.EvaluateSubject;
import dev.seance.core.ast.Expression;
import dev.seance.core.ast.Identifier;
import dev.seance.core.ast.Not;
import dev.seance.core.ast.NumberLiteral;
import dev.seance.core.ast.Or;
import dev.seance.core.ast.RelOp;
import dev.seance.core.ast.Relational;
import dev.seance.core.ast.Sign;
import dev.seance.core.ast.SignCondition;
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.ast.UnaryMinus;
import dev.seance.core.ast.WhenObject;
import dev.seance.core.lexer.Token;
import dev.seance.core.lexer.TokenType;

/**
 * Arithmetic expressions (Req 12) and conditions (Req 13), one method per precedence level.
 *
 * <p>Nesting is bounded so that hostile input cannot overflow the stack here or in later tree walks:
 * parentheses nest at most {@value #MAX_PAREN_DEPTH} levels (Req 12.7), and the recursion / tree depth of
 * one expression or condition is limited to {@value #MAX_TREE_DEPTH}.
 *
 * <p>An abbreviated condition ({@code A = 1 OR 2}) is expanded while it is read: the parser remembers the subject
 * and the operator of the last full relation. The rules are those of probes S6 to S6c. A list of values in parentheses
 * ({@code A = (1 OR 2)}) is expanded in the same way (probe S6g).
 */
final class ExpressionParser {

    static final int MAX_PAREN_DEPTH = 100;
    static final int MAX_TREE_DEPTH = 250;
    /** Tokens of subjects that abbreviations may repeat, so that a short source cannot grow without bound. */
    static final int MAX_REPEATED_TOKENS = 500;
    static final int MAX_REPEATED_TOKENS_IN_PROGRAM = 5_000;

    private final TokenCursor c;
    private int parenDepth;
    private int recursion;

    ExpressionParser(TokenCursor cursor) {
        this.c = cursor;
    }

    /** Parsed node plus its tree depth. */
    private record E(Expression node, int depth) {
    }

    private record C(Condition node, int depth) {
    }

    // ------------------------------------------------------------------ expressions

    Expression expression() {
        return addExpr().node;
    }

    private E addExpr() {
        E left = mulExpr();
        while (c.atOperator("+") || c.atOperator("-")) {
            Token op = c.advance();
            E right = mulExpr();
            left = node(new BinaryOp(op.text().equals("+") ? BinOp.ADD : BinOp.SUB, left.node, right.node),
                    Math.max(left.depth, right.depth) + 1, op);
        }
        return left;
    }

    private E mulExpr() {
        E left = unaryExpr();
        while (c.atOperator("*") || c.atOperator("/")) {
            Token op = c.advance();
            E right = unaryExpr();
            left = node(new BinaryOp(op.text().equals("*") ? BinOp.MUL : BinOp.DIV, left.node, right.node),
                    Math.max(left.depth, right.depth) + 1, op);
        }
        return left;
    }

    private E unaryExpr() {
        if (c.atOperator("-")) {
            Token minus = c.advance();
            enter(minus);
            try {
                // GnuCOBOL binds unary minus tighter than ** (probe N18c): - X ** 2 is (- X) ** 2.
                E operand = primary();
                E negated = node(new UnaryMinus(operand.node), operand.depth + 1, minus);
                return powerTail(negated);
            } finally {
                recursion--;
            }
        }
        return powerExpr();
    }

    private E powerExpr() {
        return powerTail(primary());
    }

    private E powerTail(E base) {
        if (c.atOperator("**")) {
            Token op = c.advance();
            enter(op);
            try {
                E exponent = unaryExpr(); // right-associative
                return node(new BinaryOp(BinOp.POW, base.node, exponent.node),
                        Math.max(base.depth, exponent.depth) + 1, op);
            } finally {
                recursion--;
            }
        }
        return base;
    }

    private E primary() {
        Token t = c.peek();
        switch (t.type()) {
            case NUMERIC_LITERAL -> {
                c.advance();
                return new E(numberLiteral(t), 1);
            }
            case ALPHANUMERIC_LITERAL -> {
                c.advance();
                return new E(new StringLiteral(t.text(), t.line(), t.column()), 1);
            }
            case OPERATOR -> {
                if (t.isOperator("(")) {
                    Token open = c.advance();
                    openParen(open);
                    try {
                        E inner = addExpr();
                        expectClose(open);
                        return inner;
                    } finally {
                        closeParen();
                    }
                }
                throw c.expected("an operand (identifier, literal or '(')");
            }
            case WORD -> {
                if (t.isWord("FUNCTION")) {
                    throw TokenCursor.unsupported(t, "FUNCTION", "FUNCTION (intrinsic functions)");
                }
                if (StatementSupport.atFigurative(c)) {
                    return new E(StatementSupport.figurative(c), 1);
                }
                if (Keywords.UNSUPPORTED_FIGURATIVES.contains(t.text())) {
                    throw TokenCursor.unsupported(t, t.text(), "The figurative constant " + t.text());
                }
                if (Keywords.isReserved(t.text())) {
                    throw c.expected("an operand (identifier, literal or '(')");
                }
                return new E(StatementSupport.identifier(c), 1);
            }
            default -> throw c.expected("an operand (identifier, literal or '(')");
        }
    }

    static NumberLiteral numberLiteral(Token t) {
        return new NumberLiteral(new BigDecimal(t.text()), t.line(), t.column(), t.raw());
    }

    // ------------------------------------------------------------------ conditions

    /** What the next abbreviated condition can refer to. */
    private enum Carry {
        /** No relation came before it. */
        NONE,
        RELATION,
        /** A relation came before it, but on the other side of a parenthesis. */
        BLOCKED
    }

    private Carry carry = Carry.NONE;
    private E carriedSubject;
    /** Includes the NOT of the relation: {@code A NOT = 1 AND 2} carries {@code NOT =}. */
    private RelOp carriedOp;
    private int subjectTokens;
    private int repeatedTokens;
    private int repeatedTokensInProgram;

    Condition condition() {
        carry = Carry.NONE;
        repeatedTokens = 0;
        return orCond().node;
    }

    private C orCond() {
        return orTail(andCond(false));
    }

    private C orTail(C first) {
        C left = first;
        while (c.atWord("OR")) {
            Token op = c.advance();
            C right = andCond(true);
            left = cnode(new Or(left.node, right.node), Math.max(left.depth, right.depth) + 1, op);
        }
        return left;
    }

    /** @param afterConnective true when this AND-chain directly follows OR */
    private C andCond(boolean afterConnective) {
        return andTail(notCond(afterConnective));
    }

    private C andTail(C first) {
        C left = first;
        while (c.atWord("AND")) {
            Token op = c.advance();
            C right = notCond(true);
            left = cnode(new And(left.node, right.node), Math.max(left.depth, right.depth) + 1, op);
        }
        return left;
    }

    /** Whether the simple condition parsed last had a NOT of its own; a NOT in front of it is then an error. */
    private boolean lastSimpleHadNot;

    /** Whether the condition parsed last was only an object, as in {@code A = 1 OR 2}. */
    private boolean lastWasObject;

    /** @param afterConnective true right after AND / OR, where a condition may be abbreviated */
    private C notCond(boolean afterConnective) {
        if (c.atWord("NOT") && !startsRelationalOperator(1)) {
            Token not = c.advance();
            if (c.atWord("NOT")) {
                throw c.expected("a condition after NOT");
            }
            if (c.atWord("IS")) {
                throw abbreviated(not, "with NOT IS are");
            }
            if (StatementSupport.atZero(c)) {
                // GnuCOBOL reads these two words as the end of a sign condition (probe S16).
                throw TokenCursor.unsupported(not, "NOT ZERO", "NOT in front of a comparison that starts with ZERO"
                        + " (GnuCOBOL misreads it; use parentheses, NOT (ZERO = A), or put the item first)");
            }
            enter(not);
            try {
                lastSimpleHadNot = false;
                C inner = condPrimary(afterConnective);
                if (lastWasObject && inner.node instanceof Relational r) {
                    lastWasObject = false;
                    return new C(new Relational(r.left(), negate(r.op()), r.right()), inner.depth);
                }
                if (lastSimpleHadNot) {
                    throw new ParseException("NOT cannot precede a condition that has its own NOT; GnuCOBOL rejects it. "
                            + "Use parentheses: NOT (A NOT = B)", not.line(), not.column());
                }
                return cnode(new Not(inner.node), inner.depth + 1, not);
            } finally {
                recursion--;
            }
        }
        return condPrimary(afterConnective);
    }

    private C condPrimary(boolean afterConnective) {
        Token t = c.peek();
        lastWasObject = false;
        if ((afterConnective || carry == Carry.BLOCKED) && startsWithoutSubject()) {
            return withoutSubject(t);
        }
        if (t.isOperator("(") && parenthesizedCondition()) {
            Token open = c.advance();
            openParen(open);
            try {
                blockCarry();
                C inner = orCond();
                expectClose(open);
                blockCarry();
                lastSimpleHadNot = false;
                lastWasObject = false;
                return inner;
            } finally {
                closeParen();
            }
        }
        if (t.type() == TokenType.WORD && c.isConditionName(t.text())) {
            lastSimpleHadNot = false;
            return new C(new ConditionNameTest(StatementSupport.identifier(c)), 1);
        }
        int start = c.position();
        E left = addExpr();
        return simpleCondition(left, t, c.position() - start, afterConnective);
    }

    /** GnuCOBOL carries nothing reliably across a parenthesis (probe S6c), so an abbreviation there is rejected. */
    private void blockCarry() {
        if (carry == Carry.RELATION) {
            carry = Carry.BLOCKED;
        }
    }

    private void carry(E subject, int tokens, RelOp op) {
        carry = Carry.RELATION;
        carriedSubject = subject;
        subjectTokens = tokens;
        carriedOp = op;
    }

    /** Checks that an abbreviated condition at {@code t} has something to refer to. */
    private void useCarry(Token t) {
        if (carry == Carry.NONE) {
            throw new ParseException("An abbreviated condition needs a comparison with a subject before it"
                    + " (A = 1 OR 2)", t.line(), t.column());
        }
        if (carry == Carry.BLOCKED) {
            throw abbreviated(t, "next to a parenthesis are");
        }
        repeatSubject(t);
    }

    private void repeatSubject(Token t) {
        if (subjectTokens > 1) {
            repeatedTokens += subjectTokens;
            repeatedTokensInProgram += subjectTokens;
            if (repeatedTokens > MAX_REPEATED_TOKENS || repeatedTokensInProgram > MAX_REPEATED_TOKENS_IN_PROGRAM) {
                throw abbreviated(t, "that repeat so long a subject so often are");
            }
        }
    }

    /** {@code > 2}, {@code NOT = 2}, {@code IS < 2} or a sign word where the subject should stand. */
    private boolean startsWithoutSubject() {
        Token t = c.peek();
        return startsRelationalOperator(0) || t.isWord("NOT") && startsRelationalOperator(1)
                || t.isWord("POSITIVE") || t.isWord("NEGATIVE") || t.isWord("IS");
    }

    private C withoutSubject(Token start) {
        c.acceptWord("IS");
        boolean not = c.acceptWord("NOT");
        if (!startsRelationalOperator(0)) {
            throw abbreviated(start, "without an operator or with a sign test are");
        }
        useCarry(start);
        lastSimpleHadNot = not;
        return relation(carriedSubject, subjectTokens, not);
    }

    /** The operator and the right side of a relation, which the next abbreviated condition then refers to. */
    private C relation(E left, int leftTokens, boolean not) {
        RelOp op = relationalOperator();
        boolean notUnequal = not && op == RelOp.NE;
        if (not) {
            op = negate(op);
        }
        if (c.atOperator("(") && parenthesizedCondition()) {
            if (notUnequal) {
                // GnuCOBOL rejects it or compares wrongly (probe S6h).
                throw abbreviated(c.peek(), "with a list of values after NOT <> are");
            }
            carry(left, leftTokens, op);
            return valueList();
        }
        E right = addExpr();
        carry(left, leftTokens, op);
        return new C(new Relational(left.node, op, right.node), Math.max(left.depth, right.depth) + 1);
    }

    /**
     * The values of {@code A = (1 OR 2 AND B)}, each compared with the carried subject. GnuCOBOL gets only plain values
     * right: an operator inside the parentheses gives a wrong result (probe S6g).
     */
    private C valueList() {
        Token open = c.advance();
        openParen(open);
        try {
            C result = valuesOfAnd();
            while (c.atWord("OR")) {
                Token op = c.advance();
                repeatSubject(op);
                C right = valuesOfAnd();
                result = cnode(new Or(result.node, right.node), Math.max(result.depth, right.depth) + 1, op);
            }
            expectClose(open);
            carry = Carry.BLOCKED;
            return result;
        } finally {
            closeParen();
        }
    }

    private C valuesOfAnd() {
        C result = listValue();
        while (c.atWord("AND")) {
            Token op = c.advance();
            repeatSubject(op);
            C right = listValue();
            result = cnode(new And(result.node, right.node), Math.max(result.depth, right.depth) + 1, op);
        }
        return result;
    }

    private C listValue() {
        Token t = c.peek();
        rejectConditionInList(t);
        if (t.type() == TokenType.WORD && c.isConditionName(t.text()) || t.isOperator("(") && parenthesizedCondition()) {
            throw notAValue(t);
        }
        E value = addExpr();
        rejectConditionInList(t);
        return cnode(new Relational(carriedSubject.node, carriedOp, value.node),
                Math.max(carriedSubject.depth, value.depth) + 1, t);
    }

    /** @param start where the value starts, or would start */
    private void rejectConditionInList(Token start) {
        if (startsWithoutSubject() || c.atWord("NOT") || c.peek() != start && isSignWord(c.peek())) {
            throw notAValue(start);
        }
    }

    private static UnsupportedFeatureException notAValue(Token t) {
        return abbreviated(t, "with anything but values in the parentheses, as in A = (1 OR > 3), are");
    }

    private C simpleCondition(E left, Token start, int leftTokens, boolean afterConnective) {
        int save = c.position();
        boolean is = c.acceptWord("IS");
        boolean not = false;
        // In "UNTIL A = 1 OR 2 NOT ON SIZE ERROR" the NOT belongs to the statement around the PERFORM.
        if (c.atWord("NOT") && !c.peek(1).isWord("ON") && !c.peek(1).isWord("SIZE")) {
            c.advance();
            not = true;
        }
        lastSimpleHadNot = not;
        Token t = c.peek();
        if (isSignWord(t)) {
            return new C(new SignCondition(left.node, sign(c.advance()), not), left.depth + 1);
        }
        rejectClass(t);
        if (!startsRelationalOperator(0)) {
            if ((afterConnective || carry == Carry.BLOCKED) && !is && !not && c.position() == save) {
                useCarry(start);
                lastWasObject = true;
                return new C(new Relational(carriedSubject.node, carriedOp, left.node),
                        Math.max(carriedSubject.depth, left.depth) + 1);
            }
            throw c.expected("a relational operator (=, >, <, >=, <=, <>, EQUAL, GREATER, LESS) or a sign condition");
        }
        return relation(left, leftTokens, not);
    }

    /** Consumes a relational operator; {@link #startsRelationalOperator} must hold. */
    private RelOp relationalOperator() {
        Token t = c.advance();
        return switch (t.text()) {
            case "=" -> RelOp.EQ;
            case "<>" -> RelOp.NE;
            case ">" -> RelOp.GT;
            case "<" -> RelOp.LT;
            case ">=" -> RelOp.GE;
            case "<=" -> RelOp.LE;
            case "EQUAL" -> {
                c.acceptWord("TO");
                yield RelOp.EQ;
            }
            case "GREATER", "LESS" -> {
                c.acceptWord("THAN");
                boolean orEqual = c.atWord("OR") && c.peek(1).isWord("EQUAL");
                if (c.atWord("OR") && c.peek(1).isOperator("=")) {
                    // GnuCOBOL accepts it, but not with a NOT in front.
                    throw TokenCursor.unsupported(t, "THAN OR =", t.text() + " THAN OR = (write OR EQUAL TO)");
                }
                if (orEqual) {
                    c.advance();
                    c.advance();
                    c.acceptWord("TO");
                }
                yield t.isWord("GREATER") ? orEqual ? RelOp.GE : RelOp.GT : orEqual ? RelOp.LE : RelOp.LT;
            }
            default -> throw new IllegalStateException("not a relational operator: " + t.text());
        };
    }

    private static RelOp negate(RelOp op) {
        return switch (op) {
            case EQ -> RelOp.NE;
            case NE -> RelOp.EQ;
            case GT -> RelOp.LE;
            case LE -> RelOp.GT;
            case LT -> RelOp.GE;
            case GE -> RelOp.LT;
        };
    }

    /** Whether the token at offset k (0 = current) starts a relational operator. */
    private boolean startsRelationalOperator(int k) {
        Token t = c.peek(k);
        if (t.type() == TokenType.OPERATOR) {
            return switch (t.text()) {
                case "=", ">", "<", ">=", "<=", "<>" -> true;
                default -> false;
            };
        }
        return t.isWord("EQUAL") || t.isWord("GREATER") || t.isWord("LESS");
    }

    private static Sign sign(Token t) {
        return switch (t.text()) {
            case "POSITIVE" -> Sign.POSITIVE;
            case "NEGATIVE" -> Sign.NEGATIVE;
            default -> Sign.ZERO;
        };
    }

    private static boolean isSignWord(Token t) {
        return t.isWord("POSITIVE") || t.isWord("NEGATIVE") || t.isWord("ZERO");
    }

    private void rejectClass(Token t) {
        if (t.type() == TokenType.WORD && (Keywords.CLASSES.contains(t.text()) || c.isClassName(t.text()))) {
            String construct = c.isClassName(t.text()) ? "Class of SPECIAL-NAMES" : "IS " + t.text();
            throw TokenCursor.unsupported(t, construct, "The class condition IS " + t.text());
        }
    }

    private static UnsupportedFeatureException abbreviated(Token t, String what) {
        return new UnsupportedFeatureException("Abbreviated condition",
                "Abbreviated conditions " + what + " not supported; repeat the subject", t.line(), t.column());
    }

    /**
     * Decides whether the '(' at the cursor opens a sub-condition or a sub-expression: it is a condition
     * when the tokens up to the matching ')' contain a relational operator, a sign test, or AND / OR / NOT.
     */
    private boolean parenthesizedCondition() {
        return conditionAhead(true);
    }

    /** @param parenthesis look only up to the ')' that closes the '(' at the cursor; otherwise up to ALSO or WHEN */
    private boolean conditionAhead(boolean parenthesis) {
        int depth = 0;
        for (int k = 0; ; k++) {
            Token t = c.peek(k);
            if (t.type() == TokenType.EOF || t.type() == TokenType.PERIOD || t.isWord("ALSO") || t.isWord("WHEN")) {
                return false;
            }
            if (t.isOperator("(")) {
                depth++;
            } else if (t.isOperator(")")) {
                depth--;
                if (depth == 0 && parenthesis) {
                    return false;
                }
            } else if (t.type() == TokenType.OPERATOR) {
                switch (t.text()) {
                    case "=", ">", "<", ">=", "<=", "<>" -> {
                        return true;
                    }
                    default -> {
                    }
                }
            } else if (t.type() == TokenType.WORD) {
                switch (t.text()) {
                    case "EQUAL", "GREATER", "LESS", "AND", "OR", "NOT", "IS", "POSITIVE", "NEGATIVE",
                            "NUMERIC", "ALPHABETIC", "ALPHABETIC-LOWER", "ALPHABETIC-UPPER" -> {
                        return true;
                    }
                    case "ZERO" -> {
                        Token prev = k == 0 ? null : c.peek(k - 1);
                        if (prev != null && (prev.type() != TokenType.OPERATOR || prev.isOperator(")"))) {
                            return true; // "A ZERO" sign condition
                        }
                    }
                    default -> {
                        if (c.isConditionName(t.text()) || c.isClassName(t.text())) {
                            return true;
                        }
                        if (Keywords.isVerb(t.text())) {
                            return false; // ran past the condition into a statement
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ EVALUATE

    EvaluateSubject evaluateSubject() {
        if (c.atWord("TRUE") || c.atWord("FALSE")) {
            return new EvaluateSubject.Truth(c.advance().isWord("TRUE"));
        }
        return conditionAhead(false) ? new EvaluateSubject.Test(condition()) : new EvaluateSubject.Of(expression());
    }

    /** The WHEN object for {@code subject}; the kinds must fit, as in GnuCOBOL (probe S5g). */
    WhenObject whenObject(EvaluateSubject subject) {
        Token t = c.peek();
        if (c.acceptWord("ANY")) {
            return new WhenObject.Any();
        }
        boolean truth = t.isWord("TRUE") || t.isWord("FALSE");
        return switch (subject) {
            case EvaluateSubject.Of s -> {
                if (truth) {
                    throw c.expected("a value, because the subject of EVALUATE is a value");
                }
                yield valueObject(s.value());
            }
            case EvaluateSubject.Test s -> {
                if (!truth) {
                    throw c.expected("TRUE, FALSE or ANY, because the subject of EVALUATE is a condition");
                }
                c.advance();
                yield new WhenObject.Truth(t.isWord("TRUE"));
            }
            case EvaluateSubject.Truth s -> {
                if (truth) {
                    c.advance();
                    yield new WhenObject.Truth(t.isWord("TRUE"));
                }
                Condition condition = condition();
                if (atThru()) {
                    throw TokenCursor.unsupported(c.peek(), "THRU after a condition");
                }
                yield new WhenObject.Test(condition);
            }
        };
    }

    private WhenObject valueObject(Expression subject) {
        rejectClass(c.peek(c.atWord("NOT") ? 1 : 0));
        if (startsWithoutSubject() || c.atWord("NOT") && (c.peek(1).isWord("POSITIVE") || c.peek(1).isWord("NEGATIVE"))) {
            WhenObject partial = new WhenObject.Partial(partialCondition(subject));
            if (atThru()) {
                throw c.expected("a statement or WHEN (THRU needs a value before it)");
            }
            return partial;
        }
        boolean negated = c.acceptWord("NOT");
        Expression low = whenValue();
        Optional<Expression> high = Optional.empty();
        if (atThru()) {
            c.advance();
            high = Optional.of(whenValue());
        }
        Token next = c.peek();
        if (startsWithoutSubject() || isSignWord(next) || next.isWord("NOT") || next.isWord("AND") || next.isWord("OR")) {
            throw c.expected("a statement, ALSO or WHEN (a condition here needs EVALUATE TRUE)");
        }
        return new WhenObject.Range(negated, low, high);
    }

    private boolean atThru() {
        return c.atWord("THRU") || c.atWord("THROUGH");
    }

    private Expression whenValue() {
        if (c.peek().type() == TokenType.WORD && c.isConditionName(c.peek().text())) {
            throw c.expected("a value (a condition name needs EVALUATE TRUE)");
        }
        return expression();
    }

    /** A condition that starts with an operator or a sign word, as in {@code WHEN > 10 AND < 20}. */
    private Condition partialCondition(Expression subject) {
        carry = Carry.NONE;
        repeatedTokens = 0;
        c.acceptWord("IS");
        boolean not = c.acceptWord("NOT");
        C first;
        if (isSignWord(c.peek())) {
            Sign sign = sign(c.advance());
            if (sign == Sign.ZERO && (c.atWord("AND") || c.atWord("OR"))) {
                // GnuCOBOL takes ZERO for a value there (probe S5o).
                throw c.expected("a statement, ALSO or WHEN (only = ZERO can be combined with AND or OR)");
            }
            first = new C(new SignCondition(subject, sign, not), 2);
        } else if (startsRelationalOperator(0)) {
            // The generated code computes a longer subject once, so repeating it costs nothing.
            first = relation(new E(subject, 1), 1, not);
        } else {
            rejectClass(c.peek());
            throw c.expected("a relational operator or a sign condition");
        }
        return orTail(andTail(first)).node;
    }

    // ------------------------------------------------------------------ nesting guards

    private void openParen(Token open) {
        if (parenDepth >= MAX_PAREN_DEPTH) {
            throw new ParseException("Parentheses are nested more than " + MAX_PAREN_DEPTH + " levels deep",
                    open.line(), open.column());
        }
        parenDepth++;
        enter(open);
    }

    private void closeParen() {
        parenDepth--;
        recursion--;
    }

    private void expectClose(Token open) {
        if (!c.atOperator(")")) {
            throw c.expected("')' to close the '(' at line " + open.line() + ", column " + open.column());
        }
        c.advance();
    }

    private void enter(Token at) {
        if (++recursion > MAX_TREE_DEPTH) {
            recursion--;
            throw tooDeep(at);
        }
    }

    private static ParseException tooDeep(Token at) {
        return new ParseException("Expression or condition is nested more than " + MAX_TREE_DEPTH + " levels deep",
                at.line(), at.column());
    }

    private static E node(Expression e, int depth, Token at) {
        if (depth > MAX_TREE_DEPTH) {
            throw tooDeep(at);
        }
        return new E(e, depth);
    }

    private static C cnode(Condition cond, int depth, Token at) {
        if (depth > MAX_TREE_DEPTH) {
            throw tooDeep(at);
        }
        return new C(cond, depth);
    }
}
