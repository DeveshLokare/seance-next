package dev.seance.core.semantic;

import static dev.seance.core.semantic.SemanticTestSupport.DATA_FIRST_LINE;
import static dev.seance.core.semantic.SemanticTestSupport.error;
import static dev.seance.core.semantic.SemanticTestSupport.source;
import static dev.seance.core.semantic.SemanticTestSupport.validate;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.parser.FrontEnd;
import dev.seance.core.verify.InputGenerator;
import dev.seance.core.verify.InputSchema;

/** Level-88 names, figurative constants, and the comparison that GnuCOBOL gets wrong (probes S4, S13 to S15). */
class ConditionNameValidationTest {

    private static final List<String> DATA = List.of(
            "01 N PIC S9(2)V9.",                // 5
            "   88 N-OK VALUES 1 THRU 5, -7.",  // 6
            "   88 N-LONG VALUE -100 THRU 5.",  // 7
            "   88 N-SAME VALUE -100.",         // 8
            "01 X PIC X(3).",                   // 9
            "   88 X-OK VALUE 'AB' 7.");        // 10
    /** The first procedure line. */
    private static final int LINE = DATA_FIRST_LINE + DATA.size() + 1;

    @ParameterizedTest
    @ValueSource(strings = {"IF N-OK CONTINUE END-IF.", "SET N-OK X-OK TO TRUE.", "IF NOT X-OK CONTINUE END-IF.",
            "IF N-SAME CONTINUE END-IF.", "SET N-LONG TO TRUE.", "IF N = -100 CONTINUE END-IF.",
            "IF N < -99.9 CONTINUE END-IF.", "IF N < - 100 CONTINUE END-IF.", "IF N < 100 CONTINUE END-IF.",
            "IF N + 1 < -100 CONTINUE END-IF.", "MOVE ALL '12' TO N.", "MOVE HIGH-VALUES TO X.",
            "IF X > LOW-VALUES CONTINUE END-IF.", "DISPLAY QUOTES ALL 'A' HIGH-VALUES."})
    void accepted(String statement) {
        validate(source(DATA, statement));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "IF N < -100 CONTINUE END-IF.          | -100  | ignores its sign",
            "IF -100.5 >= N CONTINUE END-IF.       | -100  | ignores its sign",
            "IF N-LONG CONTINUE END-IF.            | N-LONG| ignores its sign",
            "MOVE HIGH-VALUES TO N.                | HIGH  | HIGH-VALUES in MOVE to a numeric item",
            "MOVE ALL 'A1' TO N.                   | ALL   | ALL in MOVE to a numeric item",
            "IF 'A' = HIGH-VALUES CONTINUE END-IF. | HIGH  | anything but a data item"})
    void unsupported(String statement, String at, String message) {
        assertThat(error(source(DATA, statement), UnsupportedFeatureException.class, LINE, 8 + statement.indexOf(at)))
                .hasMessageContaining(message);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "SET X TO TRUE.               | X    | is not a condition name",
            "MOVE N-OK TO X.              | N-OK | cannot be used in MOVE",
            "COMPUTE N = HIGH-VALUES + 1. | HIGH | cannot be used in arithmetic"})
    void malformed(String statement, String at, String message) {
        assertThat(error(source(DATA, statement), ParseException.class, LINE, 8 + statement.indexOf(at)))
                .hasMessageContaining(message);
    }

    @Test
    void aNameIsUniqueAcrossItemsConditionsAndParagraphs() {
        assertThat(error(source(List.of("01 A PIC 9.", "   88 A VALUE 1.")), UnsupportedFeatureException.class, 6, 14))
                .hasMessageContaining("Duplicate data name A");
        assertThat(error(source(List.of("01 A PIC 9.", "   88 B VALUE 1."), "B.", "    STOP RUN."),
                ParseException.class, 8, 8)).hasMessageContaining("already a condition name");
    }

    @Test
    void valuesOfAUsedConditionNameSteerTheInputs() {
        InputSchema schema = new InputGenerator().schema(new FrontEnd().parse(source(DATA, "ACCEPT N ACCEPT X",
                "IF N-OK AND X-OK CONTINUE END-IF.")));
        assertThat(schema.constants()).extracting(c -> c.toPlainString()).containsExactly("1", "5", "-7");
        assertThat(schema.literalsFor("X")).containsExactly("AB", "7");
    }
}
