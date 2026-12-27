package dev.seance.core.print;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import dev.seance.core.ast.Accept;
import dev.seance.core.ast.AddGiving;
import dev.seance.core.ast.AddTo;
import dev.seance.core.ast.AlphanumericPic;
import dev.seance.core.ast.And;
import dev.seance.core.ast.Arithmetic;
import dev.seance.core.ast.BinaryOp;
import dev.seance.core.ast.Compute;
import dev.seance.core.ast.Condition;
import dev.seance.core.ast.ConditionName;
import dev.seance.core.ast.ConditionNameTest;
import dev.seance.core.ast.Continue;
import dev.seance.core.ast.DataItem;
import dev.seance.core.ast.Display;
import dev.seance.core.ast.DisplayOperand;
import dev.seance.core.ast.DivideByGiving;
import dev.seance.core.ast.DivideInto;
import dev.seance.core.ast.DivideIntoGiving;
import dev.seance.core.ast.Evaluate;
import dev.seance.core.ast.EvaluateSubject;
import dev.seance.core.ast.Exit;
import dev.seance.core.ast.Expression;
import dev.seance.core.ast.Figurative;
import dev.seance.core.ast.FigurativeOperand;
import dev.seance.core.ast.FigurativeValue;
import dev.seance.core.ast.Goback;
import dev.seance.core.ast.Identifier;
import dev.seance.core.ast.If;
import dev.seance.core.ast.Initialize;
import dev.seance.core.ast.Move;
import dev.seance.core.ast.MultiplyBy;
import dev.seance.core.ast.MultiplyGiving;
import dev.seance.core.ast.NextSentence;
import dev.seance.core.ast.Not;
import dev.seance.core.ast.NumberLiteral;
import dev.seance.core.ast.NumericPic;
import dev.seance.core.ast.NumericValue;
import dev.seance.core.ast.Operand;
import dev.seance.core.ast.Or;
import dev.seance.core.ast.Paragraph;
import dev.seance.core.ast.Perform;
import dev.seance.core.ast.PerformKind;
import dev.seance.core.ast.PerformOnce;
import dev.seance.core.ast.PerformTimes;
import dev.seance.core.ast.PerformUntil;
import dev.seance.core.ast.PerformVarying;
import dev.seance.core.ast.Program;
import dev.seance.core.ast.RelOp;
import dev.seance.core.ast.Relational;
import dev.seance.core.ast.RoundTarget;
import dev.seance.core.ast.Sentence;
import dev.seance.core.ast.SetTrue;
import dev.seance.core.ast.SignCondition;
import dev.seance.core.ast.Statement;
import dev.seance.core.ast.StopRun;
import dev.seance.core.ast.SizeErrorPhrase;
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.ast.StringValue;
import dev.seance.core.ast.SubtractFrom;
import dev.seance.core.ast.SubtractGiving;
import dev.seance.core.ast.TypedPic;
import dev.seance.core.ast.UnaryMinus;
import dev.seance.core.ast.Value;
import dev.seance.core.ast.ValueRange;
import dev.seance.core.ast.WhenBranch;
import dev.seance.core.ast.WhenObject;
import dev.seance.core.ast.WhenPhrase;

/**
 * Prints an AST as normalized fixed-format COBOL (Req 18).
 *
 * <ul>
 *   <li>Every line is six spaces (sequence area), a blank indicator, and at most 65 code characters, so
 *       code never passes column 72. Long statements wrap between tokens; a literal is never split.</li>
 *   <li>Every IF, EVALUATE, inline PERFORM and size-error phrase ends with its scope terminator, so the statements of a paragraph
 *       can form one sentence that ends with a single period. Only a {@link Sentence}, whose NEXT SENTENCE
 *       depends on the periods around it, is printed as a sentence of its own.</li>
 *   <li>Parentheses are added only where needed to keep the AST's evaluation order.</li>
 *   <li>Unary minus prints as {@code - X} (with a space) so it never merges into a signed literal.</li>
 * </ul>
 */
public final class CobolPrinter {

    /** Characters available in columns 8-72. */
    public static final int CODE_WIDTH = 65;
    private static final String PREFIX = "       ";
    private static final int STATEMENT_INDENT = 4;
    private static final int NEST_INDENT = 3;
    private static final int CONTINUATION_INDENT = 4;
    private static final int MAX_INDENT = 32;

    public String print(Program program) {
        Out out = new Out();
        out.line(0, List.of("IDENTIFICATION", "DIVISION."));
        out.line(0, List.of("PROGRAM-ID.", program.programId() + "."));
        if (!program.workingStorage().isEmpty()) {
            out.line(0, List.of("DATA", "DIVISION."));
            out.line(0, List.of("WORKING-STORAGE", "SECTION."));
            for (DataItem item : program.workingStorage()) {
                dataItem(out, item, 0);
            }
        }
        out.line(0, List.of("PROCEDURE", "DIVISION."));
        sentence(out, program.leadingStatements());
        for (Paragraph p : program.paragraphs()) {
            out.line(0, List.of(p.name() + "."));
            sentence(out, p.statements());
        }
        return out.text();
    }

    // ------------------------------------------------------------------ data division

    private static void dataItem(Out out, DataItem item, int depth) {
        List<String> tokens = new ArrayList<>();
        tokens.add(String.format("%02d", item.level()));
        tokens.add(item.isFiller() ? "FILLER" : item.name());
        item.pic().ifPresent(pic -> {
            tokens.add("PIC");
            tokens.add(pic(pic));
        });
        item.value().ifPresent(v -> {
            tokens.add("VALUE");
            tokens.add(value(v));
        });
        endWithPeriod(tokens);
        out.line(Math.min(depth * 4, MAX_INDENT), tokens);
        for (ConditionName c : item.conditionNames()) {
            List<String> t = new ArrayList<>(List.of("88", c.name(), "VALUE"));
            for (ValueRange range : c.values()) {
                t.add(value(range.low()));
                range.high().ifPresent(high -> {
                    t.add("THRU");
                    t.add(value(high));
                });
            }
            endWithPeriod(t);
            out.line(Math.min((depth + 1) * 4, MAX_INDENT), t);
        }
        for (DataItem child : item.children()) {
            dataItem(out, child, depth + 1);
        }
    }

    static String pic(TypedPic pic) {
        return switch (pic) {
            case AlphanumericPic a -> "X(" + a.length() + ")";
            case NumericPic n -> {
                StringBuilder sb = new StringBuilder();
                if (n.signed()) {
                    sb.append('S');
                }
                if (n.intDigits() > 0) {
                    sb.append("9(").append(n.intDigits()).append(')');
                }
                if (n.decDigits() > 0) {
                    sb.append("V9(").append(n.decDigits()).append(')');
                }
                yield sb.toString();
            }
        };
    }

    private static String value(Value v) {
        return switch (v) {
            case NumericValue n -> number(n.value());
            case StringValue s -> quote(s.value());
            case FigurativeValue f -> figurative(f.kind(), f.all());
        };
    }

    // ------------------------------------------------------------------ procedure division

    /** Prints statements as one sentence, except for the sentences that NEXT SENTENCE needs. */
    private static void sentence(Out out, List<Statement> statements) {
        boolean open = false;
        for (Statement s : statements) {
            if (s instanceof Sentence own) {
                if (open) {
                    out.appendPeriod();
                }
                own.statements().forEach(t -> statement(out, t, 0));
                out.appendPeriod();
                open = false;
            } else {
                statement(out, s, 0);
                open = !(s instanceof Exit);
                if (!open) {
                    out.appendPeriod(); // or a PERFORM behind it would make it EXIT PERFORM
                }
            }
        }
        if (open) {
            out.appendPeriod();
        }
    }

    private static int indent(int depth) {
        return Math.min(STATEMENT_INDENT + depth * NEST_INDENT, MAX_INDENT);
    }

    private static void statement(Out out, Statement s, int depth) {
        int indent = indent(depth);
        switch (s) {
            case If x -> {
                List<String> header = new ArrayList<>();
                header.add("IF");
                condition(x.condition(), header, CondLevel.OR);
                out.line(indent, header);
                x.thenBranch().forEach(t -> statement(out, t, depth + 1));
                if (!x.elseBranch().isEmpty()) {
                    out.line(indent, List.of("ELSE"));
                    x.elseBranch().forEach(e -> statement(out, e, depth + 1));
                }
                out.line(indent, List.of("END-IF"));
            }
            case Perform x when x.isInline() -> {
                List<String> header = new ArrayList<>();
                header.add("PERFORM");
                performKind(x.kind(), header);
                out.line(indent, header);
                x.inlineBody().forEach(b -> statement(out, b, depth + 1));
                out.line(indent, List.of("END-PERFORM"));
            }
            case Evaluate x -> evaluate(out, x, depth);
            case Arithmetic x when x.sizeError().isPresent() -> {
                List<String> header = simpleStatement(x);
                out.line(indent, header);
                SizeErrorPhrase phrase = x.sizeError().get();
                sizeErrorBranch(out, List.of("ON", "SIZE", "ERROR"), phrase.onError(), depth + 1);
                sizeErrorBranch(out, List.of("NOT", "ON", "SIZE", "ERROR"), phrase.notOnError(), depth + 1);
                out.line(indent, List.of("END-" + header.get(0)));
            }
            default -> out.line(indent, simpleStatement(s));
        }
    }

    private static void sizeErrorBranch(Out out, List<String> phrase, List<Statement> statements, int depth) {
        if (statements.isEmpty()) {
            return;
        }
        out.line(indent(depth), phrase);
        statements.forEach(s -> statement(out, s, depth + 1));
        if (statements.get(statements.size() - 1) instanceof Arithmetic last && last.sizeError().isEmpty()) {
            // It would take the next phrase or END- word of the statement around it.
            out.line(indent(depth + 1), List.of("END-" + simpleStatement(last).get(0)));
        }
    }

    private static void evaluate(Out out, Evaluate e, int depth) {
        List<String> header = new ArrayList<>(List.of("EVALUATE"));
        for (int i = 0; i < e.subjects().size(); i++) {
            if (i > 0) {
                header.add("ALSO");
            }
            switch (e.subjects().get(i)) {
                case EvaluateSubject.Of s -> expression(s.value(), header, ExprLevel.ADD);
                case EvaluateSubject.Test s -> condition(s.condition(), header, CondLevel.OR);
                case EvaluateSubject.Truth s -> header.add(s.value() ? "TRUE" : "FALSE");
            }
        }
        out.line(indent(depth), header);
        for (WhenBranch b : e.branches()) {
            if (b.isOther()) {
                out.line(indent(depth + 1), List.of("WHEN", "OTHER"));
            }
            for (WhenPhrase p : b.phrases()) {
                List<String> when = new ArrayList<>(List.of("WHEN"));
                for (int i = 0; i < p.objects().size(); i++) {
                    if (i > 0) {
                        when.add("ALSO");
                    }
                    whenObject(p.objects().get(i), when);
                }
                out.line(indent(depth + 1), when);
            }
            b.statements().forEach(s -> statement(out, s, depth + 2));
            if (!b.statements().isEmpty() && endsWithEmptyWhen(b.statements().get(b.statements().size() - 1))) {
                // GnuCOBOL misplaces the end of such an EVALUATE when it stands last in a WHEN (probe S5m).
                out.line(indent(depth + 2), List.of("CONTINUE"));
            }
        }
        out.line(indent(depth), List.of("END-EVALUATE"));
    }

    private static boolean endsWithEmptyWhen(Statement s) {
        return s instanceof Evaluate e && !e.branches().get(e.branches().size() - 1).isOther()
                && e.branches().get(e.branches().size() - 1).statements().isEmpty();
    }

    private static void whenObject(WhenObject o, List<String> t) {
        switch (o) {
            case WhenObject.Any x -> t.add("ANY");
            case WhenObject.Truth x -> t.add(x.value() ? "TRUE" : "FALSE");
            case WhenObject.Test x -> condition(x.condition(), t, CondLevel.OR);
            case WhenObject.Partial x -> partial(x.condition(), t);
            case WhenObject.Range x -> {
                if (x.negated()) {
                    t.add("NOT");
                }
                expression(x.low(), t, ExprLevel.ADD);
                x.high().ifPresent(high -> {
                    t.add("THRU");
                    expression(high, t, ExprLevel.ADD);
                });
            }
        }
    }

    /** A condition without the subject of its first comparison, which the EVALUATE names. */
    private static void partial(Condition c, List<String> t) {
        switch (c) {
            case Or o -> {
                partial(o.left(), t);
                t.add("OR");
                condition(o.right(), t, CondLevel.AND);
            }
            case And a -> {
                partial(a.left(), t);
                t.add("AND");
                condition(a.right(), t, CondLevel.NOT);
            }
            case Relational r -> comparison(r, t);
            case SignCondition s -> signTest(s, t);
            default -> throw new IllegalStateException("a partial condition starts with a comparison");
        }
    }

    private static List<String> simpleStatement(Statement s) {
        List<String> t = new ArrayList<>();
        switch (s) {
            case Move x -> {
                t.add("MOVE");
                t.add(displayOperand(x.source()));
                t.add("TO");
                x.targets().forEach(id -> t.add(id.name()));
            }
            case AddTo x -> {
                t.add("ADD");
                x.addends().forEach(o -> t.add(operand(o)));
                t.add("TO");
                x.targets().forEach(r -> roundTarget(r, t));
            }
            case AddGiving x -> {
                t.add("ADD");
                x.addends().forEach(o -> t.add(operand(o)));
                t.add("GIVING");
                roundTarget(x.giving(), t);
            }
            case SubtractFrom x -> {
                t.add("SUBTRACT");
                x.subtrahends().forEach(o -> t.add(operand(o)));
                t.add("FROM");
                roundTarget(x.target(), t);
            }
            case SubtractGiving x -> {
                t.add("SUBTRACT");
                x.subtrahends().forEach(o -> t.add(operand(o)));
                t.add("FROM");
                t.add(operand(x.minuend()));
                t.add("GIVING");
                roundTarget(x.giving(), t);
            }
            case MultiplyBy x -> {
                t.add("MULTIPLY");
                t.add(operand(x.multiplier()));
                t.add("BY");
                roundTarget(x.target(), t);
            }
            case MultiplyGiving x -> {
                t.add("MULTIPLY");
                t.add(operand(x.a()));
                t.add("BY");
                t.add(operand(x.b()));
                t.add("GIVING");
                roundTarget(x.giving(), t);
            }
            case DivideInto x -> {
                t.add("DIVIDE");
                t.add(operand(x.divisor()));
                t.add("INTO");
                roundTarget(x.target(), t);
            }
            case DivideIntoGiving x -> {
                t.add("DIVIDE");
                t.add(operand(x.divisor()));
                t.add("INTO");
                t.add(operand(x.dividend()));
                t.add("GIVING");
                roundTarget(x.giving(), t);
                remainder(x.remainder(), t);
            }
            case DivideByGiving x -> {
                t.add("DIVIDE");
                t.add(operand(x.dividend()));
                t.add("BY");
                t.add(operand(x.divisor()));
                t.add("GIVING");
                roundTarget(x.giving(), t);
                remainder(x.remainder(), t);
            }
            case Compute x -> {
                t.add("COMPUTE");
                t.add(x.target().name());
                if (x.rounded()) {
                    t.add("ROUNDED");
                }
                t.add("=");
                expression(x.expr(), t, ExprLevel.ADD);
            }
            case Perform x -> {
                t.add("PERFORM");
                t.add(x.paragraph().orElseThrow().name());
                performKind(x.kind(), t);
            }
            case Display x -> {
                t.add("DISPLAY");
                x.operands().forEach(o -> t.add(displayOperand(o)));
                if (x.noAdvancing()) {
                    t.add("WITH");
                    t.add("NO");
                    t.add("ADVANCING");
                }
            }
            case Accept x -> {
                t.add("ACCEPT");
                t.add(x.target().name());
            }
            case StopRun x -> {
                t.add("STOP");
                t.add("RUN");
            }
            case Goback x -> t.add("GOBACK");
            case Continue x -> t.add("CONTINUE");
            case SetTrue x -> {
                t.add("SET");
                x.names().forEach(id -> t.add(id.name()));
                t.add("TO");
                t.add("TRUE");
            }
            case Initialize x -> {
                t.add("INITIALIZE");
                x.targets().forEach(id -> t.add(id.name()));
                if (!x.replacing().isEmpty()) {
                    t.add("REPLACING");
                }
                for (Initialize.Replacement r : x.replacing()) {
                    t.addAll(List.of(r.category().name(), "DATA", "BY", displayOperand(r.value())));
                }
            }
            case Exit x -> t.add("EXIT");
            case NextSentence x -> {
                t.add("NEXT");
                t.add("SENTENCE");
            }
            case If x -> throw new IllegalStateException("IF is printed as a block");
            case Evaluate x -> throw new IllegalStateException("EVALUATE is printed as a block");
            case Sentence x -> throw new IllegalStateException("a sentence stands directly in a paragraph");
        }
        return t;
    }

    private static void performKind(PerformKind kind, List<String> t) {
        switch (kind) {
            case PerformOnce k -> {
            }
            case PerformTimes k -> {
                t.add(operand(k.count()));
                t.add("TIMES");
            }
            case PerformUntil k -> {
                t.add("UNTIL");
                condition(k.until(), t, CondLevel.OR);
            }
            case PerformVarying k -> {
                t.add("VARYING");
                t.add(k.control().name());
                t.add("FROM");
                t.add(operand(k.from()));
                t.add("BY");
                t.add(operand(k.by()));
                t.add("UNTIL");
                condition(k.until(), t, CondLevel.OR);
            }
        }
    }

    private static void remainder(Optional<Identifier> target, List<String> t) {
        target.ifPresent(id -> {
            t.add("REMAINDER");
            t.add(id.name());
        });
    }

    private static void roundTarget(RoundTarget r, List<String> t) {
        t.add(r.name());
        if (r.rounded()) {
            t.add("ROUNDED");
        }
    }

    private static String operand(Operand o) {
        return switch (o) {
            case Identifier id -> id.name();
            case NumberLiteral n -> n.text();
        };
    }

    private static String displayOperand(DisplayOperand o) {
        return switch (o) {
            case Identifier id -> id.name();
            case NumberLiteral n -> n.text();
            case StringLiteral s -> quote(s.value());
            case FigurativeOperand f -> figurative(f.kind(), f.all());
        };
    }

    // ------------------------------------------------------------------ expressions

    /** Binding strength, weakest first; mirrors the parser's precedence levels. */
    private enum ExprLevel { ADD, MUL, UNARY, POW, PRIMARY }

    private static ExprLevel level(Expression e) {
        return switch (e) {
            case BinaryOp b -> switch (b.op()) {
                case ADD, SUB -> ExprLevel.ADD;
                case MUL, DIV -> ExprLevel.MUL;
                case POW -> ExprLevel.POW;
            };
            case UnaryMinus u -> ExprLevel.UNARY;
            default -> ExprLevel.PRIMARY;
        };
    }

    /** Appends tokens for {@code e} where the grammar position requires at least {@code required}. */
    private static void expression(Expression e, List<String> t, ExprLevel required) {
        boolean parens = level(e).compareTo(required) < 0;
        if (parens) {
            t.add("(");
        }
        switch (e) {
            case BinaryOp b -> {
                switch (b.op()) {
                    case ADD, SUB -> {
                        expression(b.left(), t, ExprLevel.ADD);
                        t.add(b.op() == dev.seance.core.ast.BinOp.ADD ? "+" : "-");
                        expression(b.right(), t, ExprLevel.MUL);
                    }
                    case MUL, DIV -> {
                        expression(b.left(), t, ExprLevel.MUL);
                        t.add(b.op() == dev.seance.core.ast.BinOp.MUL ? "*" : "/");
                        expression(b.right(), t, ExprLevel.UNARY);
                    }
                    case POW -> {
                        expression(b.left(), t, ExprLevel.PRIMARY);
                        t.add("**");
                        expression(b.right(), t, ExprLevel.UNARY);
                    }
                }
            }
            case UnaryMinus u -> {
                t.add("-");
                // Unary minus binds tighter than **, so any operator below it needs parentheses.
                expression(u.operand(), t, ExprLevel.PRIMARY);
            }
            case NumberLiteral n -> t.add(n.text());
            case Identifier id -> t.add(id.name());
            case StringLiteral s -> t.add(quote(s.value()));
            case FigurativeOperand f -> t.add(figurative(f.kind(), f.all()));
        }
        if (parens) {
            t.add(")");
        }
    }

    // ------------------------------------------------------------------ conditions

    private enum CondLevel { OR, AND, NOT, PRIMARY }

    private static CondLevel level(Condition c) {
        return switch (c) {
            case Or o -> CondLevel.OR;
            case And a -> CondLevel.AND;
            case Not n -> CondLevel.NOT;
            default -> CondLevel.PRIMARY;
        };
    }

    private static void condition(Condition c, List<String> t, CondLevel required) {
        boolean parens = level(c).compareTo(required) < 0;
        if (parens) {
            t.add("(");
        }
        switch (c) {
            case Or o -> {
                condition(o.left(), t, CondLevel.OR);
                t.add("OR");
                condition(o.right(), t, CondLevel.AND);
            }
            case And a -> {
                condition(a.left(), t, CondLevel.AND);
                t.add("AND");
                condition(a.right(), t, CondLevel.NOT);
            }
            case Not n -> {
                t.add("NOT");
                List<String> inner = new ArrayList<>();
                condition(n.inner(), inner, CondLevel.PRIMARY);
                // GnuCOBOL rejects a NOT in front of a condition that has its own NOT (NOT A NOT = B), and misreads
                // one in front of ZERO (probe S16).
                boolean parentheses = n.inner() instanceof Relational r && r.op() == RelOp.NE
                        || n.inner() instanceof SignCondition s && s.negated()
                        || inner.get(0).equals("ZERO");
                if (parentheses) {
                    t.add("(");
                }
                t.addAll(inner);
                if (parentheses) {
                    t.add(")");
                }
            }
            case Relational r -> {
                expression(r.left(), t, ExprLevel.ADD);
                comparison(r, t);
            }
            case ConditionNameTest n -> t.add(n.name().name());
            case SignCondition s -> {
                expression(s.operand(), t, ExprLevel.ADD);
                signTest(s, t);
            }
        }
        if (parens) {
            t.add(")");
        }
    }

    /** The operator and the right operand. */
    private static void comparison(Relational r, List<String> t) {
        switch (r.op()) {
            case EQ -> t.add("=");
            case NE -> {
                t.add("NOT");
                t.add("=");
            }
            case GT -> t.add(">");
            case LT -> t.add("<");
            case GE -> t.add(">=");
            case LE -> t.add("<=");
        }
        expression(r.right(), t, ExprLevel.ADD);
    }

    private static void signTest(SignCondition s, List<String> t) {
        t.add("IS");
        if (s.negated()) {
            t.add("NOT");
        }
        t.add(s.sign().name());
    }

    // ------------------------------------------------------------------ literals

    static String number(BigDecimal v) {
        return v.toPlainString();
    }

    static String quote(String s) {
        return "'" + s.replace("'", "''") + "'";
    }

    private static String figurative(Figurative f, String all) {
        return f == Figurative.ALL ? "ALL " + quote(all) : f.cobol();
    }

    private static void endWithPeriod(List<String> tokens) {
        int last = tokens.size() - 1;
        tokens.set(last, tokens.get(last) + ".");
    }

    // ------------------------------------------------------------------ layout

    /** Accumulates code lines and wraps token lists at token boundaries. */
    private static final class Out {
        private final List<StringBuilder> lines = new ArrayList<>();

        void line(int indent, List<String> rawTokens) {
            StringBuilder current = null;
            for (String token : glueParentheses(rawTokens)) {
                if (current == null) {
                    current = start(indent, token);
                } else if (current.length() + 1 + token.length() <= CODE_WIDTH) {
                    current.append(' ').append(token);
                } else {
                    lines.add(current);
                    current = start(Math.min(indent + CONTINUATION_INDENT, MAX_INDENT + CONTINUATION_INDENT), token);
                }
            }
            if (current != null) {
                lines.add(current);
            }
        }

        /** Writes {@code (A + B)} instead of {@code ( A + B )}: '(' joins the next token, ')' the previous one. */
        private static List<String> glueParentheses(List<String> tokens) {
            List<String> out = new ArrayList<>(tokens.size());
            StringBuilder open = new StringBuilder();
            for (String token : tokens) {
                if (token.equals("(")) {
                    open.append('(');
                } else if (token.equals(")") && open.isEmpty() && !out.isEmpty()) {
                    out.set(out.size() - 1, out.get(out.size() - 1) + ")");
                } else {
                    out.add(open + token);
                    open.setLength(0);
                }
            }
            return out;
        }

        private static StringBuilder start(int indent, String token) {
            int room = CODE_WIDTH - token.length();
            if (room < 0) {
                throw new IllegalArgumentException("Token is longer than the fixed-format code area (" + CODE_WIDTH
                        + " characters) and continuation lines are not supported: " + token);
            }
            return new StringBuilder(" ".repeat(Math.min(indent, room))).append(token);
        }

        void appendPeriod() {
            StringBuilder last = lines.get(lines.size() - 1);
            if (last.length() + 1 <= CODE_WIDTH) {
                last.append('.');
            } else {
                lines.add(new StringBuilder(" ".repeat(STATEMENT_INDENT)).append('.'));
            }
        }

        String text() {
            StringBuilder sb = new StringBuilder();
            for (StringBuilder l : lines) {
                sb.append(PREFIX).append(l).append('\n');
            }
            return sb.toString();
        }
    }
}
