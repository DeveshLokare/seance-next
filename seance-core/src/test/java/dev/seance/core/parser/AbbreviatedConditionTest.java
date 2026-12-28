package dev.seance.core.parser;

import static dev.seance.core.parser.ParserTestSupport.PROC_FIRST_LINE;
import static dev.seance.core.parser.ParserTestSupport.error;
import static dev.seance.core.parser.ParserTestSupport.parse;
import static dev.seance.core.parser.ParserTestSupport.proc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.AstEquality;
import dev.seance.core.ast.Program;
import dev.seance.core.gen.AbbreviatedConditions;

/** The rules are those of probes S6 to S6h and S16. */
class AbbreviatedConditionTest {

    private static Program program(String condition) {
        StringBuilder sb = new StringBuilder("       IDENTIFICATION DIVISION.\n       PROGRAM-ID. T.\n"
                + "       DATA DIVISION.\n       WORKING-STORAGE SECTION.\n");
        AbbreviatedConditions.DATA.forEach(d -> sb.append("       ").append(d).append('\n'));
        sb.append("       PROCEDURE DIVISION.\n           IF\n");
        for (String word : condition.split(" (?=AND |OR )")) {
            sb.append("             ").append(word).append('\n');
        }
        return parse(sb.append("               CONTINUE.\n").toString());
    }

    private static void assertSame(String abbreviated, String full) {
        assertThat(AstEquality.equal(program(abbreviated), program(full))).as("%s  =  %s", abbreviated, full).isTrue();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "A = 1 OR 2                       | A = 1 OR A = 2",
            "A > 1 AND < 4 OR = 0             | A > 1 AND A < 4 OR A = 0",
            "A NOT = 1 AND 2                  | A NOT = 1 AND A NOT = 2",
            "A NOT = 1 AND NOT 2              | A NOT = 1 AND A = 2",
            "A > 1 AND NOT > 3 AND 0          | A > 1 AND A <= 3 AND A <= 0",
            "NOT A = 1 OR 2                   | (NOT A = 1) OR A = 2",
            "A = 1 OR B = 2 AND 3             | A = 1 OR (B = 2 AND B = 3)",
            "A = 3 OR B AND 2                 | A = 3 OR (A = B AND A = 2)",
            "A = 3 OR LOW-A OR 4              | A = 3 OR LOW-A OR A = 4",
            "A = 1 OR NOT LOW-A AND NOT 3     | A = 1 OR (NOT LOW-A AND A NOT = 3)",
            "A = 1 OR B POSITIVE AND 3        | A = 1 OR (B POSITIVE AND A = 3)",
            "A + 1 = 2 OR B * 2               | A + 1 = 2 OR A + 1 = B * 2",
            "A = 1 OR ZERO                    | A = 1 OR A = ZERO",
            "A = 1 OR (B + 1) * 2             | A = 1 OR A = (B + 1) * 2",
            "X = 'A' OR SPACES                | X = 'A' OR X = SPACES",
            "A GREATER THAN OR EQUAL TO 1     | A >= 1",
            "A NOT LESS OR EQUAL 1            | A > 1",
            "A > 1 OR EQUAL TO 0              | A > 1 OR A = 0",
            "A <> 1 AND NOT <> 2              | A NOT = 1 AND A = 2",
            "(A = 1 OR 2) AND (B = 1 OR 2)    | (A = 1 OR A = 2) AND (B = 1 OR B = 2)",
            "A = (1 OR 2)                     | (A = 1 OR A = 2)",
            "A NOT = (1 AND B)                | (A NOT = 1 AND A NOT = B)",
            "A <> (1 AND 2)                   | (A NOT = 1 AND A NOT = 2)",
            "A NOT <> (1)                     | A = 1",
            "A = (1 OR 2 AND 3 OR (B + 1) * 2) | (A = 1 OR (A = 2 AND A = 3) OR A = (B + 1) * 2)",
            "A = (1 OR 2) AND B = 2 OR 3      | (A = 1 OR A = 2) AND B = 2 OR B = 3",
            "B = 2 AND A = (1 OR 2)           | B = 2 AND (A = 1 OR A = 2)",
            "NOT A = (1 OR 2)                 | NOT (A = 1 OR A = 2)",
            "A > 0 AND NOT < (3 AND ZERO)     | A > 0 AND (A >= 3 AND A >= ZERO)",
            "A + 1 = (2 OR 3)                 | (A + 1 = 2 OR A + 1 = 3)",
            "X = (SPACES OR 'A')              | (X = SPACES OR X = 'A')",
            "(A = (1 OR 2)) OR LOW-A          | (A = 1 OR A = 2) OR LOW-A"})
    void isExpanded(String abbreviated, String full) {
        assertSame(abbreviated, full);
    }

    // Feature: coverage-and-syntax, Property 4: Abbreviations expand correctly
    @Property(tries = 1000)
    void everyAbbreviationMeansItsFullForm(@ForAll long seed) {
        AbbreviatedConditions.Pair pair = AbbreviatedConditions.random(new Random(seed));
        assertSame(pair.abbreviated(), pair.full());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "(A = 1) OR 2                     | 2 C",
            "(A = 1 OR 2) OR > 3              | > 3",
            "A = 1 OR (2 OR 3)                | 2 OR",
            "A = 1 OR (< 3 OR = 4)            | < 3",
            "A = (1 OR > 3)                   | > 3",
            "A NOT <> (1 AND 2)               | (1",
            "A > 0 AND NOT <> (1 AND 2)       | (1",
            "A > (1 AND < 4)                  | < 4",
            "A = (1 OR NOT 2)                 | NOT",
            "A = (1 OR (2 OR 3))              | (2",
            "A = (1 OR B = 2)                 | B =",
            "A = (B POSITIVE OR 2)            | B P",
            "A = (1 OR 2) OR 4                | 4 C",
            "A = (1 OR 2) OR > 4              | > 4",
            "A = 1 OR POSITIVE                | POS",
            "A = 1 OR IS 2                    | IS",
            "A = 1 OR NOT IS = 2              | NOT",
            "A LESS THAN OR = 1               | LESS",
            "NOT ZERO = A                     | NOT",
            "A = 1 OR NOT ZERO                | NOT"})
    void whatGnuCobolMisreadsIsUnsupported(String condition, String at) {
        String line = "IF " + condition + " CONTINUE.";
        error(proc(line), UnsupportedFeatureException.class, PROC_FIRST_LINE, 8 + line.indexOf(at));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "A POSITIVE AND < 3               | < 3",
            "A POSITIVE OR 3                  | 3 C",
            "A = 1 OR NOT NOT 2               | NOT 2",
            "A = 1 OR 2 3                     | 3 C",
            "A = (1 OR )                      | ) C",
            "A = (1 OR 2 3)                   | 3)",
            "A = (1 OR 2 CONTINUE             | CON"})
    void whatGnuCobolRejectsIsAnError(String condition, String at) {
        String line = "IF " + condition + " CONTINUE.";
        error(proc(line), ParseException.class, PROC_FIRST_LINE, 8 + line.indexOf(at));
    }

    @Test
    void aConditionNameIsNoValue() {
        assertThatThrownBy(() -> program("A = (1 OR LOW-A)")).isInstanceOf(UnsupportedFeatureException.class)
                .hasMessageContaining("values in the parentheses");
    }

    @Test
    void aListDoesNotRepeatALongSubjectWithoutBoundEither() {
        String[] lines = new String[60];
        java.util.Arrays.fill(lines, "  OR 1");
        lines[0] = "IF A" + " + A".repeat(12);
        lines[1] = " = (0";
        lines[59] = "  ) CONTINUE.";
        assertThat(error(proc(lines))).isInstanceOf(UnsupportedFeatureException.class)
                .hasMessageContaining("repeat so long a subject so often");
    }

    @Test
    void aLongSubjectIsNotRepeatedWithoutBound() {
        String subject = "A" + " + A".repeat(20);
        String[] lines = new String[60];
        java.util.Arrays.fill(lines, "  OR 1");
        lines[0] = "IF " + subject.substring(0, 41);
        lines[1] = subject.substring(41) + " = 0";
        lines[59] = "  CONTINUE.";
        assertThat(error(proc(lines))).isInstanceOf(UnsupportedFeatureException.class)
                .hasMessageContaining("repeat so long a subject so often");
    }
}
