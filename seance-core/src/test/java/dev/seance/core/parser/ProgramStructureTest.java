package dev.seance.core.parser;

import static dev.seance.core.parser.ParserTestSupport.PROC_FIRST_LINE;
import static dev.seance.core.parser.ParserTestSupport.error;
import static dev.seance.core.parser.ParserTestSupport.parse;
import static dev.seance.core.parser.ParserTestSupport.proc;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import dev.seance.core.ParseException;
import dev.seance.core.Seance;
import dev.seance.core.ast.AstEquality;
import dev.seance.core.ast.Exit;
import dev.seance.core.ast.Program;
import dev.seance.core.print.CobolPrinter;
import dev.seance.core.semantic.Validator;

/** EXIT paragraphs and END PROGRAM (probes S11 to S11h). */
class ProgramStructureTest {

    private static final int P = PROC_FIRST_LINE;

    // ------------------------------------------------------------------ EXIT

    @ParameterizedTest
    @ValueSource(strings = {"E. EXIT.", "E. EXIT .", "E. . EXIT. . .", "e. exit.", "E. EXIT, ."})
    void aParagraphMayConsistOfExit(String paragraph) {
        Program p = new Validator().validate(parse(proc("PERFORM E.", paragraph, "F.")));
        assertThat(p.paragraphs().get(0).statements()).singleElement().isInstanceOf(Exit.class);
        String printed = new CobolPrinter().print(p);
        assertThat(printed).contains("       E.\n           EXIT.\n");
        assertThat(AstEquality.equal(parse(printed), p)).isTrue();
        assertThat(AstEquality.equal(parse(proc("PERFORM E.", "E. CONTINUE.", "F.")), p)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"EXIT.", "DISPLAY 'A' EXIT.", "E. EXIT. EXIT.", "E. EXIT. PERFORM F 2 TIMES.", "E. EXIT DISPLAY 'A'.",
            "IF 1 = 2 EXIT ELSE EXIT END-IF.", "EVALUATE 1 WHEN 2 EXIT DISPLAY 'A' WHEN OTHER EXIT END-EVALUATE.",
            "EVALUATE 1 WHEN 2 IF 1 = 2 EXIT END-IF WHEN 3 EXIT.", "PERFORM 2 TIMES EXIT END-PERFORM."})
    void exitMayStandAnywhere(String code) {
        Program p = new Validator().validate(parse(proc(code, "F.", "CONTINUE.")));
        String printed = new CobolPrinter().print(p);
        assertThat(AstEquality.equal(parse(printed), p)).as(printed).isTrue();
    }

    @Test
    void whatFollowsExitMustBeAStatement() {
        error(proc("E.", "EXIT F."), ParseException.class, P + 1, 13);
        error(proc("E.", "EXIT CYCLE."), ParseException.class, P + 1, 13);
        error(proc("E.", "EXIT RETURNING 1."), ParseException.class, P + 1, 13);
    }

    // ------------------------------------------------------------------ END PROGRAM

    @ParameterizedTest
    @ValueSource(strings = {"END PROGRAM T.", "end program T.", "END PROGRAM 'T'.", "END PROGRAM \"T\".", "END PROGRAM T",
            "END PROGRAM T. .", "END PROGRAM T. *> the end"})
    void endProgramLeavesNoTrace(String end) {
        Program p = parse(proc("DISPLAY 'A'.", "P1.", "DISPLAY 'B'."));
        assertThat(AstEquality.equal(parse(proc("DISPLAY 'A'.", "P1.", "DISPLAY 'B'.", end)), p)).isTrue();
        assertThat(AstEquality.equal(parse(proc("DISPLAY 'A'.", "P1.", "DISPLAY 'B'.", end, "", "*> MORE")), p)).isTrue();
        assertThat(parse(proc(end)).paragraphs()).isEmpty();
        assertThat(parse(proc("P1.", end)).paragraphs()).hasSize(1);
        assertThat(parse(proc("DISPLAY 'A'. " + end)).leadingStatements()).hasSize(1);
    }

    @Test
    void itMayStandInFreeFormatAndOverSeveralLines() {
        assertThat(parse(proc("DISPLAY 'A'.", ">>SOURCE FREE") + "END\n PROGRAM\nT\n.\n").leadingStatements()).hasSize(1);
    }

    @Test
    void theNameIsComparedWithItsCase() {
        assertThat(error(proc("END PROGRAM U."), ParseException.class, P, 20).getMessage())
                .isEqualTo("END PROGRAM U does not match PROGRAM-ID T");
        assertThat(error(proc("END PROGRAM t."), ParseException.class, P, 20).getMessage()).contains("upper and lower case");
        error(proc("END PROGRAM 't'."), ParseException.class, P, 20);
        String mixed = proc("CONTINUE.").replace("PROGRAM-ID. T.", "PROGRAM-ID. My-Prog.");
        assertThat(parse(mixed + "       END PROGRAM My-Prog.\n").programId()).isEqualTo("MY-PROG");
        error(mixed + "       END PROGRAM MY-PROG.\n", ParseException.class, P + 1, 20);
    }

    @ParameterizedTest
    @ValueSource(strings = {"DISPLAY 'A'", "IF 1 = 1 DISPLAY 'A'", "IF 1 = 1 DISPLAY 'A' ELSE DISPLAY 'B'",
            "PERFORM 2 TIMES DISPLAY 'A' END-PERFORM", "PERFORM 2 TIMES DISPLAY 'A'", "EVALUATE 1 WHEN 1 DISPLAY 'A'",
            "EVALUATE 1 WHEN 1", "ADD 1 TO A ON SIZE ERROR DISPLAY 'A'", "IF 1 = 1 NEXT SENTENCE", "P1. EXIT"})
    void itDoesNotEndAnOpenSentence(String open) {
        assertThat(error(proc(open, "END PROGRAM T."), ParseException.class, P + 1, 8).getMessage())
                .doesNotContain("Unknown statement");
    }

    @Test
    void malformedEnds() {
        error(proc("END PROGRAM."), ParseException.class, P, 19);
        error(proc("END PROGRAM"), ParseException.class, P, 19);
        error(proc("END PROGRAM 5."), ParseException.class, P, 20);
        error(proc("END PROGRAM MOVE."), ParseException.class, P, 20);
        error(proc("END PROGRAM T U."), ParseException.class, P, 22);
        error(proc("END T."), ParseException.class, P, 8);
        error(proc("END."), ParseException.class, P, 8);
        error(proc("END FUNCTION T."), ParseException.class, P, 8);
    }

    @ParameterizedTest
    @ValueSource(strings = {"DISPLAY 'X'.", "P2.", "EXIT.", "END PROGRAM T.", "5", "'A'"})
    void nothingButAnotherProgramMayFollow(String text) {
        error(proc("END PROGRAM T.", text), ParseException.class, P + 1, 8);
    }

    @Test
    void theTranslationIsTheSame() {
        String source = proc("DISPLAY 'A'.");
        assertThat(Seance.translate(source + "       END PROGRAM T.\n").javaSource())
                .isEqualTo(Seance.translate(source).javaSource());
        assertThat(Seance.translate(proc("P1.", "END PROGRAM T.", "")).warnings()).isEqualTo(List.of());
    }
}
