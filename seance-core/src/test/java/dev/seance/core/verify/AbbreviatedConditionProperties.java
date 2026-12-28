package dev.seance.core.verify;

import static org.assertj.core.api.Assertions.assertThat;

import dev.seance.core.CobcAvailability;
import dev.seance.core.TieredTries;
import dev.seance.core.gen.AbbreviatedConditions;
import java.util.Random;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Tag;

class AbbreviatedConditionProperties {

    private static final int CONDITIONS = 30;

    /** A program that shows the value of random abbreviated conditions for all values of A. */
    private static String program(Random r) {
        StringBuilder sb = new StringBuilder();
        line(sb, "IDENTIFICATION DIVISION.");
        line(sb, "PROGRAM-ID. ABBREVIATED.");
        line(sb, "DATA DIVISION.");
        line(sb, "WORKING-STORAGE SECTION.");
        AbbreviatedConditions.DATA.forEach(d -> line(sb, d));
        line(sb, "PROCEDURE DIVISION.");
        line(sb, "MAIN-PARA.");
        line(sb, "    PERFORM SHOW-ALL VARYING A FROM -3 BY 1 UNTIL A > 5");
        line(sb, "    STOP RUN.");
        line(sb, "SHOW-ALL.");
        for (int k = 1; k <= CONDITIONS; k++) {
            line(sb, "    IF");
            for (String term : AbbreviatedConditions.random(r).abbreviated().split(" (?=AND |OR (?!EQUAL))")) {
                line(sb, "        " + term);
            }
            line(sb, "        DISPLAY " + k + " ' ' WITH NO ADVANCING");
            line(sb, "    END-IF");
        }
        line(sb, "    DISPLAY 'A = ' A.");
        return sb.toString();
    }

    private static void line(StringBuilder sb, String code) {
        sb.append("       ").append(code).append('\n');
    }

    /** Feature: coverage-and-syntax, Property 4: Abbreviations expand correctly (compared with GnuCOBOL). */
    @Property
    @TieredTries(3)
    @Tag("cobc")
    @Tag("slow")
    void abbreviationsMatchGnuCobol(@ForAll long seed) {
        CobcAvailability.assumeCobc();
        String source = program(new Random(seed));
        VerificationReport report = new Verifier(VerifySupport.runtimeEntry(), Verifier.defaultCobc())
                .verify(source, VerifyOptions.defaults().withRuns(1).withSeed(1L));
        assertThat(report.verdict()).as("%s%n%s%n%s", report.message(), report.diagnostics().orElse(""), source)
                .isEqualTo(Verdict.PASSED);
    }
}
