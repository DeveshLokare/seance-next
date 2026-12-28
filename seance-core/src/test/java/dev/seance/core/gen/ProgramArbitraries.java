package dev.seance.core.gen;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;

import dev.seance.core.ast.Accept;
import dev.seance.core.ast.AddGiving;
import dev.seance.core.ast.AddTo;
import dev.seance.core.ast.AlphanumericPic;
import dev.seance.core.ast.And;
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
import dev.seance.core.ast.Sign;
import dev.seance.core.ast.SignCondition;
import dev.seance.core.ast.SizeErrorPhrase;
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
import dev.seance.core.ast.WhenObject;
import dev.seance.core.ast.WhenPhrase;
import dev.seance.core.semantic.ConstantFolding;

/**
 * Generates Programs that the Validator accepts and that cover every supported statement, expression,
 * condition, data item and VALUE form. Identifiers come from the declared items and are used
 * type-correctly; the PERFORM graph is acyclic (paragraph i only PERFORMs paragraphs after it);
 * nesting is bounded and literals are short enough to fit on one printed line.
 */
public final class ProgramArbitraries {

    private ProgramArbitraries() {
    }

    public static Arbitrary<Program> arbitraryProgram() {
        return Arbitraries.randomValue(random -> new Builder(random).program());
    }

    /** Deterministic generation from a seed (used by the performance test and regression examples). */
    public static Program program(long seed) {
        return new Builder(new Random(seed)).program();
    }

    /** One leaf data item with its type, as the generator tracks it. */
    private record Item(String name, NumericPic numeric, AlphanumericPic alnum) {
        boolean isNumeric() {
            return numeric != null;
        }

        boolean fractionOnly() {
            return numeric != null && numeric.intDigits() == 0;
        }

        boolean unsignedInteger() {
            return numeric != null && !numeric.signed() && numeric.decDigits() == 0;
        }
    }

    static final class Builder {
        private static final int FRACTION_ONLY_ACCEPT_ODDS = 400;
        private static final int MAX_STATEMENT_DEPTH = 2;
        private static final int MAX_EXPR_DEPTH = 3;
        private static final int MAX_COND_DEPTH = 2;

        private final Random r;
        private final List<Item> numeric = new ArrayList<>();
        private final List<Item> alnum = new ArrayList<>();
        private final List<String> conditionNames = new ArrayList<>();
        private final List<String> groups = new ArrayList<>();
        private final List<String> paragraphNames = new ArrayList<>();
        private int nameCounter;

        private boolean inCondition;
        /** In a statement with a size-error phrase, where the Validator rejects {@code ** 0} (probe S1i). */
        private boolean withoutZeroPower;
        /** Whether the statements being generated belong to a {@link Sentence}. */
        private boolean inSentence;

        Builder(Random random) {
            this.r = random;
        }

        Program program() {
            List<DataItem> ws = dataDivision();
            int paragraphCount = r.nextInt(5);
            for (int i = 1; i <= paragraphCount; i++) {
                paragraphNames.add("PARA-" + i);
            }
            List<Statement> leading = new ArrayList<>(sentences(0));
            // Most programs read the items that their conditions test, or few branches would ever run.
            for (int n = r.nextInt(4); n > 0; n--) {
                leading.add(0, new Accept(new Identifier(acceptTarget().name()), 0, 0, ""));
            }
            List<Paragraph> paragraphs = new ArrayList<>();
            for (int i = 0; i < paragraphCount; i++) {
                paragraphs.add(new Paragraph(paragraphNames.get(i),
                        r.nextInt(8) == 0 ? List.of(new Exit(0, 0, "")) : sentences(i + 1)));
            }
            if (r.nextBoolean()) {
                // What the items hold in the end shows whether the statements before did the same on both sides.
                int last = paragraphs.size() - 1;
                List<Statement> statements = new ArrayList<>(last < 0 ? leading : paragraphs.get(last).statements());
                for (List<Item> items : List.of(numeric, alnum)) {
                    List<DisplayOperand> operands = new ArrayList<>();
                    items.forEach(i -> operands.addAll(List.of(new Identifier(i.name()), new StringLiteral("|"))));
                    statements.add(new Display(operands, false, 0, 0, ""));
                }
                if (last < 0) {
                    leading = statements;
                } else {
                    paragraphs.set(last, new Paragraph(paragraphNames.get(last), statements));
                }
            }
            return new Program("PROG-" + r.nextInt(1000), ws, leading, paragraphs, 0);
        }

        // ------------------------------------------------------------ data

        private String name(String prefix) {
            return prefix + (++nameCounter);
        }

        private List<DataItem> dataDivision() {
            List<DataItem> top = new ArrayList<>();
            // Guaranteed items so every statement form can be generated.
            top.add(leaf(77, "N", new NumericPic(1 + r.nextInt(5), 0, false)));
            top.add(leaf(77, "N", new NumericPic(1 + r.nextInt(5), 0, false)));
            top.add(leaf(77, "S", new NumericPic(1 + r.nextInt(5), 1 + r.nextInt(3), true)));
            top.add(leaf(77, "X", new AlphanumericPic(1 + r.nextInt(20))));
            top.add(leaf(77, "X", new AlphanumericPic(1 + r.nextInt(20))));
            int groups = r.nextInt(3);
            for (int g = 0; g < groups; g++) {
                top.add(group(1, 0));
            }
            int extra = r.nextInt(3);
            for (int i = 0; i < extra; i++) {
                top.add(leaf(r.nextBoolean() ? 1 : 77, r.nextBoolean() ? "N" : "X", null));
            }
            java.util.Collections.shuffle(top, r);
            // The parser numbers FILLER entries in source order.
            int[] fillers = {0};
            return top.stream().map(item -> numberFillers(item, fillers)).toList();
        }

        private static DataItem numberFillers(DataItem item, int[] fillers) {
            String name = item.isFiller() ? DataItem.fillerName(++fillers[0]) : item.name();
            List<DataItem> children = item.children().stream().map(c -> numberFillers(c, fillers)).toList();
            return new DataItem(item.level(), name, item.pic(), item.value(), children, item.conditionNames(),
                    0, 0, 0, 0);
        }

        /** An item that only its condition names, if any, can refer to. */
        private DataItem filler(int level) {
            boolean text = r.nextBoolean();
            AlphanumericPic a = new AlphanumericPic(1 + r.nextInt(5));
            NumericPic n = randomNumericPic();
            return new DataItem(level, DataItem.fillerName(0), Optional.of(text ? a : n),
                    text ? alnumValue(a) : numericValue(n), List.of(), conditionNames(text ? null : n), 0, 0, 0, 0);
        }

        /** @param pic the PIC of a numeric item, or null for a text item */
        private List<ConditionName> conditionNames(NumericPic pic) {
            boolean text = pic == null;
            List<ConditionName> out = new ArrayList<>();
            while (r.nextInt(3) == 0) {
                String name = name("C");
                conditionNames.add(name);
                List<ValueRange> values = new ArrayList<>();
                do {
                    Value low = conditionValue(pic);
                    Value high = conditionValue(pic);
                    boolean range = r.nextInt(3) == 0 && !oversizedNegative(pic, low) && !oversizedNegative(pic, high);
                    values.add(new ValueRange(low, range ? Optional.of(high) : Optional.empty()));
                } while (r.nextInt(3) == 0);
                out.add(new ConditionName(name, values, 0, 0));
            }
            return out;
        }

        private static boolean oversizedNegative(NumericPic pic, Value v) {
            return v instanceof NumericValue n && oversizedNegative(pic, n.value());
        }

        private Value conditionValue(NumericPic pic) {
            if (pic == null) {
                return switch (r.nextInt(5)) {
                    case 0 -> constantValue();
                    case 1 -> new FigurativeValue(r.nextBoolean() ? Figurative.ZERO : Figurative.SPACE);
                    case 2 -> new StringValue(String.valueOf(r.nextInt(1000)));
                    default -> new StringValue(text(8));
                };
            }
            return r.nextInt(5) == 0 ? new FigurativeValue(Figurative.ZERO)
                    : new NumericValue(r.nextBoolean() ? fitting(pic)
                            : BigDecimal.valueOf(r.nextInt(2000) - 1000, r.nextInt(3)));
        }

        private Figurative constantKind() {
            return List.of(Figurative.HIGH_VALUE, Figurative.LOW_VALUE, Figurative.QUOTE, Figurative.ALL)
                    .get(r.nextInt(4));
        }

        private FigurativeValue constantValue() {
            Figurative kind = constantKind();
            return new FigurativeValue(kind, kind == Figurative.ALL ? "a" + text(4) : "");
        }

        private FigurativeOperand constantOperand() {
            Figurative kind = constantKind();
            return new FigurativeOperand(kind, kind == Figurative.ALL ? "a" + text(4) : "", 0, 0);
        }

        private DataItem group(int level, int depth) {
            String name = name("G");
            int childLevel = level + 1 + r.nextInt(5);
            int children = 1 + r.nextInt(3);
            List<DataItem> kids = new ArrayList<>();
            for (int i = 0; i < children; i++) {
                if (depth < 2 && r.nextInt(4) == 0) {
                    kids.add(group(childLevel, depth + 1));
                } else if (r.nextInt(5) == 0) {
                    kids.add(filler(childLevel));
                } else {
                    kids.add(leaf(childLevel, r.nextBoolean() ? "N" : "X", null));
                }
            }
            if (r.nextInt(6) == 0) {
                return new DataItem(level, DataItem.fillerName(0), Optional.empty(), Optional.empty(), kids);
            }
            groups.add(name);
            return new DataItem(level, name, Optional.empty(), Optional.empty(), kids);
        }

        /** @param pic null for a random PIC of the prefix's kind */
        private DataItem leaf(int level, String prefix, Object pic) {
            String name = name(prefix);
            if (prefix.equals("X")) {
                AlphanumericPic a = pic != null ? (AlphanumericPic) pic : new AlphanumericPic(1 + r.nextInt(20));
                alnum.add(new Item(name, null, a));
                return new DataItem(level, name, Optional.of(a), alnumValue(a), List.of(), conditionNames(null), 0, 0, 0, 0);
            }
            NumericPic n = pic != null ? (NumericPic) pic : randomNumericPic();
            numeric.add(new Item(name, n, null));
            return new DataItem(level, name, Optional.of(n), numericValue(n), List.of(), conditionNames(n), 0, 0, 0, 0);
        }

        private NumericPic randomNumericPic() {
            int i = r.nextInt(10);
            int d = r.nextInt(5);
            if (i + d == 0) {
                i = 1;
            }
            return new NumericPic(i, d, r.nextBoolean());
        }

        private Optional<Value> numericValue(NumericPic pic) {
            return switch (r.nextInt(3)) {
                case 0 -> Optional.empty();
                case 1 -> Optional.of(new FigurativeValue(Figurative.ZERO));
                default -> Optional.of(new NumericValue(fitting(pic)));
            };
        }

        /** A value that fits the PIC: at most intDigits integer digits, decDigits decimals, sign if signed. */
        private BigDecimal fitting(NumericPic pic) {
            int digits = pic.intDigits() + pic.decDigits();
            BigInteger unscaled = new BigInteger(digits * 3, r).mod(BigInteger.TEN.pow(digits));
            if (pic.signed() && r.nextBoolean()) {
                unscaled = unscaled.negate();
            }
            return new BigDecimal(unscaled, pic.decDigits());
        }

        private Optional<Value> alnumValue(AlphanumericPic pic) {
            return switch (r.nextInt(6)) {
                case 5 -> Optional.of(constantValue());
                case 0 -> Optional.empty();
                case 1 -> Optional.of(new FigurativeValue(Figurative.SPACE));
                case 2 -> Optional.of(new FigurativeValue(Figurative.ZERO));
                default -> Optional.of(new StringValue(text(Math.min(pic.length(), 12))));
            };
        }

        // ------------------------------------------------------------ statements

        /**
         * @param firstTarget paragraphs with index >= firstTarget may be PERFORMed (keeps the graph acyclic)
         */
        private List<Statement> statements(int depth, int firstTarget, int max) {
            int n = r.nextInt(max + 1);
            List<Statement> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                Statement s = statement(depth, firstTarget);
                if (s instanceof Perform && !out.isEmpty() && out.get(out.size() - 1) instanceof Exit) {
                    out.add(new Continue(0, 0, "")); // not EXIT PERFORM
                }
                out.add(s);
            }
            return out;
        }

        /** An IF that GnuCOBOL accepts: an empty THEN needs a non-empty ELSE, and an empty ELSE is not allowed. */
        private Statement ifStatement(int depth, int firstTarget) {
            Condition condition = condition(0);
            List<Statement> thenBranch = statements(depth + 1, firstTarget, 3);
            List<Statement> elseBranch = r.nextBoolean() ? List.of() : statements(depth + 1, firstTarget, 2);
            if (thenBranch.isEmpty() && elseBranch.isEmpty()) {
                thenBranch = List.of(new Continue(0, 0, ""));
            }
            return new If(condition, thenBranch, elseBranch, 0, 0, "");
        }

        /** The statements of a paragraph; some form a sentence with a NEXT SENTENCE in it. */
        private List<Statement> sentences(int firstTarget) {
            List<Statement> out = new ArrayList<>(statements(0, firstTarget, 4));
            if (r.nextInt(5) == 0) {
                inSentence = true;
                List<Statement> own = new ArrayList<>(statements(0, firstTarget, 3));
                Statement jump = new NextSentence(0, 0, "");
                if (r.nextInt(6) > 0) {
                    jump = new If(condition(0), List.of(jump), List.of(), 0, 0, "");
                }
                own.add(r.nextInt(own.size() + 1), jump);
                inSentence = false;
                out.add(r.nextInt(out.size() + 1), new Sentence(own, 0, 0));
            }
            return out;
        }

        // ------------------------------------------------------------ EVALUATE

        private Statement evaluate(int depth, int firstTarget) {
            List<EvaluateSubject> subjects = new ArrayList<>();
            do {
                subjects.add(subject());
            } while (r.nextInt(3) == 0);
            int count = 1 + r.nextInt(4);
            boolean other = r.nextBoolean();
            List<WhenBranch> branches = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                List<WhenPhrase> phrases = new ArrayList<>();
                do {
                    phrases.add(new WhenPhrase(subjects.stream().map(this::whenObject).toList(), 0, 0, ""));
                } while (r.nextInt(4) == 0);
                List<Statement> statements = statements(depth + 1, firstTarget, 2);
                if (statements.isEmpty() && (other || i < count - 1)) {
                    statements = List.of(display()); // only the last WHEN may be empty
                }
                branches.add(new WhenBranch(phrases, behindEmptyWhen(statements), 0, 0));
            }
            if (other) {
                branches.add(new WhenBranch(List.of(), behindEmptyWhen(statements(depth + 1, firstTarget, 2)), 0, 0));
            }
            return new Evaluate(subjects, branches, 0, 0, "");
        }

        /** An EVALUATE that ends with an empty WHEN, or an EXIT, may not stand last in a WHEN (probes S5m, S5p, S11i). */
        private static List<Statement> behindEmptyWhen(List<Statement> statements) {
            if (!statements.isEmpty() && statements.get(statements.size() - 1) instanceof Exit
                    || !statements.isEmpty() && statements.get(statements.size() - 1) instanceof Evaluate e
                    && e.branches().get(e.branches().size() - 1).statements().isEmpty()) {
                List<Statement> out = new ArrayList<>(statements);
                out.add(new Continue(0, 0, ""));
                return out;
            }
            return statements;
        }

        private EvaluateSubject subject() {
            return switch (r.nextInt(8)) {
                case 0, 1 -> new EvaluateSubject.Of(numericRef());
                case 2 -> new EvaluateSubject.Of(conditionExpression(1));
                case 3 -> new EvaluateSubject.Of(new Identifier(pick(alnum).name()));
                case 4 -> new EvaluateSubject.Of(alnumComparand());
                case 5 -> new EvaluateSubject.Test(condition(1));
                default -> new EvaluateSubject.Truth(r.nextInt(4) > 0);
            };
        }

        private WhenObject whenObject(EvaluateSubject subject) {
            if (r.nextInt(7) == 0) {
                return new WhenObject.Any();
            }
            return switch (subject) {
                case EvaluateSubject.Test t -> new WhenObject.Truth(r.nextBoolean());
                case EvaluateSubject.Truth t -> r.nextInt(8) == 0 ? new WhenObject.Truth(r.nextBoolean())
                        : new WhenObject.Test(condition(1));
                case EvaluateSubject.Of s -> r.nextInt(4) == 0 ? new WhenObject.Partial(partial(s.value()))
                        : range(s.value());
            };
        }

        private WhenObject range(Expression subject) {
            Expression low = whenValue(subject);
            Expression high = whenValue(subject);
            boolean range = r.nextInt(3) == 0
                    && comparison(subject, RelOp.LE, high).op() == RelOp.LE
                    && comparison(subject, RelOp.GE, low).op() == RelOp.GE;
            return new WhenObject.Range(r.nextInt(3) == 0, low, range ? Optional.of(high) : Optional.empty());
        }

        private Expression whenValue(Expression subject) {
            if (!isText(subject)) {
                return notConstant(subject, r.nextInt(3) == 0 ? conditionExpression(2) : valueFor(subject));
            }
            return subject instanceof Identifier && r.nextInt(4) == 0 ? constantOperand() : alnumComparand();
        }

        /** A literal; for an item, one that it can hold more often than not. */
        private NumberLiteral valueFor(Expression subject) {
            Optional<NumericPic> pic = numeric.stream().filter(i -> subject instanceof Identifier id
                    && id.name().equals(i.name())).map(Item::numeric).findFirst();
            if (pic.isEmpty() || r.nextInt(3) == 0) {
                return numberLiteral();
            }
            return new NumberLiteral(fitting(pic.get()));
        }

        private boolean isText(Expression e) {
            return e instanceof StringLiteral || e instanceof FigurativeOperand f && f.kind() != Figurative.ZERO
                    || e instanceof Identifier id && alnum.stream().anyMatch(i -> i.name().equals(id.name()));
        }

        /** Starts with a comparison of {@code subject}; an OR never stands left of an AND, which needs parentheses. */
        private Condition partial(Expression subject) {
            Condition out = !isText(subject) && r.nextInt(3) == 0
                    ? new SignCondition(subject, Sign.values()[r.nextInt(3)], r.nextBoolean())
                    : comparison(subject, RelOp.values()[r.nextInt(RelOp.values().length)], whenValue(subject));
            if (out instanceof SignCondition s && s.sign() == Sign.ZERO) {
                return out; // GnuCOBOL accepts nothing behind it (probe S5o)
            }
            if (r.nextInt(3) == 0) {
                out = new And(out, condition(1));
            }
            return r.nextInt(3) == 0 ? new Or(out, condition(1)) : out;
        }

        private Expression conditionExpression(int depth) {
            inCondition = true;
            try {
                return expression(depth);
            } finally {
                inCondition = false;
            }
        }

        private static final int STATEMENT_KINDS = 26;

        private Statement statement(int depth, int firstTarget) {
            int kind = r.nextInt(STATEMENT_KINDS);
            if (depth >= MAX_STATEMENT_DEPTH && (kind == 11 || kind == 13 || kind >= 24)) {
                kind = 0;
            }
            boolean canPerform = firstTarget < paragraphNames.size();
            return switch (kind) {
                case 0 -> move();
                case 1 -> new AddTo(numericOperands(), roundTargets(), sizeError(depth, firstTarget),
                        0, 0, "");
                case 2 -> new AddGiving(numericOperands(), roundTarget(), sizeError(depth, firstTarget),
                        0, 0, "");
                case 3 -> new SubtractFrom(numericOperands(), roundTarget(), sizeError(depth, firstTarget),
                        0, 0, "");
                case 4 -> new SubtractGiving(numericOperands(), numericOperand(), roundTarget(), sizeError(depth, firstTarget),
                        0, 0, "");
                case 5 -> new MultiplyBy(numericOperand(), roundTarget(), sizeError(depth, firstTarget),
                        0, 0, "");
                case 6 -> new MultiplyGiving(numericOperand(), numericOperand(), roundTarget(), sizeError(depth, firstTarget),
                        0, 0, "");
                case 7 -> new DivideInto(numericOperand(), roundTarget(), sizeError(depth, firstTarget),
                        0, 0, "");
                case 8 -> new DivideIntoGiving(numericOperand(), numericOperand(), roundTarget(), remainder(),
                        sizeError(depth, firstTarget), 0, 0, "");
                case 9 -> new DivideByGiving(numericOperand(), numericOperand(), roundTarget(), remainder(),
                        sizeError(depth, firstTarget), 0, 0, "");
                case 10 -> compute(r.nextBoolean(), 0, sizeError(depth, firstTarget));
                case 11 -> ifStatement(depth, firstTarget);
                case 12 -> canPerform
                        ? new Perform(Optional.of(new Identifier(paragraphNames.get(
                                firstTarget + r.nextInt(paragraphNames.size() - firstTarget)))), performKind(true),
                                List.of(), 0, 0, "")
                        : new Continue(0, 0, "");
                case 13 -> new Perform(Optional.empty(), performKind(false), statements(depth + 1, firstTarget, 3),
                        0, 0, "");
                case 14, 15 -> display();
                case 16 -> new Accept(new Identifier(acceptTarget().name()), 0, 0, "");
                case 17, 18 -> r.nextInt(3) > 0 ? display() // most programs should get past their first statements
                        : kind == 17 ? new StopRun(0, 0, "") : new Goback(0, 0, "");
                case 19 -> r.nextBoolean() ? new Exit(0, 0, "") : new Continue(0, 0, "");
                case 21 -> conditionNames.isEmpty() ? move() : setTrue();
                case 23 -> inSentence ? new NextSentence(0, 0, "") : display();
                case 24, 25 -> evaluate(depth, firstTarget);
                case 22 -> initialize();
                case 20 -> compute(false, MAX_EXPR_DEPTH - 1, sizeError(depth, firstTarget));
                default -> move();
            };
        }

        private Statement compute(boolean rounded, int depth, Optional<SizeErrorPhrase> phrase) {
            withoutZeroPower = phrase.isPresent();
            try {
                return new Compute(numericRef(), rounded, expression(depth), phrase, 0, 0, "");
            } finally {
                withoutZeroPower = false;
            }
        }

        private Optional<Identifier> remainder() {
            return r.nextInt(3) == 0 ? Optional.of(numericRef()) : Optional.empty();
        }

        /** One or both phrases of a third of the arithmetic statements; no phrase is without a statement. */
        private Optional<SizeErrorPhrase> sizeError(int depth, int firstTarget) {
            if (depth >= MAX_STATEMENT_DEPTH || r.nextInt(3) > 0) {
                return Optional.empty();
            }
            int kind = r.nextInt(4);
            return Optional.of(new SizeErrorPhrase(
                    kind == 0 ? List.of() : sizeErrorBranch(depth, firstTarget),
                    kind == 1 ? List.of() : sizeErrorBranch(depth, firstTarget)));
        }

        private List<Statement> sizeErrorBranch(int depth, int firstTarget) {
            List<Statement> statements = statements(depth + 1, firstTarget, 2);
            return statements.isEmpty() ? List.of(display()) : statements;
        }

        private Statement setTrue() {
            List<Identifier> names = new ArrayList<>();
            do {
                names.add(new Identifier(pick(conditionNames)));
            } while (r.nextInt(3) == 0);
            return new SetTrue(names, 0, 0, "");
        }

        private Statement move() {
            return r.nextBoolean() ? new Move(numericSource(), targets(numeric), 0, 0, "")
                    : new Move(alnumSource(), targets(alnum), 0, 0, "");
        }

        /** Items and groups, some of them named twice; the values follow the rules of MOVE. */
        private Statement initialize() {
            List<Identifier> targets = new ArrayList<>();
            do {
                targets.add(new Identifier(!groups.isEmpty() && r.nextInt(3) > 0 ? pick(groups) : anyItem().name()));
            } while (r.nextInt(3) == 0);
            List<Initialize.Replacement> replacing = new ArrayList<>();
            if (r.nextBoolean()) {
                replacing.add(new Initialize.Replacement(Initialize.Category.NUMERIC, numericSource()));
            }
            if (r.nextBoolean()) {
                replacing.add(r.nextInt(replacing.size() + 1),
                        new Initialize.Replacement(Initialize.Category.ALPHANUMERIC, alnumSource()));
            }
            return new Initialize(targets, replacing, 0, 0, "");
        }

        private DisplayOperand numericSource() {
            return switch (r.nextInt(4)) {
                case 3 -> new FigurativeOperand(Figurative.ALL, String.valueOf(1 + r.nextInt(9999)), 0, 0);
                case 0 -> numericRef();
                case 1 -> numberLiteral();
                default -> new FigurativeOperand(Figurative.ZERO);
            };
        }

        private DisplayOperand alnumSource() {
            List<Item> unsignedInts = numeric.stream().filter(Item::unsignedInteger).toList();
            return switch (r.nextInt(7)) {
                case 6 -> constantOperand();
                case 0 -> new Identifier(pick(alnum).name());
                case 1 -> new StringLiteral(text(10));
                case 2 -> new FigurativeOperand(Figurative.SPACE);
                case 3 -> new FigurativeOperand(Figurative.ZERO);
                case 4 -> new Identifier(pick(unsignedInts).name());
                default -> new NumberLiteral(BigDecimal.valueOf(r.nextInt(100000)));
            };
        }

        private List<Identifier> targets(List<Item> pool) {
            int n = 1 + r.nextInt(3);
            List<Identifier> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                out.add(new Identifier(pick(pool).name()));
            }
            return out;
        }

        private Statement display() {
            int n = 1 + r.nextInt(3);
            List<DisplayOperand> ops = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                ops.add(switch (r.nextInt(6)) {
                    case 5 -> constantOperand();
                    case 0 -> new Identifier(anyItem().name());
                    case 1 -> numberLiteral();
                    case 2 -> new StringLiteral(text(15));
                    case 3 -> new FigurativeOperand(r.nextBoolean() ? Figurative.ZERO : Figurative.SPACE);
                    default -> new Identifier(anyItem().name());
                });
            }
            return new Display(ops, r.nextBoolean(), 0, 0, "");
        }

        private PerformKind performKind(boolean outOfLine) {
            int k = r.nextInt(outOfLine ? 4 : 3);
            return switch (k) {
                case 0 -> new PerformTimes(integerCount());
                case 1 -> new PerformUntil(condition(0));
                case 2 -> new PerformVarying(numericRef(), numericOperand(), numericOperand(), condition(0));
                default -> new PerformOnce();
            };
        }

        private List<Operand> numericOperands() {
            int n = 1 + r.nextInt(3);
            List<Operand> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                out.add(numericOperand());
            }
            return out;
        }

        private Operand numericOperand() {
            return r.nextBoolean() ? numericRef() : numberLiteral();
        }

        private List<RoundTarget> roundTargets() {
            int n = 1 + r.nextInt(2);
            List<RoundTarget> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                out.add(roundTarget());
            }
            return out;
        }

        private RoundTarget roundTarget() {
            return new RoundTarget(pick(numeric).name(), r.nextBoolean());
        }

        /** A PERFORM TIMES count: an integer item (no decimal digits) or an integer literal. */
        private Operand integerCount() {
            List<Item> integers = numeric.stream().filter(i -> i.numeric().decDigits() == 0).toList();
            if (integers.isEmpty() || r.nextBoolean()) {
                return new NumberLiteral(BigDecimal.valueOf(r.nextInt(6)));
            }
            return new Identifier(pick(integers).name());
        }

        private Identifier numericRef() {
            return new Identifier(pick(numeric).name());
        }

        /**
         * An ACCEPT target. A numeric target is fraction-only (no integer digit) only 1 in
         * {@link #FRACTION_ONLY_ACCEPT_ODDS} times: no non-empty line fits such a target, so it always gets the
         * empty line and tests little. Data items and other statements keep the old PIC rates.
         */
        private Item acceptTarget() {
            if (r.nextBoolean()) {
                return pick(alnum);
            }
            List<Item> fractionOnly = numeric.stream().filter(Item::fractionOnly).toList();
            if (r.nextInt(FRACTION_ONLY_ACCEPT_ODDS) == 0 && !fractionOnly.isEmpty()) {
                return pick(fractionOnly);
            }
            return pick(numeric.stream().filter(i -> !i.fractionOnly()).toList());
        }

        private Item anyItem() {
            return r.nextBoolean() ? pick(numeric) : pick(alnum);
        }

        private NumberLiteral numberLiteral() {
            int scale = r.nextInt(4);
            long unscaled = r.nextInt(r.nextInt(4) == 0 ? 1_000 : 1_000_000);
            if (r.nextInt(3) == 0) {
                unscaled = -unscaled;
            }
            BigDecimal value = BigDecimal.valueOf(unscaled, scale);
            String text = value.toPlainString();
            // A fraction may be written without its zero: .5
            return new NumberLiteral(value, 0, 0, scale > 0 && r.nextBoolean() ? text.replaceFirst("^(-?)0\\.", "$1.") : text);
        }

        // ------------------------------------------------------------ expressions and conditions

        private Expression expression(int depth) {
            if (depth >= MAX_EXPR_DEPTH || r.nextInt(3) == 0) {
                return switch (r.nextInt(6)) {
                    case 0, 1, 2 -> numericRef();
                    case 3, 4 -> numberLiteral();
                    default -> new FigurativeOperand(Figurative.ZERO);
                };
            }
            Expression e = operation(depth);
            return literalDigits(e) > 18 ? numericRef() : e;
        }

        /** At most how many digits an expression that GnuCOBOL folds to a literal has; 0 for others (S17, S19). */
        private static int literalDigits(Expression e) {
            return switch (e) {
                case NumberLiteral n -> Math.max(n.value().precision(), n.value().scale());
                case FigurativeOperand f -> 1;
                case UnaryMinus u -> literalDigits(u.operand());
                case BinaryOp b -> {
                    int left = literalDigits(b.left());
                    int right = b.op() == BinOp.POW ? 1 : literalDigits(b.right());
                    if (b.op() == BinOp.MUL && right > 0 && left == 0) {
                        yield right; // x * 0 is the literal 0; other products are not folded, which is no harm
                    }
                    yield left == 0 || right == 0 ? 0 : switch (b.op()) {
                        case ADD, SUB -> Math.max(left, right) + 4; // the scales differ by at most 3
                        case MUL -> left + right;
                        case POW -> left * Math.max(1, ((NumberLiteral) b.right()).value().intValue());
                        case DIV -> left + 3;
                    };
                }
                default -> 0;
            };
        }

        private Expression operation(int depth) {
            return switch (r.nextInt(7)) {
                case 0 -> new BinaryOp(BinOp.ADD, expression(depth + 1), expression(depth + 1));
                case 1 -> new BinaryOp(BinOp.SUB, expression(depth + 1), expression(depth + 1));
                case 2 -> new BinaryOp(BinOp.MUL, expression(depth + 1), expression(depth + 1));
                case 3 -> inCondition
                        // The Validator rejects a condition that divides by anything but a non-zero literal.
                        ? new BinaryOp(BinOp.DIV, expression(depth + 1), new NumberLiteral(BigDecimal.valueOf(1 + r.nextInt(9))))
                        : new BinaryOp(BinOp.DIV, expression(depth + 1), expression(depth + 1));
                case 4 -> new BinaryOp(BinOp.POW, expression(depth + 1),
                        new NumberLiteral(BigDecimal.valueOf(withoutZeroPower ? 1 + r.nextInt(3) : r.nextInt(4))));
                default -> new UnaryMinus(expression(depth + 1));
            };
        }

        private Condition condition(int depth) {
            if (depth >= MAX_COND_DEPTH || r.nextInt(2) == 0) {
                return simpleCondition();
            }
            return switch (r.nextInt(4)) {
                case 3 -> valueList();
                case 0 -> new And(condition(depth + 1), condition(depth + 1));
                case 1 -> new Or(condition(depth + 1), condition(depth + 1));
                default -> new Not(condition(depth + 1));
            };
        }

        /** {@code A = 1 OR A = 2}: one item and operator with several values, which COBOL can write as {@code A = (1 OR 2)}. */
        private Condition valueList() {
            boolean text = r.nextBoolean();
            Identifier subject = text ? new Identifier(pick(alnum).name()) : numericRef();
            List<Expression> values = new ArrayList<>();
            for (int n = 2 + r.nextInt(3); n > 0; n--) {
                values.add(text ? alnumComparand() : r.nextInt(4) == 0 ? numericRef() : valueFor(subject));
            }
            RelOp op = values.stream().anyMatch(v -> oversizedNegative(subject, v)) ? RelOp.EQ
                    : RelOp.values()[r.nextInt(RelOp.values().length)];
            boolean or = r.nextBoolean();
            Condition out = new Relational(subject, op, values.get(0));
            for (Expression value : values.subList(1, values.size())) {
                Condition next = new Relational(subject, op, value);
                out = or ? new Or(out, next) : new And(out, next);
            }
            return out;
        }

        private Condition simpleCondition() {
            inCondition = true;
            try {
                RelOp op = RelOp.values()[r.nextInt(RelOp.values().length)];
                return switch (r.nextInt(5)) {
                    case 3 -> r.nextBoolean()
                            ? new Relational(new Identifier(pick(alnum).name()), op, constantOperand())
                            : new Relational(constantOperand(), op, new Identifier(pick(alnum).name()));
                    case 4 -> conditionNames.isEmpty() ? comparison(expression(1), op, expression(1))
                            : new ConditionNameTest(new Identifier(pick(conditionNames)));
                    case 0 -> {
                        Expression left = expression(1);
                        yield comparison(left, op, r.nextBoolean() ? valueFor(left) : expression(1));
                    }
                    case 1 -> new Relational(alnumComparand(), op, alnumComparand());
                    default -> new SignCondition(expression(1), Sign.values()[r.nextInt(3)], r.nextBoolean());
                };
            } finally {
                inCondition = false;
            }
        }

        /** {@code right}, or an item when both are constants and one has decimals, which the Validator rejects (S22). */
        private Expression notConstant(Expression left, Expression right) {
            BigDecimal a = ConstantFolding.literal(left);
            BigDecimal b = ConstantFolding.literal(right);
            return a != null && b != null && Math.max(a.scale(), b.scale()) > 0 ? numericRef() : right;
        }

        /** The Validator rejects an order comparison of an item with a longer negative literal (probe S15). */
        private Relational comparison(Expression left, RelOp op, Expression other) {
            Expression right = notConstant(left, other);
            boolean rejected = oversizedNegative(left, right) || oversizedNegative(right, left);
            return new Relational(left, rejected ? RelOp.EQ : op, right);
        }

        private boolean oversizedNegative(Expression item, Expression literal) {
            BigDecimal value = ConstantFolding.literal(literal);
            return item instanceof Identifier id && value != null && numeric.stream()
                    .anyMatch(i -> i.name().equals(id.name()) && oversizedNegative(i.numeric(), value));
        }

        private static boolean oversizedNegative(NumericPic pic, BigDecimal v) {
            return v.signum() < 0 && v.abs().compareTo(BigDecimal.TEN.pow(pic.intDigits())) >= 0;
        }

        private Expression alnumComparand() {
            return switch (r.nextInt(4)) {
                case 0, 1 -> new Identifier(pick(alnum).name());
                case 2 -> new StringLiteral(text(8));
                default -> new FigurativeOperand(r.nextBoolean() ? Figurative.SPACE : Figurative.ZERO);
            };
        }

        // ------------------------------------------------------------ helpers

        private <T> T pick(List<T> list) {
            return list.get(r.nextInt(list.size()));
        }

        /** Printable ASCII including both quote characters, so delimiter doubling is exercised. */
        private String text(int maxLength) {
            int n = r.nextInt(maxLength + 1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) {
                int pick = r.nextInt(10);
                char c = switch (pick) {
                    case 0 -> '\'';
                    case 1 -> '"';
                    case 2 -> ' ';
                    default -> (char) (0x21 + r.nextInt(0x7e - 0x21 + 1));
                };
                sb.append(c);
            }
            return sb.toString();
        }
    }
}
