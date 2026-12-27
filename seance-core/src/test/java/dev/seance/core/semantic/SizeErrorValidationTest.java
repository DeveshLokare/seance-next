package dev.seance.core.semantic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import dev.seance.core.ParseException;
import dev.seance.core.Seance;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.Compute;
import dev.seance.core.coverage.CoverageReport;
import dev.seance.core.coverage.Finding;
import dev.seance.core.parser.FrontEnd;

/** Checks of size-error phrases and REMAINDER, and the constants that GnuCOBOL folds. */
class SizeErrorValidationTest {

    private static String program(String... lines) {
        StringBuilder sb = new StringBuilder();
        for (String l : List.of("IDENTIFICATION DIVISION.", "PROGRAM-ID. T.", "DATA DIVISION.", "WORKING-STORAGE SECTION.",
                "01 N PIC 9(3).", "01 X PIC X(3).", "01 G.", "   05 H PIC 9.", "PROCEDURE DIVISION.", "P1.")) {
            sb.append("       ").append(l).append('\n');
        }
        for (String l : lines) {
            sb.append("           ").append(l).append('\n');
        }
        return sb.toString();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DIVIDE N BY 2 GIVING N REMAINDER X.", "DIVIDE 2 INTO N GIVING N REMAINDER NOPE.",
            "ADD 1 TO N ON SIZE ERROR ADD 1 TO X.", "ADD 1 TO N NOT ON SIZE ERROR MOVE NOPE TO N.",
            "ADD 1 TO N ON SIZE ERROR PERFORM NOPE."})
    void errorsInReceiversAndBranches(String statement) {
        assertThat(catchThrowable(() -> Seance.translate(program(statement)))).isInstanceOf(ParseException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DIVIDE N BY 2 GIVING N REMAINDER G.", "ADD 1 TO N ON SIZE ERROR MOVE G TO N.",
            "ADD 1 TO N ON SIZE ERROR IF 1 / N = 2 CONTINUE.", "ADD 1 TO N NOT ON SIZE ERROR PERFORM P1.",
            "COMPUTE N = N ** 0 ON SIZE ERROR CONTINUE.", "COMPUTE N = 1 / ((N - 1) ** 0) NOT SIZE ERROR CONTINUE.",
            "COMPUTE N = 0.0 ** 0 ON SIZE ERROR CONTINUE.", "COMPUTE N = (0.5 * 0) ** 0 ON SIZE ERROR CONTINUE."})
    void unsupportedInReceiversAndBranches(String statement) {
        assertThat(catchThrowable(() -> Seance.translate(program(statement)))).isInstanceOf(UnsupportedFeatureException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"COMPUTE N = N ** 0.", "COMPUTE N = N ** 0 END-COMPUTE.",
            "COMPUTE N = 0 ** 0 ON SIZE ERROR CONTINUE.", "COMPUTE N = 5.5 ** 0 ON SIZE ERROR CONTINUE.",
            "COMPUTE N = 1 ON SIZE ERROR COMPUTE N = N ** 0."})
    void powersWithTheExponentZeroThatGnuCobolGetsRight(String statement) {
        assertThatCode(() -> Seance.translate(program(statement))).doesNotThrowAnyException();
    }

    @Test
    void aScanFindsWhatEveryBranchHolds() {
        CoverageReport r = Seance.coverage(program(
                "DIVIDE N BY 2 GIVING N REMAINDER G",
                "    ON SIZE ERROR MOVE G TO N",
                "    NOT ON SIZE ERROR",
                "        COMPUTE N H = 1",
                "            ON SIZE ERROR GO TO P1",
                "            NOT ON SIZE ERROR DISPLAY G",
                "        END-COMPUTE",
                "END-DIVIDE",
                "ADD 1 TO N END-ADD."));
        assertThat(r.complete()).isTrue();
        assertThat(r.findings().stream().map(Finding::line)).containsExactly(11, 12, 14, 15, 16);
        assertThat(r.statements()).isEqualTo(6);
        assertThat(r.supported()).isEqualTo(1);
    }

    @Test
    void aFoldedQuotientTakesPartInTheOverflowOfConstants() { // S19b
        assertThat(catchThrowable(() -> Seance.translate(program("COMPUTE N = 6 / 3 * 900000000000000000 * 10."))))
                .isInstanceOf(UnsupportedFeatureException.class).hasMessageContaining("sum or product of literals");
        assertThat(catchThrowable(() -> Seance.translate(program("COMPUTE N = (4 * 2.50) ** 18 * 100."))))
                .isInstanceOf(UnsupportedFeatureException.class).hasMessageContaining("sum or product of literals");
        // GnuCOBOL computes these at run time, and N * 0 is the literal 0.
        assertThatCode(() -> Seance.translate(program("COMPUTE N = 7 / 3 * 900000000000000000 * 10.",
                "COMPUTE N = N * 0 * 900000000000000000 * 900000000000000000."))).doesNotThrowAnyException();
    }

    @ParameterizedTest // probe S19
    @CsvSource({"5,5", "0,0", "N * 0,0", "1 / N * (3 - 3),0", "N * 0 + 5,5", "6 / 3,2", "6 / 2.0,3", "1.5 / 0.5,3", "3 * 1.0,3",
            "2 ** 3,8", "2 ** 64,0", "7 / 2,", "5 / 0,", "N * 1,", "0 * N,", "N * 0.0,", "N * (5 - 5.0),", "N * (0.5 * 0),", "0.5 * 0,0.0", "0.5 - 0.50,", "5 * 0.00,", "0 / 5.0,", "0 / 5,0", "2.50 * 100,250", "4 * 0.25,1",
            "2.50 * 1,2.5", "(4 * 2.50) ** 2,100", "- (3 - 3),", "- 2,", "ZERO + 2,",
            "2.0 ** 3,", "N * ZERO,", "1 / 2 * 4,"})
    void constantsThatGnuCobolFolds(String expression, String expected) {
        Compute c = (Compute) new FrontEnd().parse(program("COMPUTE N = " + expression + ".")).paragraphs().get(0)
                .statements().get(0);
        BigDecimal folded = ConstantFolding.literal(c.expr());
        if (expected == null) {
            assertThat(folded).isNull();
        } else {
            assertThat(folded).isEqualTo(new BigDecimal(expected)); // the decimals count too
        }
    }
}
