package dev.seance.core.translate;

import static dev.seance.core.translate.TranslatorTestSupport.java;
import static dev.seance.core.translate.TranslatorTestSupport.run;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.seance.core.parser.FrontEnd;
import dev.seance.core.semantic.Validator;
import dev.seance.core.verify.InputGenerator;
import dev.seance.core.verify.TestInput;

/**
 * The Java for size-error phrases and REMAINDER. What it does is compared with GnuCOBOL by the probes S1 to S3e and
 * S10c in {@link ProbeTranslationTest}.
 */
class SizeErrorExecutionTest {

    private static final List<String> DATA = List.of("77 A PIC 99 VALUE 95.", "77 B PIC 999 VALUE 95.",
            "77 Z PIC 9 VALUE 0.", "77 BIG PIC 9(5) VALUE 0.");

    @Test
    void aSingleStoreIsTriedInTheIf() {
        assertThat(java(DATA, "P1.", "  ADD 10 TO A ON SIZE ERROR DISPLAY 'S'.")).contains("""
                        if (!a.tryStore(a.value().add(CobolMath.decimal("10")))) {
                            // ON SIZE ERROR
                """).doesNotContain("sizeError", "else");
        assertThat(java(DATA, "P1.", "  COMPUTE A ROUNDED = B NOT ON SIZE ERROR DISPLAY 'N'.")).contains("""
                        if (a.tryStoreRounded(b.value())) {
                            // NOT ON SIZE ERROR
                """).doesNotContain("sizeError", "else");
        assertThat(java(DATA, "P1.", "  COMPUTE A = B ON SIZE ERROR DISPLAY 'S'", "    NOT ON SIZE ERROR DISPLAY 'N'."))
                .contains("if (a.tryStore(b.value())) {", "DISPLAY 'N'", "} else {");
    }

    @Test
    void severalStoresAndDivisionsUseAFlag() {
        assertThat(java(DATA, "P1.", "  ADD 10 TO A B ROUNDED ON SIZE ERROR DISPLAY 'S'.")).contains("""
                        boolean sizeError = !a.tryStore(a.value().add(CobolMath.decimal("10")));
                        sizeError |= !b.tryStoreRounded(b.value().add(CobolMath.decimal("10")));
                        if (sizeError) {
                """);
        assertThat(java(DATA, "P1.", "  DIVIDE Z INTO A NOT ON SIZE ERROR DISPLAY 'N'.")).contains("""
                        boolean sizeError;
                        try {
                            sizeError = !a.tryStore(CobolMath.divide(a.value(), z.value()));
                        } catch (SizeError ignored) {
                            sizeError = true;
                        }
                        if (!sizeError) {
                """);
    }

    @Test
    void theRemainderIsComputedBeforeTheQuotientIsStored() {
        assertThat(java(DATA, "P1.", "  DIVIDE A BY 7 GIVING A REMAINDER B.", "  DIVIDE A BY Z GIVING A REMAINDER A."))
                .contains("""
                        var remainder = CobolMath.remainder(a.value(), CobolMath.decimal("7"), a.decimalDigits());
                        a.store(CobolMath.divide(a.value(), CobolMath.decimal("7")));
                        b.store(remainder);
                """, """
                        try {
                            var remainder2 = CobolMath.remainder(a.value(), z.value(), a.decimalDigits());
                            a.store(CobolMath.divide(a.value(), z.value()));
                            a.store(remainder2);
                        } catch (SizeError ignored) {
                            // Division by zero: A keeps its value, as in GnuCOBOL.
                """);
    }

    /** Regression: the addends were read again for every receiving field (found by comparing random statements). */
    @Test
    void severalAddendsAreSummedOnce() { // S20
        assertThat(java(DATA, "P1.", "  ADD A B TO A B.")).contains("""
                        var sum = a.value().add(b.value());
                        a.store(a.value().add(sum));
                        b.store(b.value().add(sum));
                """);
        assertThat(java(DATA, "P1.", "  ADD A TO A B.", "  ADD A B TO BIG B.", "  ADD A 0 TO A B.")).doesNotContain("var sum");
    }

    @Test
    void theEndWordAloneChangesNothing() {
        assertThat(java(DATA, "P1.", "  ADD 10 TO A END-ADD.")).isEqualTo(java(DATA, "P1.", "  ADD 10 TO A."));
    }

    @Test
    void namesOfTheProgramAreNotShadowed() {
        List<String> data = List.of("77 SIZE-ERROR PIC 9 VALUE 7.", "77 REMAINDER-1 PIC 9.", "77 A PIC 9 VALUE 9.");
        String[] body = {"P1.", "  PERFORM 2 TIMES ADD 1 TO A SIZE-ERROR", "    ON SIZE ERROR ADD 5 TO A SIZE-ERROR",
                "      ON SIZE ERROR DISPLAY 'IN' SIZE-ERROR END-ADD", "  END-ADD END-PERFORM."};
        assertThat(java(data, body)).contains("boolean sizeError2 = ", "boolean sizeError3 = ");
        assertThat(run(data, "", body)).isEqualTo("IN8\nIN9\n");
    }

    @Test
    void nextSentenceInABranch() {
        // Everything behind a jump must be left out, or Java does not compile (S10c shows the behaviour).
        assertThat(run(DATA, "", "P1.",
                "  ADD 10 TO A ON SIZE ERROR NEXT SENTENCE", "    NOT ON SIZE ERROR NEXT SENTENCE END-ADD", "  DISPLAY 'X'.",
                "  PERFORM 3 TIMES", "    DIVIDE A BY Z GIVING A REMAINDER B",
                "      ON SIZE ERROR DISPLAY 'S' NEXT SENTENCE DISPLAY 'X'",
                "      NOT ON SIZE ERROR NEXT SENTENCE END-DIVIDE", "    DISPLAY 'X'", "  END-PERFORM DISPLAY 'X'.",
                "  ADD 1 TO A ON SIZE ERROR NEXT SENTENCE END-ADD DISPLAY 'ON'.",
                "  ADD 1 TO A NOT ON SIZE ERROR NEXT SENTENCE END-ADD DISPLAY 'X'.",
                "  IF Z = 0 ADD 1 TO A ON SIZE ERROR NEXT SENTENCE", "    NOT ON SIZE ERROR NEXT SENTENCE END-ADD",
                "  ELSE NEXT SENTENCE END-IF DISPLAY 'X'.", "  DISPLAY A.")).isEqualTo("S\nON\n98\n");
        // At the end of a sentence there is nothing to skip.
        assertThat(java(DATA, "P1.", "  ADD 1 TO A ON SIZE ERROR NEXT SENTENCE", "    NOT ON SIZE ERROR DISPLAY 'N'.",
                "  DISPLAY 'B'.")).doesNotContain("sentence:");
    }

    /** The first inputs that the verifier generates run both branches of a phrase (Requirement 10). */
    @Test
    void generatedInputsReachBothBranches() {
        InputGenerator generator = new InputGenerator();
        for (String statement : List.of("ADD N TO S", "SUBTRACT N FROM S", "MULTIPLY N BY S", "DIVIDE N INTO S",
                "DIVIDE S BY N GIVING S REMAINDER R", "COMPUTE S ROUNDED = N / (N - S)")) {
            String source = TranslatorTestSupport.source(List.of("77 N PIC 9(4).", "77 S PIC S9(4)V9.", "77 R PIC 9(4)."),
                    "P1.", "  ACCEPT N ACCEPT S.", "  " + statement, "    ON SIZE ERROR DISPLAY 'S'",
                    "    NOT ON SIZE ERROR DISPLAY 'N'.");
            StringBuilder out = new StringBuilder();
            for (TestInput input : generator.generateAll(generator.schema(
                    new Validator().validate(new FrontEnd().parse(source))), 1L, 4)) {
                out.append(RunHarness.run(source, String.join("\n", input.lines()) + "\n"));
            }
            assertThat(out.toString()).as(statement).contains("S", "N");
        }
    }

    // ------------------------------------------------------------------ large methods

    private static List<String> adds(int count) {
        return Collections.nCopies(count, "    ADD 1 TO BIG");
    }

    private static String[] lines(Object... parts) {
        List<String> all = new ArrayList<>();
        for (Object p : parts) {
            if (p instanceof List<?> list) {
                list.forEach(x -> all.add((String) x));
            } else {
                all.add((String) p);
            }
        }
        return all.toArray(String[]::new);
    }

    @Test
    void largeBranchesMoveToHelpersAndTheirJumpsComeBack() {
        String[] body = lines("P1.", "  PERFORM 2 TIMES", adds(1000), "    ADD 10 TO A", "      ON SIZE ERROR", adds(3000),
                "      IF Z = 0 NEXT SENTENCE END-IF", adds(1000), "      NOT ON SIZE ERROR", adds(3000), "    END-ADD",
                adds(1000), "  END-PERFORM", "  DISPLAY 'X'.", "  DISPLAY BIG.");
        assertThat(java(DATA, body)).contains("private boolean p1Part");
        assertThat(run(DATA, "", body)).isEqualTo("04000\n");
    }

    @Test
    void manyGuardedStatementsCompile() {
        List<String> guarded = Collections.nCopies(700,
                "  DIVIDE A BY B GIVING A REMAINDER B SIZE ERROR ADD 1 TO BIG.");
        assertThat(run(DATA, "", lines("P1.", guarded, "  DISPLAY BIG."))).isEqualTo("00699\n");
        assertThat(Arrays.asList(java(DATA, lines("P1.", guarded)).split("\n")))
                .anyMatch(l -> l.contains("private void p1Part"));
    }
}
