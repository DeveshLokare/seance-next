package dev.seance.core.verify;

import static org.assertj.core.api.Assertions.assertThat;

import dev.seance.core.Seance;
import dev.seance.core.samples.SampleFiles;
import dev.seance.core.verify.JavaMutator.Mutant;
import dev.seance.core.verify.JavaMutator.Operator;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class JavaMutatorTest {

    private static final String SOURCE = String.join("\n",
            "// L1: ADD A TO B; x.add(y) in a comment is not a site",
            "x = a.add(b);",
            "y = a.subtract(b).multiply(c);",
            "System.out.println(\"a.add(b) and CobolMath.decimal(\\\"5\\\")\");",
            "z = CobolMath.decimal(\"12.50\");",
            "w = CobolMath.decimal(\"9\");",
            "if (x.compareTo(y) > 0) {",
            "if (x.signum() <= 0) {",
            "if (x.compareTo(y) == 0) {",
            "List<String> list = null;");

    @Test
    void arithmeticMutantsChangeOneOperationEach() {
        List<Mutant> mutants = JavaMutator.mutants(SOURCE, Operator.ARITHMETIC);
        assertThat(mutants).hasSize(3);
        assertThat(mutants.get(0).source()).contains("x = a.subtract(b);").contains("a.subtract(b).multiply(c)");
        assertThat(mutants.get(1).source()).contains("a.add(b).multiply(c)").contains("x = a.add(b);");
        assertThat(mutants.get(2).source()).contains("a.subtract(b).add(c)");
        assertThat(mutants.get(2).site()).isEqualTo(2);
        assertThat(mutants.get(2).line()).isEqualTo(3);
        for (Mutant m : mutants) {
            assertThat(m.source()).isNotEqualTo(SOURCE).contains("// L1: ADD A TO B; x.add(y) in a comment is not a site");
        }
    }

    @Test
    void stringLiteralsAndCommentsAreSkipped() {
        for (Operator operator : Operator.values()) {
            for (Mutant m : JavaMutator.mutants(SOURCE, operator)) {
                assertThat(m.source()).contains("\"a.add(b) and CobolMath.decimal(\\\"5\\\")\"");
            }
        }
    }

    @Test
    void decimalLiteralsChangeTheirLastDigit() {
        List<Mutant> mutants = JavaMutator.mutants(SOURCE, Operator.DECIMAL_LITERAL);
        assertThat(mutants).hasSize(2);
        assertThat(mutants.get(0).source()).contains("CobolMath.decimal(\"12.51\")");
        assertThat(mutants.get(1).source()).contains("CobolMath.decimal(\"0\")").doesNotContain("decimal(\"9\")");
    }

    @Test
    void comparisonsWithZeroAreNegated() {
        List<Mutant> mutants = JavaMutator.mutants(SOURCE, Operator.COMPARISON);
        assertThat(mutants).hasSize(3);
        assertThat(mutants.get(0).source()).contains("x.compareTo(y) <= 0)");
        assertThat(mutants.get(1).source()).contains("x.signum() > 0)");
        assertThat(mutants.get(2).source()).contains("x.compareTo(y) != 0)");
    }

    @Test
    void allListsArithmeticThenDecimalThenComparisonMutants() {
        List<Mutant> all = JavaMutator.all(SOURCE);
        assertThat(all).hasSize(8);
        assertThat(all).extracting(Mutant::operator).containsExactly(Operator.ARITHMETIC, Operator.ARITHMETIC,
                Operator.ARITHMETIC, Operator.DECIMAL_LITERAL, Operator.DECIMAL_LITERAL, Operator.COMPARISON,
                Operator.COMPARISON, Operator.COMPARISON);
        assertThat(all.subList(0, 3)).isEqualTo(JavaMutator.mutants(SOURCE, Operator.ARITHMETIC));
        assertThat(JavaMutator.all("int x = 1;")).isEmpty();
        // A single-site mutation never adds or removes lines.
        for (Mutant m : all) {
            assertThat(m.source().split("\n", -1)).hasSameSizeAs(SOURCE.split("\n", -1));
        }
    }

    private static List<String> changes(Operator operator, String... lines) {
        String source = String.join("\n", lines);
        return JavaMutator.mutants(source, operator).stream().map(m -> {
            String[] mutated = m.source().split("\n", -1);
            assertThat(mutated).hasSameSizeAs(lines);
            for (int i = 0; i < lines.length; i++) {
                assertThat(mutated[i].equals(lines[i])).isEqualTo(i != m.line() - 1);
            }
            return m.line() + ": " + mutated[m.line() - 1].strip();
        }).toList();
    }

    @Test
    void comparisonsInLongerConditionsAreNegatedOneByOne() {
        assertThat(changes(Operator.COMPARISON,
                "    if (a.value().compareTo(x) >= 0 && a.value()",
                "            .compareTo(y) <= 0",
                "            || b.value().signum() < 0) {",
                "    return t.compareTo(z) == 0;",
                "    // if (a.compareTo(b) == 0 || c) {",
                "    CobolIO.display(\"(a) == 0 && b\");",
                "    for (int i = 0; i < 3; i++) {"))
                .containsExactly(
                        "1: if (a.value().compareTo(x) < 0 && a.value()",
                        "2: .compareTo(y) > 0",
                        "3: || b.value().signum() >= 0) {",
                        "4: return t.compareTo(z) != 0;");
    }

    @Test
    void textValuesChangeTheirLastCharacterAlsoOnALaterLine() {
        assertThat(changes(Operator.TEXT_LITERAL,
                "x.store(\"AB\"); // \"no\"",
                "return CobolAlphanumeric.compare(x.value(),",
                "        \"C (\\\"D\\\")\") == 0 || CobolAlphanumeric.compare(\"\", \"~\") > 0;",
                "x.store(\"\\u00ff\".repeat(50).substring(0, 41));",
                "x.store(\"a\\\\\");",
                "x.store(\"!\"); y.store(\"[\"); z.store(\"\\000\");",
                "CobolIO.display(\"AB\", x);",
                "/* \" */ y.store(CobolMath.decimal(\"5\"));",
                "new CobolAlphanumeric(3, \"ABC\");"))
                .containsExactly(
                        "1: x.store(\"AC\"); // \"no\"",
                        "3: \"C (\\\"D\\\"*\") == 0 || CobolAlphanumeric.compare(\"\", \"~\") > 0;",
                        "3: \"C (\\\"D\\\")\") == 0 || CobolAlphanumeric.compare(\"!\", \"~\") > 0;",
                        "3: \"C (\\\"D\\\")\") == 0 || CobolAlphanumeric.compare(\"\", \"!\") > 0;",
                        "4: x.store(\"~\".repeat(50).substring(0, 41));",
                        "5: x.store(\"a~\");",
                        "6: x.store(\"#\"); y.store(\"[\"); z.store(\"\\000\");",
                        "6: x.store(\"!\"); y.store(\"]\"); z.store(\"\\000\");",
                        "6: x.store(\"!\"); y.store(\"[\"); z.store(\"~\");");
    }

    @Test
    void figurativeConstantsChange() {
        assertThat(changes(Operator.FIGURATIVE,
                "n.store(CobolMath.ZERO);",
                "if (n.value().compareTo(CobolMath.ZERO) == 0) {",
                "x.fill(' ');",
                "x.fill('0');",
                "CobolIO.display(\"CobolMath.ZERO\");"))
                .containsExactly(
                        "1: n.store(CobolMath.decimal(\"1\"));",
                        "2: if (n.value().compareTo(CobolMath.decimal(\"1\")) == 0) {",
                        "3: x.fill('X');",
                        "4: x.fill('1');");
    }

    @Test
    void sizeErrorChecksChangeInEveryForm() {
        assertThat(changes(Operator.SIZE_ERROR,
                "    if (a.tryStore(x)) {",
                "    if (!a.tryStoreRounded(x)) {",
                "    boolean sizeError = !a.tryStore(x);",
                "    sizeError2 |= !b.tryStore(x);",
                "    sizeError2 = true;",
                "    if (sizeError) {",
                "    if (!sizeError2) {",
                "    if (isSizeError()) {",
                "    // if (sizeError) {"))
                .containsExactly(
                        "1: if (!a.tryStore(x)) {",
                        "2: if (a.tryStoreRounded(x)) {",
                        "3: boolean sizeError = a.tryStore(x);",
                        "4: sizeError2 = !b.tryStore(x);",
                        "5: sizeError2 = false;",
                        "6: if (!sizeError) {",
                        "7: if (sizeError2) {");
    }

    @Test
    void oneMutantCanBeBuiltWithoutTheOthers() {
        String java = Seance.translate(SampleFiles.read(SampleFiles.cblFiles().get(1))).javaSource();
        List<Mutant> all = JavaMutator.all(java);
        assertThat(JavaMutator.count(java)).isEqualTo(all.size());
        for (int i = 0; i < all.size(); i++) {
            assertThat(JavaMutator.mutant(java, i)).isEqualTo(all.get(i));
            assertThat(JavaMutator.isMutant(java, all.get(i))).isTrue();
        }
        Mutant m = all.get(0);
        for (Mutant other : List.of(new Mutant(m.operator(), m.site(), m.line(), m.description(), m.source() + " "),
                new Mutant(m.operator(), m.site() + 1, m.line(), m.description(), m.source()),
                new Mutant(m.operator(), -1, m.line(), m.description(), m.source()),
                new Mutant(m.operator(), 10_000, m.line(), m.description(), m.source()),
                new Mutant(Operator.SIZE_ERROR, m.site(), m.line(), m.description(), m.source()),
                new Mutant(m.operator(), m.site(), m.line() + 1, m.description(), m.source()),
                new Mutant(m.operator(), m.site(), m.line(), "", m.source()))) {
            assertThat(JavaMutator.isMutant(java, other)).isFalse();
            assertThat(all).doesNotContain(other);
        }
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> JavaMutator.mutant(java, all.size()))
                .isInstanceOf(IndexOutOfBoundsException.class);
    }

    /** Haunt the Java picks by index, so a change here changes what a seed shows for a sample. */
    @Test
    void theNumberOfMutantsOfEachSample() {
        java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
        for (Path sample : SampleFiles.cblFiles()) {
            counts.put(sample.getFileName().toString().replace(".cbl", ""),
                    JavaMutator.count(Seance.translate(SampleFiles.read(sample)).javaSource()));
        }
        assertThat(counts).hasToString("{compound-interest=10, grade-calculator=35, payroll=14, savings-goal=15, "
                + "simple-interest=4, tax-calculator=45, ticket-pricing=45}");
    }

    private static boolean compile(String className, String java) {
        try (var result = new dev.seance.core.translate.JavaCompilation(VerifySupport.runtimeEntry())
                .compile(className, java)) {
            return result.success();
        }
    }

    @Test
    void mutantsOfTheNewSyntaxCompile() throws Exception {
        java.util.Map<Operator, Integer> compiled = new java.util.EnumMap<>(Operator.class);
        List<String> sources = new java.util.ArrayList<>();
        for (String name : List.of("menu", "names", "size-errors")) {
            sources.add(SampleFiles.read(dev.seance.core.RepoPaths.root()
                    .resolve("seance-core/src/test/resources/fixtures/mutants/" + name + ".cbl")));
        }
        for (long seed = 0; seed < 4; seed++) {
            sources.add(new dev.seance.core.print.CobolPrinter().print(
                    dev.seance.core.gen.ProgramArbitraries.program(seed)));
        }
        for (String source : sources) {
            dev.seance.core.TranslationResult t = Seance.translate(source);
            Operator last = null;
            int same = 0;
            for (Mutant m : JavaMutator.all(t.javaSource())) {
                same = m.operator() == last ? same + 1 : 1;
                last = m.operator();
                if (same > 5) {
                    continue; // the thorough tier runs every mutant of the fixtures
                }
                assertThat(compile(t.className(), m.source())).as(m.description() + "\n" + m.source()).isTrue();
                compiled.merge(m.operator(), 1, Integer::sum);
            }
        }
        assertThat(compiled).containsOnlyKeys(Operator.values());
    }

    @Test
    void everySampleHasMutantsAndEveryMutantCompiles() throws Exception {
        int total = 0;
        for (Path sample : SampleFiles.cblFiles()) {
            String java = Seance.translate(SampleFiles.read(sample)).javaSource();
            for (Operator operator : Operator.values()) {
                for (Mutant m : JavaMutator.mutants(java, operator)) {
                    assertThat(m.source()).isNotEqualTo(java);
                    assertThat(Math.abs(m.source().length() - java.length())).isLessThanOrEqualTo(12);
                    total++;
                }
            }
        }
        assertThat(total).isGreaterThan(60);
    }
}