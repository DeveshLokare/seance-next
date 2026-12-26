package dev.seance.core.translate;

import static dev.seance.core.translate.TranslatorTestSupport.java;
import static dev.seance.core.translate.TranslatorTestSupport.run;
import static dev.seance.core.translate.TranslatorTestSupport.source;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.seance.core.Seance;
import dev.seance.core.TranslationException;

/** EVALUATE and NEXT SENTENCE; most of their behaviour is compared with GnuCOBOL in {@link ProbeTranslationTest}. */
class EvaluateExecutionTest {

    @Test
    void aComputedSubjectIsComputedOnce() {
        String java = java("P1.", "  EVALUATE NUM + 1 ALSO NUM > 5", "    WHEN 1 ALSO TRUE CONTINUE",
                "    WHEN > 3 AND < 7 ALSO FALSE CONTINUE", "    WHEN 5 ALSO ANY CONTINUE.");
        assertThat(java).containsOnlyOnce("num.value().add(").containsOnlyOnce("num.value().compareTo(")
                .contains("var subject = num.value().add(CobolMath.decimal(\"1\"));",
                        "boolean subject2 = num.value().compareTo(CobolMath.decimal(\"5\")) > 0;",
                        "&& !subject2) {");
    }

    @Test
    void everyMethodNumbersItsSubjectsFromTheStart() {
        String java = java("P1.", "  EVALUATE NUM + 1 WHEN 1 CONTINUE.", "  EVALUATE NUM + 2 WHEN 1 CONTINUE.",
                "P2.", "  EVALUATE NUM + 3 WHEN 1 CONTINUE.");
        assertThat(java).contains("var subject = num.value().add(CobolMath.decimal(\"1\"))",
                "var subject2 = num.value().add(CobolMath.decimal(\"2\"))",
                "var subject = num.value().add(CobolMath.decimal(\"3\"))");
    }

    @Test
    void aWhenThatAlwaysMatchesEndsTheChain() {
        String java = java("P1.", "  EVALUATE NUM", "    WHEN 1 DISPLAY 'A'", "    WHEN ANY DISPLAY 'B'",
                "    WHEN 2 DISPLAY 'C'.");
        assertThat(java).contains("} else {\n            // L17: WHEN ANY")
                .contains("// L18: never reached, because the WHEN before it always matches.")
                .doesNotContain("display(\"C\")");
        assertThat(run("", "P1.", "  EVALUATE TRUE WHEN ANY DISPLAY 'A' WHEN OTHER DISPLAY 'B'."))
                .isEqualTo("A\n");
        assertThat(run("", "P1.", "  EVALUATE TRUE WHEN FALSE DISPLAY 'A'", "    WHEN OTHER DISPLAY 'B'."))
                .isEqualTo("B\n");
    }

    @Test
    void nextSentenceAtTheEndNeedsNoJump() {
        String java = java("P1.", "  IF NUM = 1 NEXT SENTENCE ELSE DISPLAY 'A'.", "  DISPLAY 'B'.");
        assertThat(java).doesNotContain("sentence:").contains("// L15: NEXT SENTENCE\n        } else {");
    }

    @Test
    void whatNextSentenceAlwaysSkipsIsLeftOut() {
        // Java rejects statements that cannot be reached, so all of this has to compile.
        assertThat(run("", "P1.",
                "  PERFORM VARYING I FROM 1 BY 1 UNTIL I > 3",
                "    DISPLAY 'A' NEXT SENTENCE DISPLAY 'X'",
                "  END-PERFORM DISPLAY 'X'.",
                "  PERFORM UNTIL I = 9 NEXT SENTENCE END-PERFORM DISPLAY 'X'.",
                "  PERFORM 3 TIMES",
                "    EVALUATE NUM WHEN 1 NEXT SENTENCE",
                "      WHEN OTHER IF I = 1 NEXT SENTENCE",
                "        ELSE NEXT SENTENCE END-IF",
                "    END-EVALUATE DISPLAY 'X'",
                "  END-PERFORM DISPLAY 'X'.",
                "  IF NUM = 0 IF I = 1 NEXT SENTENCE END-IF",
                "  ELSE NEXT SENTENCE END-IF DISPLAY 'X'.",
                "  EVALUATE TRUE WHEN ANY NEXT SENTENCE END-EVALUATE DISPLAY 'X'.",
                "  DISPLAY 'END ' I.")).isEqualTo("A\nEND 1\n");
    }

    // ------------------------------------------------------------------ large methods

    private static final List<String> DATA = List.of("77 BIG PIC 9(5) VALUE 0.", "77 N PIC 9(3) VALUE 0.");

    private static String[] lines(Object... parts) {
        List<String> all = new ArrayList<>();
        for (Object p : parts) {
            all.addAll(p instanceof String s ? List.of(s) : Arrays.asList((String[]) p));
        }
        return all.toArray(String[]::new);
    }

    private static String[] adds(int count) {
        return Collections.nCopies(count, "    ADD 1 TO BIG").toArray(String[]::new);
    }

    @Test
    void nextSentenceLeavesTheCallersOfHelperMethodsToo() {
        String[] body = lines("P1.", "  PERFORM 2 TIMES", adds(1500),
                "    IF N = 0", adds(1500), "      IF BIG > 5 NEXT SENTENCE END-IF", adds(1500), "    END-IF",
                adds(1500), "  END-PERFORM", "  DISPLAY 'X'.", "  DISPLAY BIG.");
        String java = java(DATA, body);
        assertThat(java).contains("private boolean p1Part", "return true;", "return false;", "break sentence;");
        assertThat(run(DATA, "", body)).isEqualTo("03000\n");
    }

    @Test
    void aHelperThatAlwaysJumpsCompiles() {
        String[] body = lines("P1.", "  PERFORM 2 TIMES", adds(3000), "    IF N = 0", adds(3000),
                "      NEXT SENTENCE", "    ELSE NEXT SENTENCE END-IF", "  END-PERFORM", "  DISPLAY 'X'.",
                "  IF N = 0", adds(3000), "    NEXT SENTENCE", "  ELSE DISPLAY 'Y'.", "  DISPLAY BIG.");
        assertThat(run(DATA, "", body)).isEqualTo("09000\n");
    }

    @Test
    void largeBranchesOfAnEvaluateMoveToHelpers() {
        List<String> body = new ArrayList<>(List.of("P1.", "  MOVE 7 TO N", "  EVALUATE N"));
        for (int k = 0; k < 20; k++) {
            body.add("    WHEN " + k);
            body.addAll(List.of(adds(150 + k)));
        }
        body.addAll(List.of("    WHEN OTHER NEXT SENTENCE", "  END-EVALUATE", "  DISPLAY BIG."));
        assertThat(run(DATA, "", body.toArray(String[]::new))).isEqualTo("00157\n");
    }

    @Test
    void aLongChainOfWhensCompilesUpToTheLimit() {
        assertThat(run(DATA, "", chain(400))).isEqualTo("399\n");
        assertThatThrownBy(() -> Seance.translate(source(DATA, chain(1500)))).isInstanceOf(TranslationException.class)
                .hasMessageContaining("Statement too large to translate");
    }

    private static String[] chain(int whens) {
        List<String> body = new ArrayList<>(List.of("P1.", "  MOVE 399 TO N", "  EVALUATE N"));
        for (int k = 0; k < whens; k++) {
            body.add("    WHEN " + k + " DISPLAY " + k);
        }
        body.add("  END-EVALUATE.");
        return body.toArray(String[]::new);
    }
}
