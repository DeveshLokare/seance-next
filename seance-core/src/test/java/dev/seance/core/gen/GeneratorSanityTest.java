package dev.seance.core.gen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import dev.seance.core.ast.BinaryOp;
import dev.seance.core.ast.Condition;
import dev.seance.core.ast.DataItem;
import dev.seance.core.ast.Expression;
import dev.seance.core.ast.If;
import dev.seance.core.ast.Not;
import dev.seance.core.ast.And;
import dev.seance.core.ast.Or;
import dev.seance.core.ast.Perform;
import dev.seance.core.ast.Program;
import dev.seance.core.ast.Relational;
import dev.seance.core.ast.SignCondition;
import dev.seance.core.ast.Statement;
import dev.seance.core.ast.UnaryMinus;
import dev.seance.core.ast.Evaluate;
import dev.seance.core.ast.Sentence;
import dev.seance.core.ast.AddTo;
import dev.seance.core.ast.Arithmetic;
import dev.seance.core.ast.Compute;
import dev.seance.core.ast.ConditionName;
import dev.seance.core.ast.Display;
import dev.seance.core.ast.DivideByGiving;
import dev.seance.core.ast.DivideIntoGiving;
import dev.seance.core.ast.Exit;
import dev.seance.core.ast.Figurative;
import dev.seance.core.ast.FigurativeOperand;
import dev.seance.core.ast.FigurativeValue;
import dev.seance.core.ast.Identifier;
import dev.seance.core.ast.Move;
import dev.seance.core.ast.NextSentence;
import dev.seance.core.ast.NumberLiteral;
import dev.seance.core.ast.NumericPic;
import dev.seance.core.ast.NumericValue;
import dev.seance.core.ast.RoundTarget;
import dev.seance.core.ast.SetTrue;
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.ast.StringValue;
import dev.seance.core.ast.WhenObject;
import dev.seance.core.semantic.Validator;

/** Task 14.1: generated programs are valid and, across a sample, use every statement form. */
class GeneratorSanityTest {

    private final Set<String> forms = new HashSet<>();

    @Test
    void generatedProgramsAreValidAndCoverEveryForm() {
        for (long seed = 0; seed < 1500; seed++) {
            Program p = ProgramArbitraries.program(seed);
            assertThat(new Validator().validate(p)).isSameAs(p);
            p.workingStorage().forEach(this::data);
            p.workingStorage().forEach(d -> depth(d, 1));
            p.leadingStatements().forEach(this::statement);
            p.paragraphs().forEach(para -> para.statements().forEach(this::statement));
            p.paragraphs().stream().filter(para -> para.statements().size() == 1
                    && para.statements().get(0) instanceof dev.seance.core.ast.Exit).forEach(x -> forms.add("EXIT paragraph"));
        }
        assertThat(forms).contains(
                "Move", "AddTo", "AddGiving", "SubtractFrom", "SubtractGiving", "MultiplyBy", "MultiplyGiving",
                "DivideInto", "DivideIntoGiving", "DivideByGiving", "Compute", "If", "Display", "Accept", "StopRun",
                "Goback", "Continue",
                "Perform out PerformOnce", "Perform out PerformTimes", "Perform out PerformUntil",
                "Perform out PerformVarying", "Perform inline PerformTimes", "Perform inline PerformUntil",
                "Perform inline PerformVarying",
                "ADD", "SUB", "MUL", "DIV", "POW", "UnaryMinus",
                "Relational", "SignCondition", "Not", "And", "Or",
                "SetTrue", "ConditionNameTest", "FILLER", "level 88",
                "Evaluate", "Sentence", "NextSentence", "WHEN", "stacked WHEN", "WHEN OTHER",
                "subject Of", "subject Test", "subject Truth",
                "object Any", "object Range", "object Partial", "object Test", "object Truth",
                "ON SIZE ERROR", "NOT ON SIZE ERROR", "both size-error phrases", "REMAINDER",
                "size error in size error", "NEXT SENTENCE in size error",
                "Initialize", "INITIALIZE group", "no REPLACING", "REPLACING 1", "REPLACING 2", "REPLACING BY item",
                "EXIT paragraph",
                "group", "level 77", "NumericValue", "StringValue", "FigurativeValue",
                // Requirement 5: level-88 names
                "88 number", "88 number THRU", "88 text", "88 text THRU", "88 constant", "88 constant THRU",
                "88 several values", "88 on FILLER", "88 on a text item", "88 on a numeric item",
                "SET several names", "NOT condition name",
                // Requirement 6: EVALUATE
                "several subjects", "WHEN number", "WHEN number THRU", "WHEN NOT number", "WHEN NOT number THRU",
                "WHEN text", "WHEN text THRU", "WHEN NOT text", "WHEN NOT text THRU", "WHEN item", "WHEN item THRU",
                "WHEN constant", "WHEN constant THRU", "WHEN expression", "WHEN without statements",
                "EVALUATE in WHEN", "NEXT SENTENCE in Evaluate",
                // Requirement 7: size errors
                "size error AddTo", "size error AddGiving", "size error SubtractFrom", "size error SubtractGiving",
                "size error MultiplyBy", "size error MultiplyGiving", "size error DivideInto",
                "size error DivideIntoGiving", "size error DivideByGiving", "size error Compute",
                "size error of several receivers", "size error ROUNDED", "REMAINDER size error", "REMAINDER ROUNDED",
                // Requirement 8: conditions; SpellingVariants writes them in the abbreviated forms
                "list of numbers with OR", "list of numbers with AND", "list of texts with OR", "list of texts with AND",
                "NEXT SENTENCE in If", "NEXT SENTENCE in Perform", "literal .5",
                // Requirement 9
                "INITIALIZE item", "INITIALIZE twice", "INITIALIZE several targets", "REPLACING NUMERIC",
                "REPLACING ALPHANUMERIC", "REPLACING BY constant", "EXIT beside other statements",
                "FILLER group", "a level above 02", "three levels",
                "VALUE HIGH_VALUE", "VALUE LOW_VALUE", "VALUE QUOTE", "VALUE ALL",
                "Move HIGH_VALUE", "Move LOW_VALUE", "Move QUOTE", "Move ALL", "Move ALL to a number",
                "Display HIGH_VALUE", "Display LOW_VALUE", "Display QUOTE", "Display ALL",
                "compared HIGH_VALUE", "compared LOW_VALUE", "compared QUOTE", "compared ALL");
    }

    private static String kind(boolean number, boolean text) {
        return number ? "number" : text ? "text" : "constant";
    }

    /** The parts of a level-88 entry. */
    private void conditionNames(DataItem d) {
        for (ConditionName c : d.conditionNames()) {
            forms.add(d.isFiller() ? "88 on FILLER"
                    : d.pic().orElseThrow() instanceof NumericPic ? "88 on a numeric item" : "88 on a text item");
            if (c.values().size() > 1) {
                forms.add("88 several values");
            }
            c.values().forEach(v -> forms.add("88 " + kind(v.low() instanceof NumericValue, v.low() instanceof StringValue)
                    + (v.high().isPresent() ? " THRU" : "")));
        }
    }

    private void whenRange(WhenObject.Range r) {
        Expression low = r.low();
        String what = low instanceof Identifier ? "item" : low instanceof BinaryOp || low instanceof UnaryMinus
                ? "expression" : kind(low instanceof NumberLiteral, low instanceof StringLiteral);
        forms.add("WHEN " + (r.negated() && (what.equals("number") || what.equals("text")) ? "NOT " : "") + what
                + (r.high().isPresent() ? " THRU" : ""));
        expression(low);
        r.high().ifPresent(this::expression);
    }

    /** {@code A = 1 OR A = 2}, which {@link SpellingVariants} can write as a list of values. */
    private void valueList(Condition whole, Condition left, Condition right) {
        Condition last = left instanceof Or o ? o.right() : left instanceof And a ? a.right() : left;
        if (last instanceof Relational x && right instanceof Relational y && x.left() instanceof Identifier
                && x.left().equals(y.left()) && x.op() == y.op()) {
            boolean text = y.right() instanceof StringLiteral;
            if (text || y.right() instanceof NumberLiteral) {
                forms.add("list of " + (text ? "texts" : "numbers") + " with " + (whole instanceof Or ? "OR" : "AND"));
            }
        }
    }

    private void constant(String where, Object operand) {
        if (operand instanceof FigurativeOperand f) {
            forms.add(where + " " + f.kind());
        } else if (operand instanceof NumberLiteral n && n.text().matches("-?\\..*")) {
            forms.add("literal .5");
        }
    }

    private void nested(Statement s) {
        for (List<Statement> block : s.blocks()) {
            for (Statement inner : block) {
                if (inner instanceof NextSentence) {
                    forms.add("NEXT SENTENCE in " + s.getClass().getSimpleName());
                }
                if (inner instanceof Exit && block.size() > 1) {
                    forms.add("EXIT beside other statements");
                }
                if (inner instanceof Evaluate && s instanceof Evaluate) {
                    forms.add("EVALUATE in WHEN");
                }
            }
        }
    }

    private void sizeError(Arithmetic a) {
        String name = a.getClass().getSimpleName();
        boolean phrase = a.sizeError().isPresent();
        if (phrase) {
            forms.add("size error " + name);
        }
        boolean rounded = switch (a) {
            case AddTo x -> {
                if (phrase && x.targets().size() > 1) {
                    forms.add("size error of several receivers");
                }
                yield x.targets().stream().anyMatch(RoundTarget::rounded);
            }
            case DivideIntoGiving x -> remainder(x.remainder().isPresent(), phrase, x.giving());
            case DivideByGiving x -> remainder(x.remainder().isPresent(), phrase, x.giving());
            case Compute x -> x.rounded();
            default -> false;
        };
        if (phrase && rounded) {
            forms.add("size error ROUNDED");
        }
    }

    private boolean remainder(boolean present, boolean phrase, RoundTarget quotient) {
        if (present) {
            forms.add(phrase ? "REMAINDER size error" : "REMAINDER");
            if (quotient.rounded()) {
                forms.add("REMAINDER ROUNDED");
            }
        }
        return quotient.rounded();
    }

    private void depth(DataItem d, int depth) {
        if (depth == 3) {
            forms.add("three levels");
        }
        if (d.level() > 2 && d.level() < 50) {
            forms.add("a level above 02");
        }
        d.children().forEach(c -> depth(c, depth + 1));
    }

    private void data(DataItem d) {
        conditionNames(d);
        if (d.isGroup() && d.isFiller()) {
            forms.add("FILLER group");
        }
        d.value().ifPresent(v -> {
            if (v instanceof FigurativeValue f) {
                forms.add("VALUE " + f.kind());
            }
        });
        if (d.isGroup()) {
            forms.add("group");
        }
        if (d.isFiller()) {
            forms.add("FILLER");
        }
        if (!d.conditionNames().isEmpty()) {
            forms.add("level 88");
        }
        if (d.level() == 77) {
            forms.add("level 77");
        }
        d.value().ifPresent(v -> forms.add(v.getClass().getSimpleName()));
        d.children().forEach(this::data);
    }

    private void statement(Statement s) {
        forms.add(s.getClass().getSimpleName());
        nested(s);
        switch (s) {
            case SetTrue x -> {
                if (x.names().size() > 1) {
                    forms.add("SET several names");
                }
            }
            case Move m -> {
                constant("Move", m.source());
                if (m.source() instanceof FigurativeOperand f && f.kind() == Figurative.ALL
                        && m.targets().get(0).name().matches("[NS]\\d+")) {
                    forms.add("Move ALL to a number");
                }
            }
            case Display d -> d.operands().forEach(o -> constant("Display", o));
            case If i -> {
                condition(i.condition());
                i.blocks().forEach(b -> b.forEach(this::statement));
            }
            case Evaluate e -> {
                e.subjects().forEach(x -> forms.add("subject " + x.getClass().getSimpleName()));
                if (e.subjects().size() > 1) {
                    forms.add("several subjects");
                }
                e.branches().forEach(b -> {
                    if (b.statements().isEmpty()) {
                        forms.add("WHEN without statements");
                    }
                    b.phrases().forEach(p -> p.objects().forEach(o -> {
                        if (o instanceof WhenObject.Range r) {
                            whenRange(r);
                        }
                    }));
                    forms.add(b.isOther() ? "WHEN OTHER" : b.phrases().size() > 1 ? "stacked WHEN" : "WHEN");
                    b.phrases().forEach(p -> p.objects().forEach(o -> forms.add("object " + o.getClass().getSimpleName())));
                    b.phrases().forEach(p -> e.tests(p).ifPresent(tests -> tests.forEach(this::condition)));
                    b.statements().forEach(this::statement);
                });
            }
            case Sentence x -> x.statements().forEach(this::statement);
            case dev.seance.core.ast.Initialize i -> {
                forms.add(i.replacing().isEmpty() ? "no REPLACING" : "REPLACING " + i.replacing().size());
                if (i.targets().size() > 1) {
                    forms.add(new HashSet<>(i.targets()).size() < i.targets().size() ? "INITIALIZE twice"
                            : "INITIALIZE several targets");
                }
                if (i.targets().stream().anyMatch(t -> !t.name().startsWith("G"))) {
                    forms.add("INITIALIZE item");
                }
                i.replacing().forEach(v -> {
                    forms.add("REPLACING " + v.category());
                    if (v.value() instanceof FigurativeOperand) {
                        forms.add("REPLACING BY constant");
                    }
                });
                if (i.targets().stream().anyMatch(t -> t.name().startsWith("G"))) {
                    forms.add("INITIALIZE group");
                }
                if (i.replacing().stream().anyMatch(v -> v.value() instanceof dev.seance.core.ast.Identifier)) {
                    forms.add("REPLACING BY item");
                }
            }
            case Perform p -> {
                forms.add("Perform " + (p.isInline() ? "inline " : "out ") + p.kind().getClass().getSimpleName());
                p.inlineBody().forEach(this::statement);
            }
            case dev.seance.core.ast.Arithmetic a -> {
                sizeError(a);
                switch (a) {
                    case dev.seance.core.ast.Compute c -> expression(c.expr());
                    default -> {
                    }
                }
                a.sizeError().ifPresent(p -> {
                    forms.add(p.notOnError().isEmpty() ? "ON SIZE ERROR"
                            : p.onError().isEmpty() ? "NOT ON SIZE ERROR" : "both size-error phrases");
                    a.blocks().forEach(b -> b.forEach(inner -> {
                        if (inner instanceof dev.seance.core.ast.Arithmetic i && i.sizeError().isPresent()) {
                            forms.add("size error in size error");
                        }
                        if (inner instanceof dev.seance.core.ast.NextSentence) {
                            forms.add("NEXT SENTENCE in size error");
                        }
                    }));
                });
                a.blocks().forEach(b -> b.forEach(this::statement));
            }
            default -> {
            }
        }
    }

    private void condition(Condition c) {
        forms.add(c.getClass().getSimpleName());
        switch (c) {
            case Relational r -> {
                expression(r.left());
                expression(r.right());
            }
            case SignCondition sc -> expression(sc.operand());
            case dev.seance.core.ast.ConditionNameTest t -> {
            }
            case Not n -> {
                if (n.inner() instanceof dev.seance.core.ast.ConditionNameTest) {
                    forms.add("NOT condition name");
                }
                condition(n.inner());
            }
            case And a -> {
                valueList(a, a.left(), a.right());
                List.of(a.left(), a.right()).forEach(this::condition);
            }
            case Or o -> {
                valueList(o, o.left(), o.right());
                List.of(o.left(), o.right()).forEach(this::condition);
            }
        }
    }

    private void expression(Expression e) {
        constant("compared", e);
        if (e instanceof BinaryOp b) {
            forms.add(b.op().name());
            expression(b.left());
            expression(b.right());
        } else if (e instanceof UnaryMinus u) {
            forms.add("UnaryMinus");
            expression(u.operand());
        }
    }

    @Test
    void fractionOnlyAcceptTargetsAreRare() {
        int acceptTargets = 0;
        int fractionOnlyAccept = 0;
        int otherNumeric = 0;
        int fractionOnlyOther = 0;
        for (long seed = 0; seed < 5_000; seed++) {
            Program p = ProgramArbitraries.program(seed);
            java.util.Map<String, dev.seance.core.ast.NumericPic> numericItems = new java.util.HashMap<>();
            p.workingStorage().forEach(d -> collectNumeric(d, numericItems));
            Set<String> accepted = new HashSet<>();
            List<String> targets = new java.util.ArrayList<>();
            p.leadingStatements().forEach(st -> collectAccepts(st, targets));
            p.paragraphs().forEach(para -> para.statements().forEach(st -> collectAccepts(st, targets)));
            for (String target : targets) {
                accepted.add(target);
                acceptTargets++;
                dev.seance.core.ast.NumericPic pic = numericItems.get(target);
                if (pic != null && pic.intDigits() == 0) {
                    fractionOnlyAccept++;
                }
            }
            for (var entry : numericItems.entrySet()) {
                if (!accepted.contains(entry.getKey())) {
                    otherNumeric++;
                    if (entry.getValue().intDigits() == 0) {
                        fractionOnlyOther++;
                    }
                }
            }
        }
        assertThat(acceptTargets).as("ACCEPT statements measured").isGreaterThanOrEqualTo(1_000);
        assertThat(fractionOnlyAccept * 100).as("fraction-only ACCEPT targets").isLessThanOrEqualTo(acceptTargets);
        assertThat(fractionOnlyOther * 100).as("fraction-only items elsewhere").isGreaterThanOrEqualTo(otherNumeric);
    }

    private static void collectNumeric(DataItem item, java.util.Map<String, dev.seance.core.ast.NumericPic> out) {
        item.pic().ifPresent(pic -> {
            if (pic instanceof dev.seance.core.ast.NumericPic n) {
                out.put(item.name(), n);
            }
        });
        item.children().forEach(c -> collectNumeric(c, out));
    }

    private static void collectAccepts(Statement s, List<String> out) {
        switch (s) {
            case dev.seance.core.ast.Accept a -> out.add(a.target().name());
            default -> s.blocks().forEach(b -> b.forEach(st -> collectAccepts(st, out)));
        }
    }
}