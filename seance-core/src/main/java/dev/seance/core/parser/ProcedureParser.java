package dev.seance.core.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.Accept;
import dev.seance.core.ast.AddGiving;
import dev.seance.core.ast.AddTo;
import dev.seance.core.ast.Arithmetic;
import dev.seance.core.ast.Compute;
import dev.seance.core.ast.Condition;
import dev.seance.core.ast.Continue;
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
import dev.seance.core.ast.Goback;
import dev.seance.core.ast.Identifier;
import dev.seance.core.ast.If;
import dev.seance.core.ast.Initialize;
import dev.seance.core.ast.Move;
import dev.seance.core.ast.MultiplyBy;
import dev.seance.core.ast.MultiplyGiving;
import dev.seance.core.ast.NextSentence;
import dev.seance.core.ast.Operand;
import dev.seance.core.ast.Paragraph;
import dev.seance.core.ast.Perform;
import dev.seance.core.ast.PerformKind;
import dev.seance.core.ast.PerformOnce;
import dev.seance.core.ast.PerformTimes;
import dev.seance.core.ast.PerformUntil;
import dev.seance.core.ast.PerformVarying;
import dev.seance.core.ast.RelOp;
import dev.seance.core.ast.Relational;
import dev.seance.core.ast.RoundTarget;
import dev.seance.core.ast.Sentence;
import dev.seance.core.ast.SetTrue;
import dev.seance.core.ast.SizeErrorPhrase;
import dev.seance.core.ast.Statement;
import dev.seance.core.ast.StopRun;
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.ast.SubtractFrom;
import dev.seance.core.ast.SubtractGiving;
import dev.seance.core.ast.WhenBranch;
import dev.seance.core.ast.WhenObject;
import dev.seance.core.ast.WhenPhrase;
import dev.seance.core.lexer.Token;
import dev.seance.core.lexer.TokenType;

/**
 * PROCEDURE DIVISION body: sentences, paragraphs and every supported statement (Reqs 10, 11, 13-16).
 *
 * <p>Scope handling follows the open-block rules of the design: a sentence period closes every open
 * IF, EVALUATE and arithmetic statement; END-IF closes the innermost IF, and WHEN or END-EVALUATE every IF inside the EVALUATE;
 * an inline PERFORM is closed only by END-PERFORM, so a period inside one is an error. A size-error phrase or an
 * END- word belongs to the innermost open arithmetic statement that can take it, and closes the blocks inside it.
 * The open blocks are the Java call stack of {@link #parseIf}, {@link #parseEvaluate}, {@link #parsePerform} and
 * {@link #parseArithmetic}; the counters below tell which words can end a statement list.
 */
final class ProcedureParser {

    static final int MAX_BLOCK_DEPTH = 100;
    private static final String SEVERAL_RECEIVERS = "Several receiving fields";

    private final TokenCursor c;
    private final ExpressionParser expr;
    private int openIfs;
    private int openInlinePerforms;
    private int openEvaluates;
    private int openArithmetic;
    private int blockDepth;
    private boolean nextSentence;
    /** Where the last EVALUATE that ends with an empty WHEN was closed, as a token position. */
    private int emptyWhenEnd = -1;
    /** Whether that empty WHEN was a WHEN OTHER, which does harm only in front of END-EVALUATE (probe S5p). */
    private boolean emptyOther;
    /** Behind the last EXIT, and behind each END-EVALUATE that follows it directly, as a token position. */
    private int exitEnd = -1;

    ProcedureParser(TokenCursor cursor) {
        this.c = cursor;
        this.expr = new ExpressionParser(cursor);
    }

    /** Stands for a condition that a coverage scan could not read; no check applies to it. */
    private static final Condition UNREAD = new Relational(new FigurativeOperand(Figurative.ZERO, 0, 0), RelOp.EQ,
            new FigurativeOperand(Figurative.ZERO, 0, 0));

    /**
     * Coverage scan only: an unsupported construct was found in the current sentence. What follows may be the rest
     * of it (AT END, WHEN, END-READ), so words that start no statement are skipped instead of reported.
     */
    private boolean afterFinding;

    /** Coverage scan only: a skipped SEARCH is open, and a WHEN belongs to it and not to an EVALUATE around it. */
    private boolean searchOpen;

    record Body(List<Statement> leading, List<Paragraph> paragraphs) {
    }

    Body body() {
        List<Statement> leading = new ArrayList<>();
        List<Paragraph> paragraphs = new ArrayList<>();
        Token paraName = null;
        List<Statement> current = leading;

        boolean declaratives = c.atWord("DECLARATIVES") && c.peek(1).type() == TokenType.PERIOD;
        if (declaratives) {
            UnsupportedFeatureException e = TokenCursor.unsupported(c.peek(), "DECLARATIVES");
            if (!c.collecting()) {
                throw e;
            }
            c.coverage().unsupported(e);
            c.advance();
            c.advance();
        }
        while (!c.atEof() && !atEndProgram(c)) {
            Token t = c.peek();
            if (declaratives && t.isWord("END") && c.peek(1).isWord("DECLARATIVES")) {
                c.advance();
                c.advance();
                continue;
            }
            if (atProgramStart(c)) {
                secondProgram(c);
                break;
            }
            boolean number = c.isNumericParagraph(t);
            if (number && (c.peek(1).isWord("SECTION") || c.peek(1).type() == TokenType.PERIOD)) {
                UnsupportedFeatureException e = numericName(t);
                if (!c.collecting()) {
                    throw e;
                }
                c.coverage().unsupported(e);
            }
            if (number || t.type() == TokenType.WORD && !Keywords.isReserved(t.text())) {
                if (c.peek(1).isWord("SECTION")) {
                    UnsupportedFeatureException e = new UnsupportedFeatureException("PROCEDURE DIVISION section",
                            "SECTIONs in the PROCEDURE DIVISION are not supported ("
                            + t.text() + " SECTION); use paragraphs only", t.line(), t.column());
                    if (!c.collecting()) {
                        throw e;
                    }
                    c.coverage().unsupported(e);
                    c.coverage().section();
                    if (paraName != null) {
                        paragraphs.add(new Paragraph(paraName.text(), current, paraName.line(), paraName.column()));
                    }
                    paraName = c.advance(); // scanned like a paragraph of that name
                    current = new ArrayList<>();
                    while (!c.atEof() && !c.atPeriod()) {
                        c.advance();
                    }
                    continue;
                }
                if (c.peek(1).type() == TokenType.PERIOD) {
                    if (paraName != null) {
                        paragraphs.add(new Paragraph(paraName.text(), current, paraName.line(), paraName.column()));
                    }
                    paraName = c.advance();
                    c.advance(); // period
                    current = new ArrayList<>();
                    continue;
                }
            }
            if (c.atPeriod()) {
                c.advance(); // empty sentence
                continue;
            }
            try {
                current.addAll(sentence());
            } catch (ParseException e) {
                stop(e);
            }
        }
        if (paraName != null) {
            paragraphs.add(new Paragraph(paraName.text(), current, paraName.line(), paraName.column()));
        }
        return new Body(leading, paragraphs);
    }

    private static UnsupportedFeatureException numericName(Token t) {
        return TokenCursor.unsupported(t, "Numeric paragraph name", "The numeric paragraph name " + t.text());
    }

    /** Whether {@code END PROGRAM} comes next. It ends no open sentence: a period has to stand before it. */
    static boolean atEndProgram(TokenCursor c) {
        return c.peek().isWord("END") && c.peek(1).isWord("PROGRAM");
    }

    /** Whether the IDENTIFICATION DIVISION of another program comes next. */
    static boolean atProgramStart(TokenCursor c) {
        return (c.atWord("IDENTIFICATION") || c.atWord("ID")) && c.peek(1).isWord("DIVISION");
    }

    /** GnuCOBOL runs the first program of a source; the others are never ignored here. A scan reads no further. */
    static void secondProgram(TokenCursor c) {
        UnsupportedFeatureException e = TokenCursor.unsupported(c.peek(), "Second program",
                "A second program in the same source");
        if (!c.collecting()) {
            throw e;
        }
        c.coverage().unsupported(e);
        int from = c.position();
        while (!c.atEof()) {
            c.advance();
        }
        c.markSkipped(from);
    }

    /** The statements of one sentence, wrapped in a {@link Sentence} when a NEXT SENTENCE jumps to its end. */
    private List<Statement> sentence() {
        Token first = c.peek();
        nextSentence = false;
        List<Statement> statements = sentenceStatements();
        return nextSentence ? List.of(new Sentence(statements, first.line(), first.column())) : statements;
    }

    private List<Statement> sentenceStatements() {
        afterFinding = false;
        List<Statement> statements = statementList();
        while ((afterFinding || c.behindCopybook()) && (c.atWord("ELSE") || c.atWord("END-IF") || c.atWord("END-PERFORM"))) {
            c.advance(); // belongs to a skipped construct
            statements.addAll(statementList());
        }
        Token t = c.peek();
        if (t.type() == TokenType.PERIOD) {
            c.advance();
            return statements;
        }
        if (t.isWord("ELSE")) {
            throw new ParseException("ELSE without a matching IF (or the IF already has an ELSE)",
                    t.line(), t.column());
        }
        if (t.isWord("END-IF")) {
            throw new ParseException("END-IF without a matching IF", t.line(), t.column());
        }
        if (t.isWord("END-PERFORM")) {
            throw new ParseException("END-PERFORM without a matching inline PERFORM", t.line(), t.column());
        }
        throw c.expected("'.' to end the sentence");
    }

    /** Statements up to (not including) the end of the enclosing block or sentence. */
    private List<Statement> statementList() {
        boolean outerSearch = searchOpen;
        searchOpen = false;
        try {
            return statementsOfList();
        } finally {
            searchOpen = outerSearch;
        }
    }

    /**
     * Whether {@code t}, the current token, ends a statement list: a period, ELSE, WHEN, a size-error phrase, a scope
     * terminator, END PROGRAM or the end of the source.
     */
    private boolean endsList(Token t) {
        return t.type() == TokenType.PERIOD || t.type() == TokenType.EOF || atEndProgram(c)
                || t.isWord("ELSE") || t.isWord("END-IF") || t.isWord("END-PERFORM")
                || openArithmetic > 0 && (atSizeError()
                        || t.type() == TokenType.WORD && Keywords.ARITHMETIC_END_WORDS.contains(t.text()))
                || openEvaluates > 0 && (t.isWord("WHEN") && !searchOpen || t.isWord("END-EVALUATE"));
    }

    private List<Statement> statementsOfList() {
        List<Statement> out = new ArrayList<>();
        while (true) {
            Token t = c.peek();
            if (endsList(t)) {
                return out;
            }
            if (afterFinding && !startsStatement(t)) {
                int from = c.position();
                skipToStatement();
                c.markSkipped(from);
                continue;
            }
            out.add(c.collecting() ? scannedStatement() : statement());
        }
    }

    // ------------------------------------------------------------------ coverage scan

    private Statement scannedStatement() {
        Token verb = c.peek();
        int start = c.position();
        c.coverage().statement();
        try {
            return statement();
        } catch (UnsupportedFeatureException e) {
            report(e, verb);
        } catch (ParseException e) {
            if (!explained(start)) {
                stop(e);
                return placeholder(verb);
            }
        }
        int reached = c.position();
        if (verb.isWord("SEARCH")) {
            searchOpen = true;
        }
        if (reached == start) {
            skipVerb();
        }
        skipToStatement();
        c.markSkipped(reached);
        return placeholder(verb);
    }

    private static Statement placeholder(Token verb) {
        return new Continue(verb.line(), verb.column(), "");
    }

    private void report(UnsupportedFeatureException e, Token verb) {
        c.coverage().unsupported(e, verb.line(), verb.column());
        afterFinding = true;
    }

    private void stop(ParseException e) {
        if (!c.collecting()) {
            throw e;
        }
        c.stop(e);
    }

    /** Whether an earlier finding explains a syntax error in the text from {@code start} to the current token. */
    private boolean explained(int start) {
        return afterFinding || c.coverage().hasCopybookBefore(c.current().line(), c.current().column()) || c.touchesUncertainName(start);
    }

    private boolean startsStatement(Token t) {
        return t.type() == TokenType.WORD
                && (Keywords.isVerb(t.text()) || t.isWord("NEXT") && c.peek(1).isWord("SENTENCE")
                        || StatementSupport.atExec(c));
    }

    private void skipVerb() {
        Token verb = c.advance();
        if (verb.isWord("EXEC")) {
            while (!c.atEof() && !c.atWord("END-EXEC")) {
                c.advance();
            }
            if (!c.atEof()) {
                c.advance();
            }
        } else if (verb.isWord("EXIT") && c.atWord("PERFORM")) {
            c.advance(); // not a statement of its own
        }
    }

    /** Skips to the next verb, or to the end of the sentence or of the enclosing branch. */
    private void skipToStatement() {
        Token t = c.peek();
        while (!endsList(t) && !startsStatement(t)) {
            c.advance();
            if (t.isWord("END-SEARCH")) {
                searchOpen = false;
            }
            t = c.peek();
        }
    }

    /** Reads the header of a block. A scan that cannot read it still reads the statements behind it. */
    private <T> T header(Token verb, int start, Supplier<T> part, T unread) {
        if (!c.collecting()) {
            return part.get();
        }
        try {
            return part.get();
        } catch (UnsupportedFeatureException e) {
            report(e, verb);
        } catch (ParseException e) {
            if (!explained(start)) {
                throw e;
            }
            afterFinding = true;
        }
        int reached = c.position();
        skipToStatement();
        c.markSkipped(reached);
        return unread;
    }

    // ------------------------------------------------------------------ statements

    private Statement statement() {
        Token t = c.peek();
        if (t.type() != TokenType.WORD) {
            throw c.expected("a statement");
        }
        int start = c.position();
        return switch (t.text()) {
            case "MOVE" -> parseMove(start);
            case "ADD" -> parseArithmetic(start, this::addOperands);
            case "SUBTRACT" -> parseArithmetic(start, this::subtractOperands);
            case "MULTIPLY" -> parseArithmetic(start, this::multiplyOperands);
            case "DIVIDE" -> parseArithmetic(start, this::divideOperands);
            case "COMPUTE" -> parseArithmetic(start, this::computeOperands);
            case "IF" -> parseIf(start);
            case "PERFORM" -> parsePerform(start);
            case "DISPLAY" -> parseDisplay(start);
            case "ACCEPT" -> parseAccept(start);
            case "STOP" -> {
                c.advance();
                if (c.peek().type() == TokenType.NUMERIC_LITERAL || c.peek().type() == TokenType.ALPHANUMERIC_LITERAL) {
                    throw TokenCursor.unsupported(c.peek(), "STOP literal");
                }
                if (!c.atWord("RUN")) {
                    throw c.expected("RUN after STOP");
                }
                c.advance();
                yield new StopRun(t.line(), t.column(), text(start));
            }
            case "GOBACK" -> {
                c.advance();
                yield new Goback(t.line(), t.column(), text(start));
            }
            case "CONTINUE" -> {
                c.advance();
                yield new Continue(t.line(), t.column(), text(start));
            }
            case "SET" -> parseSet(start);
            case "INITIALIZE" -> parseInitialize(start);
            case "EXIT" -> {
                rejectExitForms(t);
                boolean behindEmptyWhen = emptyWhenEnd == c.position();
                c.advance();
                exitEnd = c.position();
                if (behindEmptyWhen) {
                    emptyWhenEnd = c.position(); // EXIT separates nothing, unlike CONTINUE
                }
                yield new Exit(t.line(), t.column(), text(start));
            }
            case "EVALUATE" -> parseEvaluate(start);
            case "GO" -> throw TokenCursor.unsupported(t, "GO TO");
            case "NEXT" -> {
                if (!c.peek(1).isWord("SENTENCE")) {
                    throw unknownVerb(t);
                }
                c.advance();
                c.advance();
                nextSentence = true;
                yield new NextSentence(t.line(), t.column(), text(start));
            }
            case "WHEN", "END-EVALUATE" -> throw new ParseException(t.text() + " without a matching EVALUATE",
                    t.line(), t.column());
            default -> {
                if (atSizeError()) {
                    throw new ParseException((t.isWord("NOT") ? "NOT ON" : "ON") + " SIZE ERROR without a matching"
                            + " arithmetic statement (or the statement already has one)", t.line(), t.column());
                }
                if (StatementSupport.atExec(c)) {
                    throw TokenCursor.unsupported(t, "EXEC " + c.peek(1).text());
                }
                if (Keywords.ARITHMETIC_END_WORDS.contains(t.text())) {
                    throw new ParseException(t.text() + " without a matching " + t.text().substring("END-".length()),
                            t.line(), t.column());
                }
                if (Keywords.UNSUPPORTED_VERBS.contains(t.text())) {
                    throw TokenCursor.unsupported(t, t.text(), "The " + t.text() + " statement");
                }
                throw unknownVerb(t);
            }
        };
    }

    private static ParseException unknownVerb(Token t) {
        return new ParseException("Unknown statement '" + t.text() + "'; expected a COBOL verb such as MOVE, ADD,"
                + " COMPUTE, IF, PERFORM or DISPLAY", t.line(), t.column());
    }

    private String text(int start) {
        return c.text(start, c.position());
    }

    // ------------------------------------------------------------------ MOVE and arithmetic

    private Statement parseMove(int start) {
        Token verb = c.advance();
        if (c.atWord("CORRESPONDING") || c.atWord("CORR")) {
            throw TokenCursor.unsupported(c.peek(), "MOVE CORRESPONDING");
        }
        DisplayOperand source = valueOperand("a value to MOVE");
        c.expectWord("TO", "TO in MOVE");
        List<Identifier> targets = new ArrayList<>();
        targets.add(StatementSupport.identifier(c));
        while (StatementSupport.atIdentifier(c)) {
            targets.add(StatementSupport.identifier(c));
        }
        return new Move(source, targets, verb.line(), verb.column(), text(start));
    }

    /** An arithmetic statement whose operands have been read, but not its size-error phrase. */
    private interface Operands {
        Arithmetic with(Optional<SizeErrorPhrase> phrase, String text);
    }

    /** Any arithmetic statement: its operands, an optional size-error phrase and an optional END- word. */
    private Statement parseArithmetic(int start, Function<Token, Operands> operands) {
        Token verb = c.advance();
        openArithmetic++;
        try {
            Operands read = header(verb, start, () -> operands.apply(verb), (phrase, text) ->
                    new AddTo(List.of(), List.of(), phrase, verb.line(), verb.column(), text));
            String header = text(start);
            Optional<SizeErrorPhrase> phrase = sizeErrorPhrase();
            c.acceptWord("END-" + verb.text());
            // The next word of a statement around it, or a period, closes it too (probe S1b).
            return read.with(phrase, header);
        } finally {
            openArithmetic--;
        }
    }

    private Operands addOperands(Token verb) {
        rejectCorresponding();
        List<Operand> addends = operands("ADD");
        if (c.atWord("TO")) {
            c.advance();
            List<RoundTarget> targets = new ArrayList<>();
            targets.add(roundTarget());
            while (StatementSupport.atIdentifier(c)) {
                targets.add(roundTarget());
            }
            if (c.atWord("GIVING")) {
                throw TokenCursor.unsupported(c.peek(), "ADD ... TO ... GIVING");
            }
            return (phrase, text) -> new AddTo(addends, targets, phrase, verb.line(), verb.column(), text);
        }
        if (c.atWord("GIVING")) {
            c.advance();
            RoundTarget giving = roundTarget();
            rejectExtraReceivers("ADD ... GIVING");
            return (phrase, text) -> new AddGiving(addends, giving, phrase, verb.line(), verb.column(), text);
        }
        throw c.expected("TO or GIVING in ADD");
    }

    private Operands subtractOperands(Token verb) {
        rejectCorresponding();
        List<Operand> subtrahends = operands("SUBTRACT");
        c.expectWord("FROM", "FROM in SUBTRACT");
        Token minuendToken = c.peek();
        Operand minuend = operand("the value to SUBTRACT FROM");
        if (c.atWord("GIVING")) {
            c.advance();
            RoundTarget giving = roundTarget();
            rejectExtraReceivers("SUBTRACT ... GIVING");
            return (phrase, text) ->
                    new SubtractGiving(subtrahends, minuend, giving, phrase, verb.line(), verb.column(), text);
        }
        RoundTarget target = receiving(minuend, minuendToken);
        rejectExtraReceivers("SUBTRACT ... FROM with several receiving fields");
        return (phrase, text) -> new SubtractFrom(subtrahends, target, phrase, verb.line(), verb.column(), text);
    }

    private Operands multiplyOperands(Token verb) {
        Operand a = operand("the multiplier");
        c.expectWord("BY", "BY in MULTIPLY");
        Token bToken = c.peek();
        Operand b = operand("the value to MULTIPLY BY");
        if (c.atWord("GIVING")) {
            c.advance();
            RoundTarget giving = roundTarget();
            rejectExtraReceivers("MULTIPLY ... GIVING");
            return (phrase, text) -> new MultiplyGiving(a, b, giving, phrase, verb.line(), verb.column(), text);
        }
        RoundTarget target = receiving(b, bToken);
        rejectExtraReceivers("MULTIPLY ... BY with several receiving fields");
        return (phrase, text) -> new MultiplyBy(a, target, phrase, verb.line(), verb.column(), text);
    }

    private Operands divideOperands(Token verb) {
        Operand first = operand("the first DIVIDE operand");
        if (c.atWord("INTO")) {
            c.advance();
            Token secondToken = c.peek();
            Operand second = operand("the value to DIVIDE INTO");
            if (c.atWord("GIVING")) {
                c.advance();
                RoundTarget giving = roundTarget();
                rejectExtraReceivers("DIVIDE ... GIVING");
                Optional<Identifier> remainder = remainder();
                return (phrase, text) -> new DivideIntoGiving(first, second, giving, remainder, phrase,
                        verb.line(), verb.column(), text);
            }
            RoundTarget target = receiving(second, secondToken);
            if (c.atWord("REMAINDER")) {
                throw c.expected("GIVING before REMAINDER"); // probe S3d
            }
            rejectExtraReceivers("DIVIDE ... INTO with several receiving fields");
            return (phrase, text) -> new DivideInto(first, target, phrase, verb.line(), verb.column(), text);
        }
        if (c.atWord("BY")) {
            c.advance();
            Operand divisor = operand("the divisor");
            c.expectWord("GIVING", "GIVING in DIVIDE ... BY");
            RoundTarget giving = roundTarget();
            rejectExtraReceivers("DIVIDE ... GIVING");
            Optional<Identifier> remainder = remainder();
            return (phrase, text) -> new DivideByGiving(first, divisor, giving, remainder, phrase,
                    verb.line(), verb.column(), text);
        }
        throw c.expected("INTO or BY in DIVIDE");
    }

    private Optional<Identifier> remainder() {
        if (!c.acceptWord("REMAINDER")) {
            return Optional.empty();
        }
        Identifier target = StatementSupport.identifier(c);
        if (c.atWord("ROUNDED")) {
            // GnuCOBOL compiles it and does not round (probe S3c).
            throw TokenCursor.unsupported(c.peek(), "ROUNDED after REMAINDER",
                    "ROUNDED after REMAINDER, which GnuCOBOL ignores,");
        }
        return Optional.of(target);
    }

    private Operands computeOperands(Token verb) {
        Identifier target = StatementSupport.identifier(c);
        boolean rounded = c.acceptWord("ROUNDED");
        if (StatementSupport.atIdentifier(c)) {
            throw TokenCursor.unsupported(c.peek(), SEVERAL_RECEIVERS, "COMPUTE with several receiving fields");
        }
        if (c.atWord("EQUAL")) {
            throw TokenCursor.unsupported(c.peek(), "COMPUTE ... EQUAL", "COMPUTE ... EQUAL (use =)");
        }
        if (!c.atOperator("=")) {
            throw c.expected("'=' in COMPUTE");
        }
        c.advance();
        Expression e = expr.expression();
        return (phrase, text) -> new Compute(target, rounded, e, phrase, verb.line(), verb.column(), text);
    }

    /**
     * {@code [ON] SIZE ERROR} and {@code NOT [ON] SIZE ERROR}, each at most once, in either order. A second one of
     * the same kind belongs to the arithmetic statement around this one (probe S1b).
     */
    private Optional<SizeErrorPhrase> sizeErrorPhrase() {
        List<Statement> onError = List.of();
        List<Statement> notOnError = List.of();
        while (atSizeError() && (c.atWord("NOT") ? notOnError : onError).isEmpty()) {
            Token first = c.peek();
            boolean not = c.acceptWord("NOT");
            String phrase = not ? "NOT ON SIZE ERROR" : "ON SIZE ERROR";
            c.acceptWord("ON");
            c.expectWord("SIZE", "SIZE ERROR");
            c.expectWord("ERROR", "ERROR after SIZE");
            enterBlock(first);
            List<Statement> statements;
            try {
                statements = statementList();
            } finally {
                blockDepth--;
            }
            if (statements.isEmpty()) {
                throw c.expected("a statement after " + phrase);
            }
            if (not) {
                notOnError = statements;
            } else {
                onError = statements;
            }
        }
        return onError.isEmpty() && notOnError.isEmpty() ? Optional.empty()
                : Optional.of(new SizeErrorPhrase(onError, notOnError));
    }

    /** Whether {@code [NOT] [ON] SIZE ERROR} comes next. */
    private boolean atSizeError() {
        int k = c.peek(0).isWord("NOT") ? 1 : 0;
        if (c.peek(k).isWord("ON")) {
            k++;
        }
        return c.peek(k).isWord("SIZE") && c.peek(k + 1).isWord("ERROR");
    }

    /** A sending operand list: at least one identifier or numeric literal. */
    private List<Operand> operands(String verb) {
        List<Operand> out = new ArrayList<>();
        out.add(operand("an identifier or numeric literal after " + verb));
        while (StatementSupport.atIdentifier(c) || c.peek().type() == TokenType.NUMERIC_LITERAL
                || StatementSupport.atZero(c)) {
            out.add(operand("an identifier or numeric literal"));
        }
        return out;
    }

    private Operand operand(String expected) {
        Token t = c.peek();
        if (t.type() == TokenType.NUMERIC_LITERAL) {
            c.advance();
            return ExpressionParser.numberLiteral(t);
        }
        if (StatementSupport.atIdentifier(c)) {
            return StatementSupport.identifier(c);
        }
        if (StatementSupport.atZero(c)) {
            throw TokenCursor.unsupported(t, "ZERO in an arithmetic statement",
                    t.text() + " as an operand here (write 0)");
        }
        rejectUnsupportedOperandWord(t);
        throw c.expected(expected);
    }

    /** MOVE source / DISPLAY operand: identifier, numeric or alphanumeric literal, ZERO or SPACE. */
    private DisplayOperand valueOperand(String expected) {
        Token t = c.peek();
        switch (t.type()) {
            case NUMERIC_LITERAL -> {
                c.advance();
                return ExpressionParser.numberLiteral(t);
            }
            case ALPHANUMERIC_LITERAL -> {
                c.advance();
                return new StringLiteral(t.text(), t.line(), t.column());
            }
            case WORD -> {
                if (StatementSupport.atFigurative(c)) {
                    return StatementSupport.figurative(c);
                }
                if (StatementSupport.atIdentifier(c)) {
                    return StatementSupport.identifier(c);
                }
                rejectUnsupportedOperandWord(t);
                throw c.expected(expected);
            }
            default -> throw c.expected(expected);
        }
    }

    private static void rejectUnsupportedOperandWord(Token t) {
        if (t.isWord("FUNCTION")) {
            throw TokenCursor.unsupported(t, "FUNCTION", "FUNCTION (intrinsic functions)");
        }
        if (t.type() == TokenType.WORD && Keywords.UNSUPPORTED_FIGURATIVES.contains(t.text())) {
            throw TokenCursor.unsupported(t, t.text(), "The figurative constant " + t.text());
        }
    }

    private boolean isValueOperandStart() {
        Token t = c.peek();
        return switch (t.type()) {
            case NUMERIC_LITERAL, ALPHANUMERIC_LITERAL -> true;
            case WORD -> StatementSupport.atFigurative(c)
                    || Keywords.UNSUPPORTED_FIGURATIVES.contains(t.text()) || t.isWord("FUNCTION")
                    || StatementSupport.atIdentifier(c);
            default -> false;
        };
    }

    private RoundTarget roundTarget() {
        Identifier id = StatementSupport.identifier(c);
        boolean rounded = c.acceptWord("ROUNDED");
        return new RoundTarget(id.name(), rounded, id.line(), id.column());
    }

    /** Turns the already parsed operand into the receiving field; a literal cannot receive a result. */
    private RoundTarget receiving(Operand parsed, Token at) {
        if (!(parsed instanceof Identifier id)) {
            throw TokenCursor.expectedAt(at, "an identifier to receive the result");
        }
        boolean rounded = c.acceptWord("ROUNDED");
        if (c.atWord("GIVING")) {
            Token g = c.peek();
            throw new ParseException("ROUNDED belongs after the GIVING field, not before GIVING", g.line(), g.column());
        }
        return new RoundTarget(id.name(), rounded, id.line(), id.column());
    }

    private void rejectExtraReceivers(String what) {
        if (StatementSupport.atIdentifier(c)) {
            throw TokenCursor.unsupported(c.peek(), SEVERAL_RECEIVERS, what);
        }
    }

    private void rejectCorresponding() {
        if (c.atWord("CORRESPONDING") || c.atWord("CORR")) {
            throw TokenCursor.unsupported(c.peek(), "CORRESPONDING");
        }
    }

    // ------------------------------------------------------------------ IF

    private Statement parseIf(int start) {
        Token verb = c.advance();
        enterBlock(verb);
        openIfs++;
        try {
            Condition cond = header(verb, start, expr::condition, UNREAD);
            c.acceptWord("THEN");
            String header = text(start);
            List<Statement> thenBranch = statementList();
            List<Statement> elseBranch = List.of();
            if (c.atWord("ELSE")) {
                Token elseToken = c.advance();
                elseBranch = statementList();
                if (elseBranch.isEmpty()) {
                    throw new ParseException("ELSE must be followed by a statement; GnuCOBOL rejects an empty ELSE",
                            elseToken.line(), elseToken.column());
                }
            } else if (thenBranch.isEmpty()) {
                // GnuCOBOL accepts an empty THEN only in front of an ELSE that has statements.
                throw new ParseException("IF must be followed by a statement; GnuCOBOL rejects an IF without one",
                        verb.line(), verb.column());
            }
            Token end = c.peek();
            if (end.isWord("END-IF")) {
                c.advance();
            } else if (end.isWord("END-PERFORM") && openInlinePerforms > 0) {
                throw new ParseException("END-PERFORM while the IF at line " + verb.line()
                        + " is still open; close the IF with END-IF first", end.line(), end.column());
            }
            // A period, ELSE (belonging to an outer IF), END-PERFORM or end of source closes it implicitly.
            return new If(cond, thenBranch, elseBranch, verb.line(), verb.column(), header);
        } finally {
            openIfs--;
            blockDepth--;
        }
    }

    // ------------------------------------------------------------------ EVALUATE

    private Statement parseEvaluate(int start) {
        Token verb = c.advance();
        enterBlock(verb);
        openEvaluates++;
        boolean outerSearch = searchOpen;
        searchOpen = false;
        try {
            // No subjects: a scan could not read them, so the WHEN objects mean nothing either.
            List<EvaluateSubject> subjects = header(verb, start, this::evaluateSubjects, List.of());
            String header = text(start);
            if (!c.atWord("WHEN")) {
                throw c.expected("WHEN or ALSO in EVALUATE");
            }
            List<WhenBranch> branches = new ArrayList<>();
            while (c.atWord("WHEN")) {
                branches.add(whenBranch(verb, start, subjects, branches));
            }
            WhenBranch last = branches.get(branches.size() - 1);
            Token end = c.peek();
            if (c.atWord("END-EVALUATE")) {
                boolean behindExit = exitEnd == c.position();
                c.advance();
                if (behindExit) {
                    exitEnd = c.position();
                }
            } else if (last.statements().isEmpty() && end.type() == TokenType.WORD) {
                throw new ParseException("A WHEN without statements must be followed by END-EVALUATE or a period",
                        end.line(), end.column());
            }
            // A period, or the end of an IF or PERFORM around it, closes it implicitly.
            if (last.statements().isEmpty()) {
                emptyWhenEnd = c.position();
                emptyOther = last.isOther();
            }
            return new Evaluate(subjects.isEmpty() ? List.of(new EvaluateSubject.Truth(true)) : subjects, branches,
                    verb.line(), verb.column(), header);
        } finally {
            searchOpen = outerSearch;
            openEvaluates--;
            blockDepth--;
        }
    }

    private List<EvaluateSubject> evaluateSubjects() {
        List<EvaluateSubject> subjects = new ArrayList<>();
        do {
            subjects.add(expr.evaluateSubject());
        } while (c.acceptWord("ALSO"));
        return subjects;
    }

    /** The WHEN phrases at the cursor and their statements. Only the last branch may have none (probe S5e). */
    private WhenBranch whenBranch(Token verb, int start, List<EvaluateSubject> subjects, List<WhenBranch> before) {
        Token when = c.peek();
        if (!before.isEmpty() && before.get(before.size() - 1).isOther()) {
            throw new ParseException("WHEN OTHER must be the last WHEN of its EVALUATE", when.line(), when.column());
        }
        List<WhenPhrase> phrases = new ArrayList<>();
        while (c.atWord("WHEN") && !c.peek(1).isWord("OTHER")) {
            phrases.add(whenPhrase(verb, start, subjects));
        }
        if (phrases.isEmpty()) {
            c.advance();
            c.advance();
        }
        if (c.atWord("WHEN") && !phrases.isEmpty() || phrases.isEmpty() && before.isEmpty()) {
            Token at = phrases.isEmpty() ? when : c.peek();
            throw new ParseException("WHEN OTHER must follow a WHEN that has statements", at.line(), at.column());
        }
        List<Statement> statements = statementList();
        if (emptyWhenEnd == c.position() && (c.atWord("END-EVALUATE") || c.atWord("WHEN") && !emptyOther)) {
            // GnuCOBOL runs off the end of the inner EVALUATE there (probes S5m, S5p).
            UnsupportedFeatureException e = new UnsupportedFeatureException("Empty WHEN at the end of a WHEN",
                    "An EVALUATE that ends with an empty WHEN is not supported as the last statement of another WHEN,"
                    + " because GnuCOBOL then misplaces its end; put CONTINUE behind the empty WHEN",
                    when.line(), when.column());
            if (!c.collecting()) {
                throw e;
            }
            report(e, verb);
        }
        if (exitEnd == c.position() && c.atWord("WHEN")) {
            // For GnuCOBOL there is no statement in front of this WHEN; it may take a later branch then (probe S11i).
            UnsupportedFeatureException e = new UnsupportedFeatureException("EXIT in front of WHEN",
                    "EXIT directly in front of the next WHEN is not supported, because GnuCOBOL may then run a"
                    + " later WHEN instead of this one; write CONTINUE", when.line(), when.column());
            if (!c.collecting()) {
                throw e;
            }
            report(e, verb);
        }
        return new WhenBranch(phrases, statements, when.line(), when.column());
    }

    private WhenPhrase whenPhrase(Token verb, int start, List<EvaluateSubject> subjects) {
        Token when = c.peek();
        int from = c.position();
        c.advance();
        List<WhenObject> unread = Collections.nCopies(Math.max(1, subjects.size()), new WhenObject.Any());
        List<WhenObject> objects = unread;
        if (subjects.isEmpty()) {
            int reached = c.position();
            skipToStatement();
            c.markSkipped(reached);
        } else {
            objects = header(verb, start, () -> whenObjects(when, subjects), unread);
        }
        return new WhenPhrase(objects, when.line(), when.column(), text(from));
    }

    private List<WhenObject> whenObjects(Token when, List<EvaluateSubject> subjects) {
        List<WhenObject> objects = new ArrayList<>();
        for (EvaluateSubject subject : subjects) {
            if (!objects.isEmpty() && !c.acceptWord("ALSO")) {
                break;
            }
            objects.add(expr.whenObject(subject));
        }
        if (objects.size() < subjects.size() || c.atWord("ALSO")) {
            throw new ParseException("WHEN needs one object for each of the " + subjects.size()
                    + " subjects of EVALUATE", when.line(), when.column());
        }
        return objects;
    }

    // ------------------------------------------------------------------ PERFORM

    private Statement parsePerform(int start) {
        Token verb = c.advance();
        Token t = c.peek();
        boolean inline;
        boolean once = false;
        if (t.type() == TokenType.NUMERIC_LITERAL) {
            if (c.isNumericParagraph(t) && !c.peek(1).isWord("TIMES")) {
                throw numericName(t);
            }
            inline = true;
        } else if (t.isWord("UNTIL") || t.isWord("VARYING") || t.isWord("WITH") || t.isWord("TEST")) {
            inline = true;
        } else if (StatementSupport.atIdentifier(c)) {
            inline = c.peek(1).isWord("TIMES");
        } else if (t.type() == TokenType.WORD && Keywords.isVerb(t.text())) {
            UnsupportedFeatureException e =
                    TokenCursor.unsupported(t, "Inline PERFORM without TIMES, UNTIL or VARYING");
            if (!c.collecting()) {
                throw e;
            }
            report(e, verb);
            inline = true;
            once = true;
        } else {
            throw c.expected("a paragraph name, TIMES, UNTIL or VARYING after PERFORM");
        }

        if (!inline) {
            Identifier para = StatementSupport.identifier(c);
            if (c.atWord("THRU") || c.atWord("THROUGH")) {
                throw TokenCursor.unsupported(c.peek(), "PERFORM ... THRU", "PERFORM ... " + c.peek().text());
            }
            PerformKind kind = header(verb, start, () -> performKind(true), new PerformOnce());
            return new Perform(Optional.of(para), kind, List.of(), verb.line(), verb.column(), text(start));
        }

        PerformKind kind = once ? new PerformOnce()
                : header(verb, start, () -> performKind(false), new PerformOnce());
        String header = text(start);
        enterBlock(verb);
        openInlinePerforms++;
        try {
            List<Statement> body = statementList();
            Token end = c.peek();
            if (end.isWord("END-PERFORM")) {
                c.advance();
                return new Perform(Optional.empty(), kind, body, verb.line(), verb.column(), header);
            }
            if (end.type() == TokenType.PERIOD) {
                throw new ParseException("Period inside the inline PERFORM at line " + verb.line()
                        + "; an inline PERFORM must end with END-PERFORM", end.line(), end.column());
            }
            throw c.expected("END-PERFORM to close the inline PERFORM at line " + verb.line());
        } finally {
            openInlinePerforms--;
            blockDepth--;
        }
    }

    /** The phrase after the paragraph name (out-of-line) or after PERFORM (inline). */
    private PerformKind performKind(boolean outOfLine) {
        Token t = c.peek();
        boolean countStart = t.type() == TokenType.NUMERIC_LITERAL || StatementSupport.atIdentifier(c);
        if (countStart && c.peek(1).isWord("TIMES")) {
            Operand count = timesCount();
            c.advance(); // TIMES
            return new PerformTimes(count);
        }
        if (t.type() == TokenType.NUMERIC_LITERAL) {
            c.advance();
            throw c.expected("TIMES after the PERFORM count");
        }
        testBefore();
        if (c.atWord("UNTIL")) {
            c.advance();
            return new PerformUntil(expr.condition());
        }
        if (c.atWord("VARYING")) {
            c.advance();
            Identifier control = StatementSupport.identifier(c);
            c.expectWord("FROM", "FROM in PERFORM VARYING");
            Operand from = operand("the FROM value of PERFORM VARYING");
            c.expectWord("BY", "BY in PERFORM VARYING");
            Operand by = operand("the BY value of PERFORM VARYING");
            if (c.atWord("WITH") || c.atWord("TEST")) {
                throw c.expected("UNTIL in PERFORM VARYING (WITH TEST BEFORE goes before VARYING)");
            }
            c.expectWord("UNTIL", "UNTIL in PERFORM VARYING");
            Condition until = expr.condition();
            if (c.atWord("AFTER")) {
                throw TokenCursor.unsupported(c.peek(), "PERFORM VARYING ... AFTER");
            }
            return new PerformVarying(control, from, by, until);
        }
        if (outOfLine) {
            return new PerformOnce();
        }
        throw c.expected("TIMES, UNTIL or VARYING in the inline PERFORM");
    }

    /** Accepts {@code WITH TEST BEFORE} / {@code TEST BEFORE}; rejects TEST AFTER. */
    private void testBefore() {
        Token first = c.peek();
        if (!first.isWord("WITH") && !first.isWord("TEST")) {
            return;
        }
        if (first.isWord("WITH")) {
            c.advance();
        }
        c.expectWord("TEST", "TEST after WITH");
        if (c.atWord("AFTER")) {
            throw TokenCursor.unsupported(first, "PERFORM WITH TEST AFTER");
        }
        c.expectWord("BEFORE", "BEFORE or AFTER after TEST");
        if (!c.atWord("UNTIL") && !c.atWord("VARYING")) {
            throw c.expected("UNTIL or VARYING after WITH TEST BEFORE");
        }
    }

    private Operand timesCount() {
        Token t = c.peek();
        if (t.type() == TokenType.NUMERIC_LITERAL) {
            if (!t.text().chars().allMatch(ch -> ch >= '0' && ch <= '9')) {
                throw new ParseException("The PERFORM TIMES count " + t.text() + " must be an unsigned integer",
                        t.line(), t.column());
            }
            c.advance();
            return ExpressionParser.numberLiteral(t);
        }
        return StatementSupport.identifier(c);
    }

    // ------------------------------------------------------------------ DISPLAY, ACCEPT

    private Statement parseDisplay(int start) {
        Token verb = c.advance();
        List<DisplayOperand> operands = new ArrayList<>();
        operands.add(valueOperand("a value to DISPLAY"));
        while (isValueOperandStart()) {
            operands.add(valueOperand("a value to DISPLAY"));
        }
        rejectUpon();
        boolean noAdvancing = false;
        if (c.atWord("WITH") || c.atWord("NO")) {
            c.acceptWord("WITH");
            c.expectWord("NO", "NO ADVANCING after WITH");
            c.expectWord("ADVANCING", "ADVANCING after NO");
            noAdvancing = true;
        }
        rejectUpon();
        return new Display(operands, noAdvancing, verb.line(), verb.column(), text(start));
    }

    private void rejectUpon() {
        if (c.atWord("UPON")) {
            throw TokenCursor.unsupported(c.peek(), "DISPLAY UPON");
        }
    }

    private Statement parseAccept(int start) {
        Token verb = c.advance();
        Identifier target = StatementSupport.identifier(c);
        if (c.atWord("FROM")) {
            throw TokenCursor.unsupported(c.peek(), "ACCEPT FROM");
        }
        if (c.atWord("COUNT") || c.atWord("MESSAGE") && c.peek(1).isWord("COUNT")) {
            throw TokenCursor.unsupported(c.peek(), "ACCEPT MESSAGE COUNT");
        }
        return new Accept(target, verb.line(), verb.column(), text(start));
    }

    /** Only {@code SET condition-name ... TO TRUE}. */
    private Statement parseSet(int start) {
        Token verb = c.peek();
        int to = 1;
        while (c.peek(to).type() == TokenType.WORD && !Keywords.isReserved(c.peek(to).text())) {
            to++;
        }
        if (!c.peek(to).isWord("TO") || !c.peek(to + 1).isWord("TRUE")) {
            boolean toFalse = c.peek(to).isWord("TO") && c.peek(to + 1).isWord("FALSE");
            throw TokenCursor.unsupported(verb, toFalse ? "SET ... TO FALSE" : "SET",
                    toFalse ? "SET ... TO FALSE" : "The SET statement (except SET condition-name TO TRUE)");
        }
        c.advance();
        List<Identifier> conditions = new ArrayList<>();
        do {
            conditions.add(StatementSupport.identifier(c));
        } while (StatementSupport.atIdentifier(c));
        c.expectWord("TO", "TO in SET");
        c.expectWord("TRUE", "TRUE in SET");
        return new SetTrue(conditions, verb.line(), verb.column(), text(start));
    }

    // ------------------------------------------------------------------ INITIALIZE, EXIT

    private Statement parseInitialize(int start) {
        Token verb = c.advance();
        List<Identifier> targets = new ArrayList<>();
        do {
            targets.add(StatementSupport.identifier(c));
        } while (StatementSupport.atIdentifier(c));
        if (c.atWord("THEN") && c.peek(1).isWord("REPLACING")) {
            c.advance();
        }
        rejectInitializePhrase();
        List<Initialize.Replacement> replacing = new ArrayList<>();
        if (c.acceptWord("REPLACING")) {
            do {
                replacing.add(replacement(replacing));
            } while (atCategory());
            rejectInitializePhrase();
        }
        return new Initialize(targets, replacing, verb.line(), verb.column(), text(start));
    }

    private boolean atCategory() {
        Token t = c.peek();
        return t.type() == TokenType.WORD && Keywords.CATEGORIES.contains(t.text());
    }

    /** {@code NUMERIC|ALPHANUMERIC [DATA] BY value}. */
    private Initialize.Replacement replacement(List<Initialize.Replacement> before) {
        Token word = c.peek();
        if (!atCategory()) {
            throw c.expected("NUMERIC or ALPHANUMERIC after REPLACING");
        }
        if (!word.isWord("NUMERIC") && !word.isWord("ALPHANUMERIC")) {
            throw TokenCursor.unsupported(word, "INITIALIZE REPLACING " + word.text());
        }
        Initialize.Category category = Initialize.Category.valueOf(word.text());
        if (before.stream().anyMatch(r -> r.category() == category)) {
            throw TokenCursor.unsupported(word, "Category replaced twice", "INITIALIZE REPLACING with " + word.text()
                    + " twice, where GnuCOBOL ignores the second value,"); // probe S7e
        }
        c.advance();
        c.acceptWord("DATA");
        c.expectWord("BY", "BY after " + word.text() + " in REPLACING");
        return new Initialize.Replacement(category, valueOperand("a value after BY"));
    }

    /** The other phrases of INITIALIZE, which GnuCOBOL knows from later standards. */
    private void rejectInitializePhrase() {
        Token t = c.peek();
        if (t.type() != TokenType.WORD) {
            return;
        }
        String phrase = switch (t.text()) {
            case "WITH", "FILLER" -> "WITH FILLER";
            case "ALL", "VALUE" -> "TO VALUE";
            case "TO" -> c.peek(1).isWord("VALUE") ? "TO VALUE" : "TO DEFAULT";
            case "DEFAULT" -> "TO DEFAULT";
            case "THEN" -> "THEN";
            default -> atCategory() ? "TO VALUE" : null;
        };
        if (phrase != null) {
            throw TokenCursor.unsupported(t, "INITIALIZE ... " + phrase);
        }
    }

    /** EXIT PARAGRAPH and the like do something, unlike EXIT alone. */
    private void rejectExitForms(Token verb) {
        Token t = c.peek(1);
        if (t.isWord("PERFORM") && c.peek(2).isWord("CYCLE")) {
            throw TokenCursor.unsupported(verb, "EXIT PERFORM CYCLE");
        }
        if (t.type() == TokenType.WORD && EXIT_FORMS.contains(t.text())) {
            throw TokenCursor.unsupported(verb, "EXIT " + t.text());
        }
    }

    private static final Set<String> EXIT_FORMS = Set.of("PARAGRAPH", "SECTION", "PERFORM", "PROGRAM", "FUNCTION");

    // ------------------------------------------------------------------ nesting guard

    private void enterBlock(Token at) {
        if (blockDepth >= MAX_BLOCK_DEPTH) {
            throw new ParseException("IF, EVALUATE, PERFORM and ON SIZE ERROR are nested more than " + MAX_BLOCK_DEPTH
                    + " levels deep", at.line(), at.column());
        }
        blockDepth++;
    }
}
