package dev.seance.core.parser;

import static dev.seance.core.parser.ParserTestSupport.PROC_FIRST_LINE;
import static dev.seance.core.parser.ParserTestSupport.error;
import static dev.seance.core.parser.ParserTestSupport.parse;
import static dev.seance.core.parser.ParserTestSupport.proc;
import static dev.seance.core.parser.ParserTestSupport.single;
import static dev.seance.core.parser.ParserTestSupport.statements;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.Arithmetic;
import dev.seance.core.ast.AstEquality;
import dev.seance.core.ast.Compute;
import dev.seance.core.ast.Display;
import dev.seance.core.ast.DivideByGiving;
import dev.seance.core.ast.DivideIntoGiving;
import dev.seance.core.ast.If;
import dev.seance.core.ast.Perform;
import dev.seance.core.ast.Program;
import dev.seance.core.ast.SizeErrorPhrase;
import dev.seance.core.ast.Statement;
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.print.CobolPrinter;

/** The size-error phrases, END- words and REMAINDER; which statement they belong to is shown by probe S1b. */
class SizeErrorParserTest {

    private static final int P = PROC_FIRST_LINE;

    /** {@code ADD(on: ..., not: ...)} for arithmetic, the text of a DISPLAY, or the class name. */
    private static String shape(Statement s) {
        return switch (s) {
            case Display d -> ((StringLiteral) d.operands().get(0)).value();
            case Arithmetic a -> a.statementText().split(" ")[0] + a.sizeError().map(SizeErrorParserTest::shape).orElse("");
            case If i -> "IF" + shape(i.thenBranch());
            case Perform p -> "PERFORM" + shape(p.inlineBody());
            default -> s.getClass().getSimpleName();
        };
    }

    private static String shape(SizeErrorPhrase p) {
        return "(on: " + shape(p.onError()) + ", not: " + shape(p.notOnError()) + ")";
    }

    private static String shape(List<Statement> statements) {
        return statements.stream().map(SizeErrorParserTest::shape).toList().toString();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADD 1 TO A", "ADD 1 B GIVING A", "SUBTRACT 1 FROM A", "SUBTRACT 1 FROM B GIVING A",
            "MULTIPLY 2 BY A", "MULTIPLY 2 BY B GIVING A", "DIVIDE 2 INTO A", "DIVIDE 2 INTO B GIVING A",
            "DIVIDE B BY 2 GIVING A", "DIVIDE 2 INTO B GIVING A REMAINDER C", "DIVIDE B BY 2 GIVING A ROUNDED REMAINDER C",
            "COMPUTE A = B + 1", "COMPUTE A ROUNDED = B / 2"})
    void everyFormTakesPhrasesAndItsEndWord(String statement) {
        String verb = statement.substring(0, statement.indexOf(' '));
        String on = " ON SIZE ERROR DISPLAY 'S'";
        String not = " NOT ON SIZE ERROR DISPLAY 'N'";
        String end = " END-" + verb;
        for (String terminator : List.of("", end)) {
            assertThat(shape(statements(statement, terminator + " DISPLAY 'Z'."))).isEqualTo("[" + verb + ", Z]");
        }
        assertThat(shape(single(statement, on + "."))).isEqualTo(verb + "(on: [S], not: [])");
        assertThat(shape(single(statement, not, end + "."))).isEqualTo(verb + "(on: [], not: [N])");
        assertThat(shape(single(statement, on, not, end + "."))).isEqualTo(verb + "(on: [S], not: [N])");
        assertThat(shape(single(statement, not, on + "."))).isEqualTo(verb + "(on: [S], not: [N])");
        assertThat(shape(single(statement, on.replace("ON ", ""), not.replace("ON ", "") + ".")))
                .isEqualTo(verb + "(on: [S], not: [N])");
        assertThat(single(statement, on, not, end + ".").statementText()).isEqualTo(statement);
    }

    @Test
    void notAfterAnExpressionStartsThePhrase() {
        Compute c = (Compute) single("COMPUTE A = B * (C + 1) NOT ON SIZE ERROR DISPLAY 'N'.");
        assertThat(shape(c)).isEqualTo("COMPUTE(on: [], not: [N])");
        assertThat(c.statementText()).isEqualTo("COMPUTE A = B * ( C + 1 )");
    }

    @Test
    void theInnermostOpenStatementTakesThePhrase() {
        assertThat(shape(statements("ADD 1 TO A ON SIZE ERROR ADD 1 TO B", "NOT ON SIZE ERROR DISPLAY 'N' END-ADD",
                "DISPLAY 'Z' END-ADD."))).isEqualTo("[ADD(on: [ADD(on: [], not: [N]), Z], not: [])]");
        assertThat(shape(statements("ADD 1 TO A ON SIZE ERROR ADD 1 TO B END-ADD", "NOT ON SIZE ERROR DISPLAY 'N'."))).isEqualTo(
                "[ADD(on: [ADD], not: [N])]");
        // The inner statement has both, so the third phrase is for the outer one.
        assertThat(shape(statements("ADD 1 TO A ON SIZE ERROR ADD 1 TO B ON SIZE ERROR DISPLAY 'S'",
                "NOT ON SIZE ERROR DISPLAY 'N' NOT ON SIZE ERROR DISPLAY 'O'."))).isEqualTo(
                "[ADD(on: [ADD(on: [S], not: [N])], not: [O])]");
    }

    @Test
    void anEndWordClosesTheStatementsAndBlocksInside() {
        assertThat(shape(statements("ADD 1 TO A ON SIZE ERROR", "SUBTRACT 1 FROM B ON SIZE ERROR IF A = 1 DISPLAY 'S'",
                "END-ADD DISPLAY 'Z'."))).isEqualTo("[ADD(on: [SUBTRACT(on: [IF[S]], not: [])], not: []), Z]");
        assertThat(shape(statements("ADD 1 TO A ON SIZE ERROR IF A = 1 DISPLAY 'S'", "NOT SIZE ERROR DISPLAY 'N'.")))
                .isEqualTo("[ADD(on: [IF[S]], not: [N])]");
    }

    @Test
    void theBlockAroundItClosesIt() {
        assertThat(shape(statements("IF A = 1 ADD 1 TO A ON SIZE ERROR DISPLAY 'S'", "ELSE DISPLAY 'E' END-IF DISPLAY 'Z'.")))
                .isEqualTo("[IF[ADD(on: [S], not: [])], Z]");
        assertThat(shape(statements("PERFORM 2 TIMES ADD 1 TO A SIZE ERROR DISPLAY 'S'", "END-PERFORM DISPLAY 'Z'.")))
                .isEqualTo("[PERFORM[ADD(on: [S], not: [])], Z]");
        assertThat(shape(statements("EVALUATE A WHEN 1 ADD 1 TO A SIZE ERROR DISPLAY 'S'", "WHEN 2 DISPLAY 'T'",
                "END-EVALUATE DISPLAY 'Z'."))).isEqualTo("[Evaluate, Z]");
    }

    @Test
    void remainder() {
        DivideByGiving by = (DivideByGiving) single("DIVIDE A BY B GIVING C ROUNDED REMAINDER D.");
        assertThat(by.giving().rounded()).isTrue();
        assertThat(by.remainder().orElseThrow().name()).isEqualTo("D");
        DivideIntoGiving into = (DivideIntoGiving) single("DIVIDE A INTO B GIVING C REMAINDER D.");
        assertThat(into.remainder().orElseThrow().name()).isEqualTo("D");
        error(proc("DIVIDE A INTO B REMAINDER C."), ParseException.class, P, 24);
        error(proc("DIVIDE A BY B REMAINDER C."), ParseException.class, P, 22);
        error(proc("DIVIDE A BY B GIVING C REMAINDER 5."), ParseException.class, P, 41);
        error(proc("DIVIDE A BY B GIVING C REMAINDER D E."), ParseException.class, P, 43);
        error(proc("DIVIDE A BY B GIVING C REMAINDER D ROUNDED."), UnsupportedFeatureException.class, P, 43);
    }

    @Test
    void malformedPhrases() {
        error(proc("ADD 1 TO A ON SIZE ERROR DISPLAY 'S'", "ON SIZE ERROR DISPLAY 'T'."), ParseException.class, P + 1, 8);
        error(proc("ADD 1 TO A NOT SIZE ERROR DISPLAY 'S'", "NOT ON SIZE ERROR CONTINUE."), ParseException.class, P + 1, 8);
        error(proc("ADD 1 TO A ON SIZE ERROR."), ParseException.class, P, 32);
        error(proc("ADD 1 TO A ON SIZE ERROR", "NOT ON SIZE ERROR CONTINUE."), ParseException.class, P + 1, 8);
        error(proc("ADD 1 TO A ON SIZE ERROR CONTINUE", "NOT ON SIZE ERROR END-ADD."), ParseException.class, P + 1, 26);
        error(proc("ADD 1 TO A ON SIZE DISPLAY 'S'."), ParseException.class, P, 19);
        error(proc("ADD 1 TO A NOT ERROR DISPLAY 'S'."), ParseException.class, P, 19);
        error(proc("ADD 1 TO A END-SUBTRACT."), ParseException.class, P, 19);
        error(proc("ADD 1 TO A END-ADD END-ADD."), ParseException.class, P, 27);
        error(proc("MOVE 1 TO A ON SIZE ERROR CONTINUE."), ParseException.class, P, 20);
        error(proc("IF A = 1 ADD 1 TO A END-IF", "NOT ON SIZE ERROR CONTINUE."), ParseException.class, P + 1, 8);
        error(proc("ADD 1 TO A ON SIZE ERROR", "PERFORM 2 TIMES DISPLAY 'S' END-ADD."), ParseException.class, P + 1, 36);
        assertThat(error(proc("ADD 1 TO A END-SUBTRACT.")).getMessage()).contains("without a matching SUBTRACT");
    }

    @Test
    void anEmptyWhenAtTheEndOfAnOpenPhraseIsRejected() {
        String[] inner = {"ADD 1 TO A ON SIZE ERROR", "EVALUATE B WHEN 1 CONTINUE WHEN 2 END-EVALUATE"};
        // S1h: without END-ADD, the next WHEN or END-EVALUATE follows directly.
        error(proc("EVALUATE A WHEN 1", inner[0], inner[1], "WHEN 2 CONTINUE END-EVALUATE."), UnsupportedFeatureException.class, P, 19);
        error(proc("EVALUATE A WHEN 1", inner[0], inner[1], "END-EVALUATE."), UnsupportedFeatureException.class, P, 19);
        assertThat(statements("EVALUATE A WHEN 1", inner[0], inner[1], "END-ADD WHEN 2 CONTINUE END-EVALUATE.")).hasSize(1);
        assertThat(statements(inner[0], inner[1] + ".")).hasSize(1);
        // cobc wants END-EVALUATE or a period behind the empty WHEN.
        error(proc("ADD 1 TO A ON SIZE ERROR EVALUATE B WHEN 1", "CONTINUE WHEN 2 END-ADD."), ParseException.class, P + 1, 24);
    }

    @Test
    void anAbbreviatedConditionEndsInFrontOfThePhrase() {
        for (String phrase : List.of("NOT ON SIZE ERROR", "NOT SIZE ERROR")) {
            Arithmetic add = (Arithmetic) statements("ADD 1 TO A ON SIZE ERROR", "PERFORM P UNTIL A = 1 OR 2",
                    phrase + " DISPLAY 'N' END-ADD.", "P. CONTINUE.").get(0);
            assertThat(add.sizeError().orElseThrow().onError()).hasSize(1);
            assertThat(add.sizeError().orElseThrow().notOnError()).hasSize(1);
        }
    }

    @Test
    void deepNestingEndsWithAMessage() {
        List<String> lines = new ArrayList<>();
        for (int k = 0; k < 101; k++) {
            lines.add("ADD 1 TO A ON SIZE ERROR");
        }
        lines.add("CONTINUE.");
        assertThat(error(proc(lines.toArray(String[]::new)), ParseException.class, P + 100, 19).getMessage())
                .contains("nested more than 100 levels");
        lines.remove(0);
        assertThat(statements(lines.toArray(String[]::new))).hasSize(1);
    }

    @Test
    void aPhraseSurvivesPrinting() {
        // The inner ADD needs its END-ADD, or it would take the rest of the outer one.
        Program p = parse(proc("ADD 1 TO A ON SIZE ERROR DISPLAY 'S' ADD 1 TO B END-ADD",
                "NOT ON SIZE ERROR DIVIDE A BY 2 GIVING B REMAINDER C END-ADD",
                "SUBTRACT 1 FROM A", "ADD 1 TO A NOT ON SIZE ERROR ADD 1 TO B END-ADD END-ADD", "DISPLAY 'Z'."));
        String printed = new CobolPrinter().print(p);
        assertThat(AstEquality.equal(parse(printed), p)).as(printed).isTrue();
        assertThat(printed).contains("""
                           ADD 1 TO A
                              ON SIZE ERROR
                                 DISPLAY 'S'
                                 ADD 1 TO B
                                 END-ADD
                              NOT ON SIZE ERROR
                                 DIVIDE A BY 2 GIVING B REMAINDER C
                                 END-DIVIDE
                           END-ADD
                           SUBTRACT 1 FROM A
                """);
    }

    @Test
    void equalityLooksAtPhrasesAndRemainder() {
        List<String> different = List.of("DIVIDE A BY B GIVING C.", "DIVIDE A BY B GIVING C REMAINDER D.",
                "DIVIDE A BY B GIVING C REMAINDER C.", "DIVIDE A BY B GIVING C ON SIZE ERROR DISPLAY 'S'.",
                "DIVIDE A BY B GIVING C NOT SIZE ERROR DISPLAY 'S'.", "DIVIDE A BY B GIVING C ON SIZE ERROR DISPLAY 'T'.");
        for (String a : different) {
            for (String b : different) {
                assertThat(AstEquality.equal(single(a), single(b))).as("%s / %s", a, b).isEqualTo(a.equals(b));
            }
        }
        assertThat(AstEquality.equal(single("ADD 1 TO A END-ADD."), single("ADD 1 TO A."))).isTrue();
    }
}
