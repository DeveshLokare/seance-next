package dev.seance.core.parser;

import static dev.seance.core.parser.ParserTestSupport.PROC_FIRST_LINE;
import static dev.seance.core.parser.ParserTestSupport.error;
import static dev.seance.core.parser.ParserTestSupport.parse;
import static dev.seance.core.parser.ParserTestSupport.proc;
import static dev.seance.core.parser.ParserTestSupport.statements;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.AstEquality;
import dev.seance.core.ast.Display;
import dev.seance.core.ast.Figurative;
import dev.seance.core.ast.FigurativeOperand;
import dev.seance.core.ast.Identifier;
import dev.seance.core.ast.If;
import dev.seance.core.ast.Initialize;
import dev.seance.core.ast.Initialize.Category;
import dev.seance.core.ast.NumberLiteral;
import dev.seance.core.ast.Program;
import dev.seance.core.ast.Statement;
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.print.CobolPrinter;

/** INITIALIZE; the forms that stay unsupported are in {@code UnsupportedConstructsTest}. */
class InitializeParserTest {

    private static final int P = PROC_FIRST_LINE;

    private static Initialize initialize(String... lines) {
        return (Initialize) statements(lines).get(0);
    }

    private static List<String> names(Initialize i) {
        return i.targets().stream().map(Identifier::name).toList();
    }

    @Test
    void theTargetsEndAtTheNextStatement() {
        List<Statement> s = statements("INITIALIZE A, B A", "DISPLAY A", "INITIALIZE C.");
        assertThat(s).hasSize(3);
        assertThat(names((Initialize) s.get(0))).containsExactly("A", "B", "A");
        assertThat(((Initialize) s.get(0)).replacing()).isEmpty();
        assertThat(s.get(0).statementText()).isEqualTo("INITIALIZE A B A");
        assertThat(s.get(1)).isInstanceOf(Display.class);
        assertThat(names((Initialize) s.get(2))).containsExactly("C");
    }

    @Test
    void replacingTakesCategoriesInAnyOrderAndEveryKindOfValue() {
        Initialize i = initialize("INITIALIZE A REPLACING ALPHANUMERIC DATA BY 'X'", "NUMERIC BY -1.5 DISPLAY A.");
        assertThat(i.replacing()).extracting(Initialize.Replacement::category)
                .containsExactly(Category.ALPHANUMERIC, Category.NUMERIC);
        assertThat(((StringLiteral) i.replacing().get(0).value()).value()).isEqualTo("X");
        assertThat(((NumberLiteral) i.replacing().get(1).value()).text()).isEqualTo("-1.5");
        i = initialize("INITIALIZE A REPLACING NUMERIC BY B,", "ALPHANUMERIC DATA BY ALL 'AB'.");
        assertThat(((Identifier) i.replacing().get(0).value()).name()).isEqualTo("B");
        assertThat(((FigurativeOperand) i.replacing().get(1).value()).kind()).isEqualTo(Figurative.ALL);
    }

    @Test
    void itStandsInsideBlocks() {
        If i = (If) statements("IF A = 1 INITIALIZE A REPLACING NUMERIC BY 2",
                "ELSE INITIALIZE B END-IF.").get(0);
        assertThat(names((Initialize) i.thenBranch().get(0))).containsExactly("A");
        assertThat(names((Initialize) i.elseBranch().get(0))).containsExactly("B");
    }

    @ParameterizedTest
    @ValueSource(strings = {"INITIALIZE A B A.", "INITIALIZE A REPLACING NUMERIC BY 7.",
            "INITIALIZE A REPLACING ALPHANUMERIC BY 'it''s' NUMERIC BY .5.",
            "INITIALIZE A REPLACING NUMERIC BY ALL '12'.", "INITIALIZE A REPLACING ALPHANUMERIC BY HIGH-VALUES."})
    void itSurvivesPrinting(String statement) {
        Program p = parse(proc(statement));
        String printed = new CobolPrinter().print(p);
        assertThat(AstEquality.equal(parse(printed), p)).as(printed).isTrue();
    }

    @Test
    void equalityLooksAtEveryPart() {
        Program p = parse(proc("INITIALIZE A REPLACING NUMERIC BY 7."));
        for (String other : List.of("INITIALIZE B REPLACING NUMERIC BY 7.", "INITIALIZE A.", "INITIALIZE A A.",
                "INITIALIZE A REPLACING NUMERIC BY 8.", "INITIALIZE A REPLACING ALPHANUMERIC BY 7.",
                "INITIALIZE A REPLACING NUMERIC BY 7 ALPHANUMERIC BY 7.")) {
            assertThat(AstEquality.equal(parse(proc(other)), p)).as(other).isFalse();
        }
    }

    @ParameterizedTest
    @CsvSource(quoteCharacter = '"', value = {
            "INITIALIZE.,18", "INITIALIZE 5.,19", "INITIALIZE ALL.,19", "INITIALIZE FILLER.,19", "INITIALIZE NUMERIC.,19",
            "INITIALIZE A AND B.,21", "INITIALIZE A END-INITIALIZE 5.,36",
            "INITIALIZE A REPLACING.,30", "INITIALIZE A REPLACING B BY 1.,31", "INITIALIZE A REPLACING DATA BY 1.,31",
            "INITIALIZE A REPLACING NUMERIC 7.,39", "INITIALIZE A REPLACING NUMERIC TO 7.,39",
            "INITIALIZE A REPLACING NUMERIC EDITED BY 7.,39", "INITIALIZE A REPLACING NUMERIC BY.,41",
            "INITIALIZE A REPLACING NUMERIC BY 3 + 4.,44", "INITIALIZE A REPLACING NUMERIC BY (7).,42",
            "INITIALIZE A REPLACING NUMERIC BY - 7.,42", "INITIALIZE A REPLACING NUMERIC BY 7 B.,44"})
    void malformedFormsAreErrors(String statement, int column) { // all of them are errors in GnuCOBOL too
        error(proc(statement), ParseException.class, P, column);
    }

    /** GnuCOBOL reserves these words too. */
    @ParameterizedTest
    @ValueSource(strings = {"NUMERIC", "ALPHANUMERIC", "ALPHABETIC", "NUMERIC-EDITED", "ALPHANUMERIC-EDITED",
            "NATIONAL-EDITED", "REPLACING", "DEFAULT", "END"})
    void itsWordsAreNoLongerNames(String word) {
        error(ParserTestSupport.data("01 " + word + " PIC 9."), ParseException.class, 5, 11);
    }

    /** Probes S7h and S7d. */
    @Test
    void oneThenMayStandInFrontOfReplacing() {
        assertThat(AstEquality.equal(parse(proc("INITIALIZE A B THEN REPLACING NUMERIC BY 7.")),
                parse(proc("INITIALIZE A B REPLACING NUMERIC BY 7.")))).isTrue();
        for (String line : List.of("INITIALIZE A THEN THEN REPLACING NUMERIC BY 7.", "INITIALIZE A THEN DISPLAY A.",
                "INITIALIZE A REPLACING NUMERIC BY 7 THEN REPLACING ALPHANUMERIC BY 'A'.")) {
            assertThat(error(proc(line))).as(line).isInstanceOf(UnsupportedFeatureException.class)
                    .hasMessageContaining("THEN");
        }
        assertThat(error(proc("INITIALIZE A REPLACING THEN NUMERIC BY 7."))).isInstanceOf(ParseException.class);
    }
}
