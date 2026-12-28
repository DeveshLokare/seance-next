package dev.seance.core.semantic;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.seance.core.ParseException;
import dev.seance.core.SeanceException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.Accept;
import dev.seance.core.ast.AddGiving;
import dev.seance.core.ast.AddTo;
import dev.seance.core.ast.AlphanumericPic;
import dev.seance.core.ast.And;
import dev.seance.core.ast.Arithmetic;
import dev.seance.core.ast.BinOp;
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
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.ast.StringValue;
import dev.seance.core.ast.SubtractFrom;
import dev.seance.core.ast.SubtractGiving;
import dev.seance.core.ast.UnaryMinus;
import dev.seance.core.ast.Value;
import dev.seance.core.ast.ValueRange;
import dev.seance.core.ast.WhenBranch;
import dev.seance.core.ast.WhenPhrase;
import dev.seance.core.coverage.CoverageCollector;

/**
 * Semantic checks of Req 17. Walks the program in source order (data division, leading statements,
 * paragraphs) and then checks the PERFORM graph for cycles. Returns the same Program instance on
 * success.
 */
public final class Validator {

    public Program validate(Program program) {
        Run run = new Run(null);
        try {
            return run.validate(program);
        } catch (SeanceException e) {
            throw e;
        } catch (RuntimeException | Error e) {
            throw internalError(e, run.line, run.column);
        }
    }

    /**
     * Checks a program that a coverage scan has read: records every unsupported construct in {@code coverage}
     * instead of stopping at the first one, and ignores names that the scan knows too little about.
     */
    public void scan(Program program, CoverageCollector coverage) {
        new Run(coverage).scan(program);
    }

    /** The checks without the exception boundary; used by robustness tests to detect internal bugs. */
    Program validateUnguarded(Program program) {
        return new Run(null).validate(program);
    }

    static ParseException internalError(Throwable cause, int line, int column) {
        return new ParseException("Internal error while validating the program (" + cause.getClass().getSimpleName()
                + "); please report this source", Math.max(1, line), Math.max(1, column), cause);
    }

    /** Operand kinds for type checks. */
    private enum Kind { NUMERIC, ALPHANUMERIC, ZERO }

    static final String DIVISION_IN_CONDITION = "Division by a variable, an expression or zero inside a condition is not supported, because"
            + " GnuCOBOL's divide-by-zero behaviour in conditions is inconsistent. Compute the value into a field"
            + " first (COMPUTE WS-TEMP = A / B) and compare that field instead.";

    private static final Set<String> REGISTERS = Set.of("RETURN-CODE", "TALLY", "SORT-RETURN",
            "NUMBER-OF-CALL-PARAMETERS", "WHEN-COMPILED", "XML-CODE", "JSON-CODE", "LINE-COUNTER", "PAGE-COUNTER",
            "LINAGE-COUNTER");
    /** Registers whose names a program may declare itself. */
    private static final Set<String> SOFT_REGISTERS = Set.of("COB-CRT-STATUS", "DEBUG-ITEM", "DEBUG-LINE", "DEBUG-NAME",
            "DEBUG-SUB-1", "DEBUG-SUB-2", "DEBUG-SUB-3", "DEBUG-CONTENTS");

    /** Ends one check of a coverage scan without a result, because a name in it was not read completely. */
    private static final class UncertainName extends RuntimeException {
        private static final long serialVersionUID = 1L;
        static final UncertainName INSTANCE = new UncertainName();

        private UncertainName() {
            super(null, null, false, false);
        }
    }

    private static final class Run {
        /** Null in a translation, where the first error ends validation. */
        private final CoverageCollector coverage;
        private SymbolTable symbols;
        /** Position of the statement being checked, for the exception boundary. */
        int line = 1;
        int column = 1;
        /** What the INITIALIZE statements checked so far store, see {@link #MAX_INITIALIZED}. */
        private long initialized;

        Run(CoverageCollector coverage) {
            this.coverage = coverage;
        }

        void scan(Program program) {
            symbols = new SymbolTable(program, coverage);
            program.workingStorage().forEach(this::scanValue);
            program.leadingStatements().forEach(this::scan);
            program.paragraphs().forEach(p -> p.statements().forEach(this::scan));
            line = 0;
            column = 0;
            check(() -> checkPerformCycles(program));
        }

        private void scanValue(DataItem item) {
            if (!coverage.isUncertain(item.name(), true)) {
                check(() -> checkOwnValue(item));
            }
            item.children().forEach(this::scanValue);
        }

        /** The parts of a block are checked one by one, so that a finding in one does not hide the others. */
        private void scan(Statement s) {
            at(s);
            switch (s) {
                case If x -> {
                    check(() -> condition(x.condition()));
                    x.blocks().forEach(b -> b.forEach(this::scan));
                }
                case Evaluate x -> {
                    check(() -> x.subjects().forEach(this::subject));
                    whenPhrases(x).forEach(p -> check(() -> whenPhrase(x, p)));
                    x.blocks().forEach(b -> b.forEach(this::scan));
                }
                case Arithmetic x -> {
                    check(() -> operands(x));
                    x.blocks().forEach(b -> b.forEach(this::scan));
                }
                case Sentence x -> x.statements().forEach(this::scan);
                case Perform x -> {
                    check(() -> performTarget(x));
                    check(() -> performKind(x.kind()));
                    x.inlineBody().forEach(this::scan);
                }
                default -> check(() -> statement(s));
            }
        }

        private void check(Runnable check) {
            try {
                check.run();
            } catch (UnsupportedFeatureException e) {
                if (line == 0) {
                    coverage.unsupported(e, e.line(), e.column());
                } else {
                    coverage.unsupported(e, line, column);
                }
            } catch (ParseException e) {
                coverage.stopped(e);
            } catch (UncertainName e) {
                // Nothing can be said about this part.
            }
        }

        /** Runs both checks. In a scan, a name in the first that was not read completely does not hide the second. */
        private void both(Runnable first, Runnable second) {
            UncertainName uncertain = null;
            try {
                first.run();
            } catch (UncertainName e) {
                uncertain = e;
            }
            second.run();
            if (uncertain != null) {
                throw uncertain;
            }
        }

        private void at(Statement s) {
            line = pos(s.line());
            column = pos(s.column());
        }

        Program validate(Program program) {
            symbols = new SymbolTable(program);
            for (DataItem item : program.workingStorage()) {
                checkValue(item);
            }
            for (Statement s : program.leadingStatements()) {
                statement(s);
            }
            for (Paragraph p : program.paragraphs()) {
                p.statements().forEach(this::statement);
            }
            checkPerformCycles(program);
            return program;
        }

        // ---------------------------------------------------------------- data

        private void checkValue(DataItem item) {
            checkOwnValue(item);
            for (DataItem child : item.children()) {
                checkValue(child);
            }
        }

        private void checkOwnValue(DataItem item) {
            for (ConditionName c : item.conditionNames()) {
                for (ValueRange range : c.values()) {
                    conditionValue(item, c, range.low());
                    range.high().ifPresent(high -> conditionValue(item, c, high));
                }
            }
            if (item.value().isPresent() && item.pic().isPresent()) {
                boolean numeric = item.pic().get() instanceof NumericPic;
                if (item.pic().get() instanceof NumericPic pic && !pic.signed()
                        && item.value().get() instanceof NumericValue nv && nv.value().signum() < 0) {
                    // cobc: "data item not signed" (probe N17)
                    throw new ParseException("Data item " + item.name() + " is not signed, so it cannot have the"
                            + " negative VALUE " + nv.value().toPlainString(),
                            pos(item.valueLine()), pos(item.valueColumn()));
                }
                if (numeric && item.value().get() instanceof FigurativeValue f) {
                    nonNumericConstant(f.kind(), f.pattern(), "a numeric VALUE", pos(item.valueLine()),
                            pos(item.valueColumn()));
                    if (f.kind() == Figurative.ALL && item.pic().get() instanceof NumericPic p
                            && (p.signed() || p.decDigits() > 0)) {
                        throw new UnsupportedFeatureException("VALUE ALL on a signed or decimal item",
                                "VALUE ALL is only supported for text items and unsigned integers",
                                pos(item.valueLine()), pos(item.valueColumn()));
                    }
                }
                boolean mismatch = switch (item.value().get()) {
                    case NumericValue v -> !numeric;
                    case StringValue v -> numeric;
                    case FigurativeValue v -> numeric && v.kind() == Figurative.SPACE;
                };
                if (mismatch) {
                    String what = numeric ? "an alphanumeric VALUE" : "a numeric VALUE";
                    throw new ParseException("Data item " + item.name() + " has " + what + " that does not match its PIC",
                            pos(item.valueLine()), pos(item.valueColumn()));
                }
            }
        }

        /** cobc: "literal type does not match numeric data type" (probes S4c, S13b). */
        private static void conditionValue(DataItem item, ConditionName c, Value v) {
            boolean numericItem = item.pic().orElse(null) instanceof NumericPic;
            boolean fits = switch (v) {
                case NumericValue n -> numericItem;
                case StringValue s -> !numericItem;
                case FigurativeValue f -> !numericItem || f.kind() == Figurative.ZERO;
            };
            if (!fits) {
                throw new ParseException("A value of condition name " + c.name() + " does not match the PIC of its item",
                        pos(c.line()), pos(c.column()));
            }
        }

        /**
         * HIGH-VALUES, LOW-VALUES, QUOTES and {@code ALL 'AB'} leave non-numeric data in a numeric item (probe S9b),
         * and an ALL literal has no defined place for decimals.
         */
        private static void nonNumericConstant(Figurative kind, String pattern, String where, int line, int column) {
            boolean digits = pattern.chars().allMatch(ch -> ch >= '0' && ch <= '9');
            if (kind != Figurative.SPACE && !digits) {
                throw new UnsupportedFeatureException("Non-numeric constant in a numeric item",
                        kind.cobol() + " in " + where + " is not supported", line, column);
            }
        }

        // ---------------------------------------------------------------- statements

        private void statement(Statement s) {
            at(s);
            switch (s) {
                case Move m -> move(m);
                case Arithmetic x -> {
                    operands(x);
                    x.blocks().forEach(b -> b.forEach(this::statement));
                }
                case If x -> {
                    condition(x.condition());
                    x.blocks().forEach(b -> b.forEach(this::statement));
                }
                case Evaluate x -> {
                    x.subjects().forEach(this::subject);
                    whenPhrases(x).forEach(p -> whenPhrase(x, p));
                    x.blocks().forEach(b -> b.forEach(this::statement));
                }
                case Sentence x -> x.statements().forEach(this::statement);
                case NextSentence x -> {
                }
                case Perform x -> perform(x);
                case Display x -> x.operands().forEach(this::displayOperand);
                case Accept x -> elementary(x.target(), "ACCEPT");
                case StopRun x -> {
                }
                case Goback x -> {
                }
                case Continue x -> {
                }
                case SetTrue x -> x.names().forEach(this::conditionName);
                case Initialize x -> initialize(x);
                case Exit x -> {
                }
            }
        }

        /**
         * The most stores that all INITIALIZE statements of a program may expand to. Without a limit a short source
         * that names a large group again and again gives an enormous Java program.
         */
        private static final int MAX_INITIALIZED = 20_000;
        /** A long literal counts as one more store for every this many characters. */
        private static final int LITERAL_UNIT = 50;

        /** The targets, and every value by the rules of the MOVE to each item that gets it (probe S7b). */
        private void initialize(Initialize x) {
            List<DataItem> targets = x.targets().stream().map(this::initializeTarget).toList();
            x.replacing().forEach(r -> sendingKind(r.value(), "INITIALIZE"));
            long cost = 1 + x.replacing().stream().mapToLong(r -> literalLength(r.value()) / LITERAL_UNIT).sum();
            for (DataItem target : targets) {
                List<DataItem> items = target.initializedItems();
                initialized += items.size() * cost;
                if (initialized > MAX_INITIALIZED) {
                    throw new UnsupportedFeatureException("INITIALIZE of too many items",
                            "INITIALIZE statements that set more than " + MAX_INITIALIZED
                            + " items in one program are not supported", line(x), column(x));
                }
                for (DataItem item : items) {
                    DisplayOperand value = x.valueFor(item);
                    if (value != null && (coverage == null || !coverage.isUncertain(item.name(), true))) {
                        movable(value, sendingKind(value, "INITIALIZE"), item, x);
                    }
                }
            }
        }

        private static int literalLength(DisplayOperand value) {
            return switch (value) {
                case StringLiteral s -> s.value().length();
                case FigurativeOperand f -> f.all().length();
                case NumberLiteral n -> n.text().length();
                case Identifier id -> 0;
            };
        }

        private DataItem initializeTarget(Identifier id) {
            DataItem item = symbols.dataItem(id.name()).filter(DataItem::isGroup).orElse(null);
            if (item == null) {
                return elementary(id, "INITIALIZE");
            }
            if (coverage != null && coverage.isUncertain(id.name(), true)) {
                throw UncertainName.INSTANCE;
            }
            return item;
        }

        /** The items and the expression of an arithmetic statement, without the statements in its size-error phrase. */
        private void operands(Arithmetic statement) {
            switch (statement) {
                case AddTo a -> {
                    a.addends().forEach(this::numericOperand);
                    a.targets().forEach(this::numericTarget);
                }
                case AddGiving a -> {
                    a.addends().forEach(this::numericOperand);
                    numericTarget(a.giving());
                }
                case SubtractFrom x -> {
                    x.subtrahends().forEach(this::numericOperand);
                    numericTarget(x.target());
                }
                case SubtractGiving x -> {
                    x.subtrahends().forEach(this::numericOperand);
                    numericOperand(x.minuend());
                    numericTarget(x.giving());
                }
                case MultiplyBy x -> {
                    numericOperand(x.multiplier());
                    numericTarget(x.target());
                }
                case MultiplyGiving x -> {
                    numericOperand(x.a());
                    numericOperand(x.b());
                    numericTarget(x.giving());
                }
                case DivideInto x -> {
                    numericOperand(x.divisor());
                    numericTarget(x.target());
                }
                case DivideIntoGiving x -> {
                    numericOperand(x.divisor());
                    numericOperand(x.dividend());
                    numericTarget(x.giving());
                    x.remainder().ifPresent(id -> numericItem(id, "arithmetic"));
                }
                case DivideByGiving x -> {
                    numericOperand(x.dividend());
                    numericOperand(x.divisor());
                    numericTarget(x.giving());
                    x.remainder().ifPresent(id -> numericItem(id, "arithmetic"));
                }
                case Compute x -> {
                    both(() -> numericItem(x.target(), "COMPUTE"), () -> arithmetic(x.expr()));
                    constantValue(x.expr());
                    if (x.sizeError().isPresent()) {
                        zeroPower(x.expr());
                    }
                }
            }
        }

        /** GnuCOBOL takes the size error branch for 0 ** 0, although it stores the result 1 (probe S1i). */
        private static void zeroPower(Expression e) {
            switch (e) {
                case BinaryOp b -> {
                    zeroPower(b.left());
                    zeroPower(b.right());
                    BigDecimal base = ConstantFolding.literal(b.left());
                    boolean never = base != null && (base.signum() != 0 || base.scale() <= 0);
                    if (b.op() == BinOp.POW && !never && b.right() instanceof NumberLiteral n && n.value().signum() == 0) {
                        Identifier at = leftmost(b);
                        throw new UnsupportedFeatureException("** 0 with ON SIZE ERROR",
                                "A power with the exponent 0 in a statement with ON SIZE ERROR is not supported, because"
                                + " GnuCOBOL runs the size error branch for 0 ** 0 and still stores 1; write 1 instead",
                                pos(at.line()), pos(at.column()));
                    }
                }
                case UnaryMinus u -> zeroPower(u.operand());
                default -> {
                }
            }
        }

        private void subject(EvaluateSubject subject) {
            switch (subject) {
                case EvaluateSubject.Of s -> {
                    rejectDivision(s.value());
                    comparand(s.value());
                }
                case EvaluateSubject.Test s -> condition(s.condition());
                case EvaluateSubject.Truth s -> {
                }
            }
        }

        private static List<WhenPhrase> whenPhrases(Evaluate e) {
            return e.branches().stream().map(WhenBranch::phrases).flatMap(List::stream).toList();
        }

        /** Every comparison that a WHEN stands for has to follow the rules of an ordinary condition. */
        private void whenPhrase(Evaluate e, WhenPhrase phrase) {
            e.tests(phrase).ifPresent(tests -> tests.forEach(this::condition));
        }

        private SymbolTable.ConditionEntry conditionName(Identifier id) {
            SymbolTable.ConditionEntry entry = symbols.condition(id.name()).orElse(null);
            if (entry == null) {
                if (coverage != null && coverage.isUncertain(id.name(), symbols.dataItem(id.name()).isPresent())) {
                    throw UncertainName.INSTANCE;
                }
                throw new ParseException(id.name() + " is not a condition name (level 88)", pos(id.line()),
                        pos(id.column()));
            }
            return entry;
        }

        private void move(Move m) {
            Kind source = sendingKind(m.source(), "MOVE");
            for (Identifier target : m.targets()) {
                movable(m.source(), source, elementary(target, "MOVE"), m);
            }
        }

        private Kind sendingKind(DisplayOperand source, String context) {
            return switch (source) {
                case Identifier id -> kindOf(elementary(id, context));
                case NumberLiteral n -> Kind.NUMERIC;
                case StringLiteral s -> Kind.ALPHANUMERIC;
                case FigurativeOperand f -> f.kind() == Figurative.ZERO ? Kind.ZERO : Kind.ALPHANUMERIC;
            };
        }

        /** The rules of MOVE for one receiving item, which INITIALIZE REPLACING follows too. */
        private void movable(DisplayOperand source, Kind kind, DataItem target, Statement s) {
            boolean targetNumeric = target.pic().get() instanceof NumericPic;
            if (targetNumeric && source instanceof FigurativeOperand f && f.kind() != Figurative.ZERO) {
                nonNumericConstant(f.kind(), f.pattern(), "MOVE to a numeric item", pos(f.line()), pos(f.column()));
                if (f.kind() == Figurative.ALL) {
                    return;
                }
            }
            if (targetNumeric && kind == Kind.ALPHANUMERIC) {
                throw new UnsupportedFeatureException("Alphanumeric to numeric MOVE",
                        "Alphanumeric-to-numeric MOVE into " + target.name()
                        + " is not supported (use ACCEPT to read numbers)", line(s), column(s));
            }
            if (!targetNumeric && kind == Kind.NUMERIC && !movableToAlphanumeric(source)) {
                throw new UnsupportedFeatureException("Numeric to alphanumeric MOVE",
                        "Numeric-to-alphanumeric MOVE into " + target.name()
                        + " is only supported from an unsigned integer item or literal", line(s), column(s));
            }
        }

        private boolean movableToAlphanumeric(DisplayOperand source) {
            return switch (source) {
                case Identifier id -> {
                    NumericPic pic = (NumericPic) symbols.dataItem(id.name()).orElseThrow().pic().orElseThrow();
                    yield !pic.signed() && pic.decDigits() == 0;
                }
                case NumberLiteral n -> n.value().signum() >= 0 && n.value().scale() <= 0
                        && !n.text().startsWith("+") && !n.text().startsWith("-");
                default -> true;
            };
        }

        private void perform(Perform p) {
            performTarget(p);
            performKind(p.kind());
            p.inlineBody().forEach(this::statement);
        }

        private void performTarget(Perform p) {
            p.paragraph().ifPresent(target -> {
                if (!symbols.isParagraph(target.name())) {
                    if (coverage != null && coverage.isUncertain(target.name(), false)) {
                        throw UncertainName.INSTANCE;
                    }
                    throw new ParseException("PERFORM names unknown paragraph " + target.name(),
                            pos(target.line()), pos(target.column()));
                }
            });
        }

        private void performKind(PerformKind kind) {
            switch (kind) {
                case PerformOnce k -> {
                }
                case PerformTimes k -> {
                    numericOperand(k.count());
                    integerCount(k.count());
                }
                case PerformUntil k -> condition(k.until());
                case PerformVarying k -> {
                    numericItem(k.control(), "PERFORM VARYING");
                    numericOperand(k.from());
                    numericOperand(k.by());
                    condition(k.until());
                }
            }
        }

        private void displayOperand(DisplayOperand o) {
            if (o instanceof Identifier id) {
                elementary(id, "DISPLAY");
            }
        }

        // ---------------------------------------------------------------- expressions and conditions

        /** An operand of arithmetic: must be numeric. */
        private void arithmetic(Expression e) {
            switch (e) {
                case NumberLiteral n -> {
                }
                case Identifier id -> numericItem(id, "arithmetic");
                case UnaryMinus u -> arithmetic(u.operand());
                case BinaryOp b -> {
                    both(() -> arithmetic(b.left()), () -> {
                        if (b.op() == BinOp.POW && !isNonNegativeIntegerLiteral(b.right())) {
                            Identifier at = leftmost(b.right());
                            throw new UnsupportedFeatureException("Variable exponent",
                                    "The exponent of ** must be a non-negative integer literal",
                                    pos(at.line()), pos(at.column()));
                        }
                        arithmetic(b.right());
                    });
                }
                case StringLiteral s -> throw new ParseException("Alphanumeric literal '" + s.value()
                        + "' cannot be used in arithmetic", pos(s.line()), pos(s.column()));
                case FigurativeOperand f -> {
                    if (f.kind() != Figurative.ZERO) {
                        throw new ParseException(f.kind().cobol() + " cannot be used in arithmetic", pos(f.line()), pos(f.column()));
                    }
                }
            }
        }

        private static boolean isNonNegativeIntegerLiteral(Expression e) {
            if (!(e instanceof NumberLiteral n)) {
                return false;
            }
            BigDecimal v = n.value();
            return v.signum() >= 0 && (v.signum() == 0 || v.stripTrailingZeros().scale() <= 0);
        }

        private void condition(Condition c) {
            switch (c) {
                case Relational r -> {
                    rejectDivision(r.left());
                    rejectDivision(r.right());
                    constantComparison(r.left(), r.right());
                    constantComparison(r.right(), r.left());
                    oversizedNegative(r.left(), r.op(), r.right(), 0, 0);
                    oversizedNegative(r.right(), r.op(), r.left(), 0, 0);
                    decimalConstants(r);
                    Kind[] kinds = new Kind[2];
                    both(() -> kinds[0] = comparand(r.left()), () -> kinds[1] = comparand(r.right()));
                    Kind left = kinds[0];
                    Kind right = kinds[1];
                    if (left == Kind.NUMERIC && right == Kind.ALPHANUMERIC
                            || left == Kind.ALPHANUMERIC && right == Kind.NUMERIC) {
                        Identifier at = leftmost(r.left());
                        throw new UnsupportedFeatureException("Mixed comparison",
                                "Comparing an alphanumeric operand with a numeric operand is not supported",
                                pos(at.line()), pos(at.column()));
                    }
                }
                case SignCondition s -> {
                    rejectDivision(s.operand());
                    if (comparand(s.operand()) == Kind.ALPHANUMERIC) {
                        Identifier at = leftmost(s.operand());
                        throw new UnsupportedFeatureException("Sign condition on text",
                                "A sign condition (" + s.sign() + ") on an alphanumeric operand is not supported",
                                pos(at.line()), pos(at.column()));
                    }
                }
                case ConditionNameTest t -> {
                    SymbolTable.ConditionEntry entry = conditionName(t.name());
                    oversizedNegative(entry.condition().test(entry.item()), t.name());
                }
                case Not n -> condition(n.inner());
                case And a -> both(() -> condition(a.left()), () -> condition(a.right()));
                case Or o -> both(() -> condition(o.left()), () -> condition(o.right()));
            }
        }

        /** The ranges of a level-88 name, reported where the name is used. */
        private void oversizedNegative(Condition test, Identifier at) {
            switch (test) {
                case Relational r -> oversizedNegative(r.left(), r.op(), r.right(), at.line(), at.column());
                case And a -> {
                    oversizedNegative(a.left(), at);
                    oversizedNegative(a.right(), at);
                }
                case Or o -> {
                    oversizedNegative(o.left(), at);
                    oversizedNegative(o.right(), at);
                }
                default -> {
                }
            }
        }

        /**
         * GnuCOBOL 3.2.0 compares two constants while compiling, and gets some wrong when one of them has decimals:
         * {@code 131.47 >= 99.199} is false and {@code 1.23 = 12.3} true (probe S22). A sum or product of literals is a
         * constant too.
         */
        private void decimalConstants(Relational r) {
            BigDecimal left = ConstantFolding.literal(r.left());
            BigDecimal right = ConstantFolding.literal(r.right());
            if (left != null && right != null && Math.max(left.scale(), right.scale()) > 0) {
                Identifier at = leftmost(r.left());
                throw new UnsupportedFeatureException("Comparison of constants with decimals",
                        "Comparing two constants, one of them with decimals, is not supported, because GnuCOBOL"
                        + " gets some of these comparisons wrong; put one of them into an item",
                        pos(at.line()), pos(at.column()));
            }
        }

        /**
         * GnuCOBOL 3.2.0 ignores the sign of a literal with more integer digits than the item: {@code X < -84} is
         * true for an {@code S9} item that holds 0 (probe S15). Only the order is wrong, not equality. A sum or product
         * of literals counts as the literal that GnuCOBOL makes of it (probe S15b).
         */
        private void oversizedNegative(Expression item, RelOp op, Expression literal, int line, int column) {
            BigDecimal value = ConstantFolding.literal(literal);
            if (op == RelOp.EQ || op == RelOp.NE || !(item instanceof Identifier id) || value == null
                    || value.signum() >= 0) {
                return;
            }
            boolean oversized = symbols.dataItem(id.name()).flatMap(DataItem::pic).orElse(null) instanceof NumericPic pic
                    && value.abs().compareTo(BigDecimal.TEN.pow(pic.intDigits())) >= 0;
            if (oversized) {
                Identifier at = leftmost(literal);
                throw new UnsupportedFeatureException("Negative literal longer than the item",
                        "Comparing " + (line == 0 ? id.name() : "an item") + " with " + value.toPlainString()
                        + " is not supported: the literal has more integer digits than the item, and GnuCOBOL then"
                        + " ignores its sign. Give the item more digits, or write the minus sign with a space"
                        + " after it.", pos(line == 0 ? at.line() : line), pos(line == 0 ? at.column() : column));
            }
        }

        /** GnuCOBOL compares such a constant with a literal in ways that no rule describes (probe S14). */
        private void constantComparison(Expression e, Expression other) {
            if (e instanceof FigurativeOperand f && f.kind() != Figurative.ZERO && f.kind() != Figurative.SPACE
                    && !(other instanceof Identifier)) {
                throw new UnsupportedFeatureException("Constant compared with a constant",
                        "Comparing " + f.kind().cobol() + " with anything but a data item is not supported",
                        pos(f.line()), pos(f.column()));
            }
        }

        /**
         * A division inside a condition is allowed only by a single non-zero numeric literal. GnuCOBOL gives no
         * consistent result for a zero divisor there (probes N20 to N20d), so anything else is rejected. The
         * check is purely syntactic: expressions are not folded, and the AST keeps no position for the "/"
         * itself, so the error points at the divisor.
         */
        private void rejectDivision(Expression e) {
            switch (e) {
                case BinaryOp b -> {
                    if (b.op() == BinOp.DIV && !(b.right() instanceof NumberLiteral n && n.value().signum() != 0)) {
                        Identifier at = leftmost(b.right());
                        boolean synthetic = at.line() == 0;
                        throw new UnsupportedFeatureException("Division in a condition", DIVISION_IN_CONDITION,
                                pos(synthetic ? line : at.line()), pos(synthetic ? column : at.column()));
                    }
                    rejectDivision(b.left());
                    rejectDivision(b.right());
                }
                case UnaryMinus u -> rejectDivision(u.operand());
                default -> {
                }
            }
        }

        /** The kind of one side of a comparison. Arithmetic sub-expressions are numeric and checked as such. */
        private Kind comparand(Expression e) {
            return switch (e) {
                case Identifier id -> kindOf(elementary(id, "a condition"));
                case NumberLiteral n -> Kind.NUMERIC;
                case StringLiteral s -> Kind.ALPHANUMERIC;
                case FigurativeOperand f -> f.kind() == Figurative.ZERO ? Kind.ZERO : Kind.ALPHANUMERIC;
                case UnaryMinus u -> {
                    arithmetic(u);
                    constantValue(u);
                    yield Kind.NUMERIC;
                }
                case BinaryOp b -> {
                    arithmetic(b);
                    constantValue(b);
                    yield Kind.NUMERIC;
                }
            };
        }

        private static final BigDecimal LONG_MAX = BigDecimal.valueOf(Long.MAX_VALUE);

        /**
         * The value of an expression of literals only, else null. GnuCOBOL computes sums and products of literals
         * while compiling, in signed 64-bit integers without the decimal point, and lets them wrap around (probe
         * S17). Such a result is rejected.
         */
        private static BigDecimal constantValue(Expression e) {
            return switch (e) {
                case NumberLiteral n -> n.value();
                case FigurativeOperand f -> f.kind() == Figurative.ZERO ? BigDecimal.ZERO : null;
                case Identifier id -> null;
                case StringLiteral s -> null;
                case UnaryMinus u -> {
                    BigDecimal v = constantValue(u.operand());
                    yield v == null ? null : v.negate();
                }
                case BinaryOp b -> {
                    BigDecimal l = constantValue(b.left());
                    BigDecimal r = constantValue(b.right());
                    foldedOverflow(b);
                    if (ConstantFolding.isTimesZero(b)) {
                        yield BigDecimal.ZERO;
                    }
                    if (l == null || r == null) {
                        yield null;
                    }
                    BigDecimal v = switch (b.op()) {
                        case ADD -> l.add(r);
                        case SUB -> l.subtract(r);
                        case MUL -> l.multiply(r);
                        case DIV -> ConstantFolding.literal(b);
                        // A power wraps too, and the emitter reproduces that (probe N18d).
                        case POW -> l.scale() > 0 ? null : l.abs().compareTo(BigDecimal.ONE) <= 0 ? l
                                : r.compareTo(BigDecimal.valueOf(63)) > 0 ? LONG_MAX
                                : l.pow(r.intValue()).min(LONG_MAX).max(LONG_MAX.negate());
                    };
                    checkedConstant(b, v);
                    yield v;
                }
            };
        }

        /** The same check for what GnuCOBOL folds, where a power may have wrapped around before (probe S19). */
        private static void foldedOverflow(BinaryOp b) {
            BigDecimal l = ConstantFolding.literal(b.left());
            BigDecimal r = ConstantFolding.literal(b.right());
            if (l != null && r != null) {
                checkedConstant(b, switch (b.op()) {
                    case ADD -> l.add(r);
                    case SUB -> l.subtract(r);
                    case MUL -> l.multiply(r);
                    case DIV, POW -> null;
                });
            }
        }

        private static void checkedConstant(BinaryOp b, BigDecimal value) {
            if (value != null && new BigDecimal(value.unscaledValue()).abs().compareTo(LONG_MAX) > 0) {
                Identifier at = leftmost(b);
                throw new UnsupportedFeatureException("Constant expression over 64 bits",
                        "A sum or product of literals with more than 18 digits is not supported, because GnuCOBOL"
                        + " computes it in 64 bits and gets a wrong result; compute it in steps, in items",
                        pos(at.line()), pos(at.column()));
            }
        }

        /** Leftmost leaf of an expression, as a positioned identifier, for error locations. */
        private static Identifier leftmost(Expression e) {
            return switch (e) {
                case Identifier id -> id;
                case NumberLiteral n -> new Identifier(n.value().toPlainString(), n.line(), n.column());
                case StringLiteral s -> new Identifier(s.value(), s.line(), s.column());
                case FigurativeOperand f -> new Identifier(f.kind().name(), f.line(), f.column());
                case UnaryMinus u -> leftmost(u.operand());
                case BinaryOp b -> leftmost(b.left());
            };
        }

        // ---------------------------------------------------------------- references

        /** GnuCOBOL rejects a PERFORM TIMES count that is not an integer (probes N12b, N12c). */
        private void integerCount(Operand count) {
            boolean integer = switch (count) {
                case Identifier id -> symbols.dataItem(id.name()).orElseThrow().pic().orElseThrow()
                        instanceof NumericPic pic && pic.decDigits() == 0;
                case NumberLiteral n -> n.value().scale() <= 0;
            };
            if (!integer) {
                int at = count instanceof Identifier id ? id.line() : ((NumberLiteral) count).line();
                int col = count instanceof Identifier id ? id.column() : ((NumberLiteral) count).column();
                String shown = count instanceof Identifier id ? id.name() : ((NumberLiteral) count).text();
                throw new ParseException("PERFORM ... TIMES needs an integer count, but " + shown
                        + " has decimal digits", pos(at), pos(col));
            }
        }

        private void numericOperand(Operand o) {
            if (o instanceof Identifier id) {
                numericItem(id, "arithmetic");
            }
        }

        private void numericTarget(RoundTarget t) {
            numericItem(new Identifier(t.name(), t.line(), t.column()), "arithmetic");
        }

        private DataItem numericItem(Identifier id, String context) {
            DataItem item = elementary(id, context);
            if (!(item.pic().get() instanceof NumericPic)) {
                throw new ParseException("Alphanumeric item " + id.name() + " cannot be used in " + context
                        + " (a numeric item is required)", pos(id.line()), pos(id.column()));
            }
            return item;
        }

        /** Resolves a data reference that must be an elementary item. */
        private DataItem elementary(Identifier id, String context) {
            // For GnuCOBOL an item with the name of a register is ambiguous or not allowed (probe S23).
            if (REGISTERS.contains(id.name())
                    || SOFT_REGISTERS.contains(id.name()) && symbols.dataItem(id.name()).isEmpty()) {
                throw new UnsupportedFeatureException(id.name(), "The special register " + id.name()
                        + " is not supported", pos(id.line()), pos(id.column()));
            }
            if (coverage != null && coverage.isUncertain(id.name(), symbols.dataItem(id.name()).isPresent())) {
                throw UncertainName.INSTANCE;
            }
            if (symbols.condition(id.name()).isPresent()) {
                throw new ParseException("Condition name " + id.name() + " cannot be used in " + context
                        + "; use the item it belongs to", pos(id.line()), pos(id.column()));
            }
            DataItem item = symbols.dataItem(id.name()).orElseThrow(() -> new ParseException(
                    "Unknown identifier " + id.name() + " (not declared in WORKING-STORAGE)",
                    pos(id.line()), pos(id.column())));
            if (item.isGroup()) {
                throw new UnsupportedFeatureException("Group item as an operand", "Group item " + id.name() + " cannot be used in " + context
                        + "; only elementary items are supported", pos(id.line()), pos(id.column()));
            }
            return item;
        }

        private static Kind kindOf(DataItem item) {
            return item.pic().get() instanceof AlphanumericPic ? Kind.ALPHANUMERIC : Kind.NUMERIC;
        }

        // ---------------------------------------------------------------- PERFORM cycles

        private record Edge(String target, Perform perform) {
        }

        private void checkPerformCycles(Program program) {
            Map<String, List<Edge>> graph = new LinkedHashMap<>();
            for (Paragraph p : program.paragraphs()) {
                List<Edge> edges = new ArrayList<>();
                collectPerforms(p.statements(), edges);
                graph.put(p.name(), edges);
            }
            Set<String> done = new HashSet<>();
            for (String start : graph.keySet()) {
                if (!done.contains(start)) {
                    dfs(start, graph, done);
                }
            }
        }

        /** Iterative depth-first search; a back edge to a paragraph on the current path closes a cycle. */
        private void dfs(String start, Map<String, List<Edge>> graph, Set<String> done) {
            Deque<String> path = new ArrayDeque<>();
            Deque<Integer> nextEdge = new ArrayDeque<>();
            Map<String, Boolean> onPath = new HashMap<>();
            path.push(start);
            nextEdge.push(0);
            onPath.put(start, true);
            while (!path.isEmpty()) {
                String node = path.peek();
                int i = nextEdge.pop();
                List<Edge> edges = graph.getOrDefault(node, List.of());
                if (i >= edges.size()) {
                    path.pop();
                    onPath.remove(node);
                    done.add(node);
                    continue;
                }
                nextEdge.push(i + 1);
                Edge e = edges.get(i);
                if (onPath.containsKey(e.target())) {
                    List<String> cycle = new ArrayList<>();
                    List<String> ordered = new ArrayList<>(path);
                    java.util.Collections.reverse(ordered);
                    cycle.addAll(ordered.subList(ordered.indexOf(e.target()), ordered.size()));
                    cycle.add(e.target());
                    throw new UnsupportedFeatureException("Recursive PERFORM",
                            "Recursive PERFORM is not supported: "
                            + String.join(" -> ", cycle), pos(e.perform().line()), pos(e.perform().column()));
                }
                if (!done.contains(e.target())) {
                    path.push(e.target());
                    nextEdge.push(0);
                    onPath.put(e.target(), true);
                }
            }
        }

        private static void collectPerforms(List<Statement> statements, List<Edge> out) {
            for (Statement s : statements) {
                if (s instanceof Perform p) {
                    p.paragraph().ifPresent(target -> out.add(new Edge(target.name(), p)));
                }
                s.blocks().forEach(b -> collectPerforms(b, out));
            }
        }

        private static int line(Statement s) {
            return pos(s.line());
        }

        private static int column(Statement s) {
            return pos(s.column());
        }

        private static int pos(int value) {
            return Math.max(1, value);
        }
    }
}
