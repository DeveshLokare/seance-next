package dev.seance.core.parser;

import static dev.seance.core.parser.ParserTestSupport.PROC_FIRST_LINE;
import static dev.seance.core.parser.ParserTestSupport.error;
import static dev.seance.core.parser.ParserTestSupport.proc;
import static dev.seance.core.parser.ParserTestSupport.single;
import static dev.seance.core.parser.ParserTestSupport.statements;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.Display;
import dev.seance.core.ast.Evaluate;
import dev.seance.core.ast.EvaluateSubject;
import dev.seance.core.ast.If;
import dev.seance.core.ast.NextSentence;
import dev.seance.core.ast.Sentence;
import dev.seance.core.ast.Statement;
import dev.seance.core.ast.WhenBranch;
import dev.seance.core.ast.WhenObject;

class EvaluateParserTest {

    private static final int P = PROC_FIRST_LINE;

    private static WhenObject object(String subject, String object) {
        Evaluate e = (Evaluate) single("EVALUATE " + subject + " WHEN " + object, "CONTINUE END-EVALUATE.");
        return e.branches().get(0).phrases().get(0).objects().get(0);
    }

    @Test
    void subjectsStackedPhrasesAndOther() {
        Evaluate e = (Evaluate) single(
                "EVALUATE A + 1 ALSO TRUE ALSO B > 2",
                "    WHEN 1 THRU 5 ALSO ANY ALSO TRUE",
                "    WHEN NOT 7 ALSO A = 1 OR 2 ALSO FALSE",
                "        DISPLAY 'A' DISPLAY 'B'",
                "    WHEN OTHER DISPLAY 'C'",
                "END-EVALUATE.");
        assertThat(e.subjects()).hasExactlyElementsOfTypes(EvaluateSubject.Of.class, EvaluateSubject.Truth.class,
                EvaluateSubject.Test.class);
        assertThat(e.statementText()).isEqualTo("EVALUATE A + 1 ALSO TRUE ALSO B > 2");
        assertThat(e.branches()).extracting(b -> b.phrases().size()).containsExactly(2, 0);
        assertThat(e.branches()).extracting(WhenBranch::isOther).containsExactly(false, true);
        assertThat(e.branches()).extracting(b -> b.statements().size()).containsExactly(2, 1);
        assertThat(e.branches().get(0).phrases().get(1).text()).isEqualTo("WHEN NOT 7 ALSO A = 1 OR 2 ALSO FALSE");
        assertThat(e.branches().get(1).line()).isEqualTo(P + 4);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "A     | 1              | Range",
            "A     | NOT B + 1 THRU 9 | Range",
            "A     | ZERO           | Range",
            "A     | NOT ZERO       | Range",
            "A     | > 10           | Partial",
            "A     | NOT = 1 AND 2  | Partial",
            "A     | IS POSITIVE    | Partial",
            "A     | NOT NEGATIVE   | Partial",
            "A     | ANY            | Any",
            "TRUE  | A = 1          | Test",
            "FALSE | NOT A = 1      | Test",
            "TRUE  | FALSE          | Truth",
            "A = 1 | TRUE           | Truth"})
    void kindsOfObjects(String subject, String object, String kind) {
        assertThat(object(subject, object).getClass().getSimpleName()).isEqualTo(kind);
    }

    @Test
    void theEndOfAnEnclosingBlockEndsAnEvaluate() {
        If i = (If) single("IF A = 1 EVALUATE B WHEN 1 DISPLAY 'X' ELSE DISPLAY 'Y' END-IF.");
        assertThat(i.thenBranch()).hasExactlyElementsOfTypes(Evaluate.class);
        assertThat(i.elseBranch()).hasSize(1);
        assertThat(statements("EVALUATE A WHEN 1 IF B = 1 DISPLAY 'X' WHEN 2 DISPLAY 'Y'.", "DISPLAY 'Z'."))
                .hasExactlyElementsOfTypes(Evaluate.class, Display.class);
        assertThat(statements("PERFORM 2 TIMES EVALUATE A WHEN 1 DISPLAY 'X' END-PERFORM.")).hasSize(1);
    }

    @Test
    void onlyTheLastWhenMayBeEmpty() {
        Evaluate e = (Evaluate) single("EVALUATE A WHEN 1 DISPLAY 'X' WHEN 2 WHEN 3 END-EVALUATE.");
        assertThat(e.branches()).extracting(b -> b.statements().size()).containsExactly(1, 0);
        assertThat(((Evaluate) single("EVALUATE A WHEN 1 DISPLAY 'X' WHEN OTHER.")).branches()).hasSize(2);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "EVALUATE A END-EVALUATE.                       | END",
            "EVALUATE A WHEN OTHER CONTINUE.                | WHEN",
            "EVALUATE A WHEN 1 WHEN OTHER CONTINUE.         | WHEN OTHER",
            "EVALUATE A WHEN 1 CONTINUE WHEN OTHER CONTINUE WHEN 2. | WHEN 2",
            "EVALUATE A ALSO B WHEN 1 CONTINUE.             | WHEN",
            "EVALUATE A WHEN 1 ALSO 2 CONTINUE.             | WHEN",
            "EVALUATE A WHEN TRUE CONTINUE.                 | TRUE",
            "EVALUATE A WHEN A > 1 CONTINUE.                | > 1",
            "EVALUATE A WHEN 1 OR 2 CONTINUE.               | OR",
            "EVALUATE A WHEN > 1 THRU 3 CONTINUE.           | THRU",
            "EVALUATE A WHEN POSITIVE AND < 3 CONTINUE.     | < 3",
            "EVALUATE A WHEN IS ZERO AND B = 2 CONTINUE.    | AND",
            "EVALUATE TRUE WHEN 5 CONTINUE.                 | CONT",
            "EVALUATE TRUE WHEN > 5 CONTINUE.               | > 5",
            "EVALUATE A > 1 WHEN B = 2 CONTINUE.            | B",
            "WHEN 1 CONTINUE.                               | WHEN",
            "DISPLAY 'X' END-EVALUATE.                      | END",
            "IF A = 1 EVALUATE B WHEN 1 END-IF.             | END-IF",
            "EVALUATE A WHEN 1 PERFORM 2 TIMES CONTINUE WHEN 2. | WHEN 2"})
    void malformed(String line, String at) {
        error(proc(line), ParseException.class, P, 8 + line.indexOf(at));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "EVALUATE TRUE WHEN A = 1 THRU 3 CONTINUE.      | THRU",
            "EVALUATE A WHEN = (1 OR > 2) CONTINUE.         | > 2",
            "EVALUATE A WHEN 1 EVALUATE B WHEN 2 END-EVALUATE WHEN 3. | WHEN 1",
            "EVALUATE A WHEN 1 IF A = 1 EVALUATE B WHEN 2 END-EVALUATE WHEN 3. | WHEN 1"})
    void unsupported(String line, String at) {
        error(proc(line), UnsupportedFeatureException.class, P, 8 + line.indexOf(at));
    }

    @Test
    void anEmptyWhenAtTheEndOfAWhenIsFineBeforeAPeriodOrAnotherStatement() {
        assertThat(statements("EVALUATE A WHEN 1 EVALUATE B WHEN 2 END-EVALUATE.")).hasSize(1);
        assertThat(statements("EVALUATE A WHEN 1 EVALUATE B WHEN 2 END-EVALUATE CONTINUE WHEN 3.")).hasSize(1);
        assertThat(statements("EVALUATE A WHEN 1 IF A = 1 EVALUATE B WHEN 2 END-EVALUATE END-IF", "WHEN 3."))
                .hasSize(1);
    }

    /** Probe S5p. */
    @Test
    void anEmptyWhenOtherDirectlyBeforeTheEndOfTheOuterEvaluateIsUnsupported() {
        String inner = "EVALUATE B WHEN 2 CONTINUE WHEN OTHER END-EVALUATE";
        error(proc("EVALUATE A WHEN 1", inner, "END-EVALUATE."), UnsupportedFeatureException.class, P, 19);
        error(proc("EVALUATE A WHEN 1", inner, "EXIT END-EVALUATE."), UnsupportedFeatureException.class, P, 19);
        error(proc("EVALUATE A WHEN 1", "IF A = 1", inner, "END-EVALUATE."), UnsupportedFeatureException.class, P, 19);
        error(proc("EVALUATE A WHEN 1", "ADD 1 TO A ON SIZE ERROR", inner, "END-EVALUATE."),
                UnsupportedFeatureException.class, P, 19);
    }

    /** Probe S5p. */
    @Test
    void anEmptyWhenOtherAtTheEndOfAWhenIsFineBeforeTheNextWhen() {
        assertThat(statements("EVALUATE A WHEN 1", "EVALUATE B WHEN 2 CONTINUE WHEN OTHER END-EVALUATE",
                "WHEN 3 CONTINUE END-EVALUATE.")).hasSize(1);
        assertThat(statements("EVALUATE A WHEN 1", "EVALUATE B WHEN 2 CONTINUE WHEN OTHER END-EVALUATE",
                "CONTINUE END-EVALUATE.")).hasSize(1);
        assertThat(statements("EVALUATE A WHEN 1", "EVALUATE B WHEN 2 CONTINUE WHEN OTHER END-EVALUATE.")).hasSize(1);
    }

    @Test
    void onlyASentenceWithNextSentenceIsKeptTogether() {
        List<Statement> s = statements("DISPLAY 'A' DISPLAY 'B'.", "IF A = 1 NEXT SENTENCE END-IF DISPLAY 'C'.",
                "DISPLAY 'D'.");
        assertThat(s).hasExactlyElementsOfTypes(Display.class, Display.class, Sentence.class, Display.class);
        Sentence sentence = (Sentence) s.get(2);
        assertThat(sentence.statements()).hasExactlyElementsOfTypes(If.class, Display.class);
        assertThat(((If) sentence.statements().get(0)).thenBranch()).hasExactlyElementsOfTypes(NextSentence.class);
    }
}
