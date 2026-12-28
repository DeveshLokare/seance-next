package dev.seance.core.semantic;

import static dev.seance.core.semantic.SemanticTestSupport.P;
import static dev.seance.core.semantic.SemanticTestSupport.error;
import static dev.seance.core.semantic.SemanticTestSupport.source;
import static dev.seance.core.semantic.SemanticTestSupport.validate;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;

/** The comparisons that a WHEN stands for follow the rules of ordinary conditions. */
class EvaluateValidationTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "EVALUATE NUM / 2 WHEN DEC / 4 CONTINUE.",
            "EVALUATE TXT WHEN SPACES THRU 'M' WHEN HIGH-VALUES CONTINUE.",
            "EVALUATE HIGH-VALUES WHEN TXT WHEN ANY CONTINUE.",
            "EVALUATE NUM WHEN -1234 WHEN NOT -1234 CONTINUE.",
            "IF CNT = 2 - 102 OR CNT < - 102 CONTINUE.",
            "EVALUATE 5 WHEN 7 WHEN 2 + 3 WHEN ZERO CONTINUE.",
            "IF - 1.5 > - 2.5 OR 1.5 > ZERO CONTINUE.",
            "IF NUM > 1.5 OR DEC * 1.5 > 2.5 CONTINUE.",
            "EVALUATE NUM ALSO TXT WHEN 1 ALSO 'A' CONTINUE."})
    void accepted(String statement) {
        validate(source(statement));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "EVALUATE 1 / NUM WHEN ANY CONTINUE.           | NUM  | Division",
            "EVALUATE NUM WHEN 1 / CNT CONTINUE.           | CNT  | Division",
            "EVALUATE NUM WHEN 1 THRU 9 / CNT CONTINUE.    | CNT  | Division",
            "EVALUATE TRUE WHEN 1 / CNT > 1 CONTINUE.      | CNT  | Division",
            "EVALUATE NUM WHEN > 1 / CNT CONTINUE.         | CNT  | Division",
            "EVALUATE 'A' WHEN HIGH-VALUES CONTINUE.       | HIGH | anything but a data item",
            "EVALUATE TXT WHEN 5 CONTINUE.                 | TXT  | alphanumeric operand",
            "EVALUATE NUM WHEN 'A' THRU 'B' CONTINUE.      | NUM  | alphanumeric operand",
            "EVALUATE CNT WHEN -100 THRU 5 CONTINUE.       | -100 | ignores its sign",
            "EVALUATE -100 WHEN CNT THRU 5 CONTINUE.       | -100 | ignores its sign",
            "EVALUATE CNT WHEN < -100 CONTINUE.            | -100 | ignores its sign",
            "EVALUATE -200 / 2 WHEN > CNT CONTINUE.        | -200 | with -100 is not supported",
            "IF CNT < 2 - 102 CONTINUE.                    | 2 -  | with -100 is not supported",
            "EVALUATE 1.5 WHEN 2.25 CONTINUE.              | 1.5  | Comparing two constants",
            "EVALUATE NUM WHEN 1 CONTINUE WHEN > 2 AND 5 > .5 CONTINUE. | 5 > | Comparing two constants",
            "IF 11 >= -5.1 + 13.5 CONTINUE.                | 11   | Comparing two constants",
            "IF 1.5 * 2.5 < 4 CONTINUE.                    | 1.5  | Comparing two constants",
            "EVALUATE GRP WHEN ANY CONTINUE.               | GRP  | Group item"})
    void unsupported(String statement, String at, String message) {
        assertThat(error(source(statement), UnsupportedFeatureException.class, P, 8 + statement.indexOf(at)))
                .hasMessageContaining(message);
    }

    @Test
    void namesAreCheckedInEveryPart() {
        error(source("EVALUATE NOPE WHEN ANY CONTINUE."), ParseException.class, P, 17);
        error(source("EVALUATE NUM WHEN 1 THRU NOPE CONTINUE."), ParseException.class, P, 33);
        error(source("EVALUATE NUM WHEN 1 CONTINUE WHEN OTHER", "DISPLAY NOPE."), ParseException.class, P + 1, 16);
    }

    @Test
    void aPerformInsideABranchCountsForRecursion() {
        assertThat(error(source("P1.", "EVALUATE NUM WHEN 1 PERFORM P1."), UnsupportedFeatureException.class,
                P + 1, 28)).hasMessageContaining("Recursive");
        error(source("P1.", "IF NUM = 1 NEXT SENTENCE END-IF PERFORM P1."), UnsupportedFeatureException.class,
                P + 1, 40);
    }
}
