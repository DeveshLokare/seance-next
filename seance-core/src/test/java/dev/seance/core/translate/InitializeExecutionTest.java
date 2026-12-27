package dev.seance.core.translate;

import static dev.seance.core.translate.TranslatorTestSupport.java;
import static dev.seance.core.translate.TranslatorTestSupport.source;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import dev.seance.core.ParseException;
import dev.seance.core.Seance;
import dev.seance.core.TranslationResult;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.Program;
import dev.seance.core.parser.FrontEnd;
import dev.seance.core.verify.InputGenerator;

/** The Java for INITIALIZE and EXIT. What INITIALIZE does is compared with GnuCOBOL by the probes S7 to S7g. */
class InitializeExecutionTest {

    private static final List<String> DATA = List.of("01 G.", "   05 N PIC S9(3)V9 VALUE 5.", "   05 FILLER PIC X VALUE 'Z'.",
            "      88 IS-Z VALUE 'Z'.", "   05 FILLER.", "      10 X PIC X(3) VALUE 'ABC'.", "      10 M PIC 99 VALUE 7.",
            "77 L PIC X(5).");

    @Test
    void oneStorePerNamedItem() {
        assertThat(java(DATA, "P1.", "  INITIALIZE G L.")).contains("""
                        // L15: INITIALIZE G L
                        n.store(CobolMath.ZERO);
                        x.fill(' ');
                        m.store(CobolMath.ZERO);
                        l.fill(' ');
                    }
                """);
        assertThat(java(DATA, "P1.", "  INITIALIZE G REPLACING NUMERIC BY M ALPHANUMERIC BY 'NEW'.")).contains("""
                        n.store(m.value());
                        x.store("NEW");
                        m.store(m.value());
                    }
                """);
        assertThat(java(DATA, "P1.", "  INITIALIZE L REPLACING NUMERIC BY 1.")).contains("""
                        // L15: INITIALIZE L REPLACING NUMERIC BY 1
                    }
                """);
    }

    @Test
    void anExitParagraphIsAnEmptyMethodThatCanBePerformed() {
        String source = source(DATA, "P1.", "  PERFORM P2.", "P2.", "  EXIT.", "P3.", "  DISPLAY 'END'.");
        assertThat(Seance.translate(source).javaSource()).contains("""
                    private void p2() {
                        // L17: EXIT
                    }
                """);
        assertThat(RunHarness.run(source)).isEqualTo("END\n");
    }

    /** {@code count} items; every third one is text, and a value is added to show the order of the stores. */
    private static List<String> bigGroup(int count) {
        List<String> data = new ArrayList<>(List.of("77 V PIC 9(4) VALUE 7.", "01 BIG."));
        for (int i = 1; i <= count; i++) {
            data.add("   05 " + (i % 3 == 0 ? "T" + i + " PIC X(3)." : "I" + i + " PIC 9(3)."));
        }
        return data;
    }

    @Test
    void aLargeGroupIsCutOverSeveralMethods() {
        String source = source(bigGroup(3000), "P1.", "  INITIALIZE BIG REPLACING NUMERIC BY 12 ALPHANUMERIC BY V.",
                "  DISPLAY I1 T3 I1501 T1500 I2999 T3000.", "  IF V = 7 INITIALIZE BIG V", "    DISPLAY I1 T3 I2999 T3000 V.");
        TranslationResult t = Seance.translate(source);
        assertThat(t.javaSource()).contains("p1Part2()", "(continued)");
        assertThat(Pattern.compile("(?m)^        i1\\.store").matcher(t.javaSource()).results()).hasSize(1);
        assertThat(Pattern.compile("\\.store\\(CobolMath.decimal\\(\"12\"\\)\\);").matcher(t.javaSource()).results()).hasSize(2000);
        assertThat(RunHarness.run(t, new byte[0])).isEqualTo("012000012000012000\n000   000   0000\n");
    }

    @Test
    void aSourceCannotGrowWithoutLimit() {
        List<String> many = new ArrayList<>(List.of("P1."));
        for (int i = 0; i < 20; i++) {
            many.add("  INITIALIZE BIG");
        }
        many.add("  CONTINUE.");
        assertThat(Seance.translate(source(bigGroup(1000), many.toArray(String[]::new))).javaSource()).isNotEmpty();
        many.add(1, "  INITIALIZE V");
        assertThat(catchThrowable(() -> Seance.translate(source(bigGroup(1000), many.toArray(String[]::new)))))
                .isInstanceOf(UnsupportedFeatureException.class).hasMessageContaining("20000 items");
        assertThat(catchThrowable(() -> Seance.translate(source(bigGroup(1000), "P1.",
                "  INITIALIZE BIG REPLACING ALPHANUMERIC BY", "    ALL '" + "x".repeat(55) + "'",
                "  INITIALIZE " + "BIG ".repeat(12), "    " + "BIG ".repeat(7) + "."))))
                .isInstanceOf(UnsupportedFeatureException.class);
    }

    @Test
    void aLiteralGivesOneWarningHoweverManyItemsGetIt() {
        TranslationResult t = Seance.translate(source(List.of("01 G.", "   05 A PIC X(3).", "   05 B PIC X(3)."), "P1.",
                "  INITIALIZE G REPLACING ALPHANUMERIC BY '\u00e9'."));
        assertThat(t.warnings()).singleElement().asString().contains("non-ASCII");
    }

    @Test
    void targetsAndValuesHaveToExist() {
        for (String statement : List.of("INITIALIZE NOPE.", "INITIALIZE P1.", "INITIALIZE IS-Z.",
                "INITIALIZE L REPLACING NUMERIC BY NOPE.", "INITIALIZE L REPLACING NUMERIC BY IS-Z.")) {
            assertThat(catchThrowable(() -> Seance.translate(source(DATA, "P1.", "  " + statement))))
                    .as(statement).isInstanceOf(ParseException.class);
        }
    }

    /** INITIALIZE writes items, but no ACCEPT, condition or divisor depends on it. */
    @Test
    void theGeneratedInputsDoNotChange() {
        String[] with = {"P1.", "  ACCEPT M.", "  ACCEPT L.", "  INITIALIZE G REPLACING NUMERIC BY 50.",
                "  IF L = 'YES' DIVIDE M INTO N.", "P2.", "  EXIT."};
        String[] without = with.clone();
        without[3] = "  CONTINUE.";
        without[6] = "  CONTINUE.";
        InputGenerator generator = new InputGenerator();
        Program a = new FrontEnd().parse(source(DATA, with));
        Program b = new FrontEnd().parse(source(DATA, without));
        assertThat(generator.generateAll(generator.schema(a), 42, 100))
                .isEqualTo(generator.generateAll(generator.schema(b), 42, 100));
    }
}
