package dev.seance.core.verify;

import static org.assertj.core.api.Assertions.assertThat;

import dev.seance.core.RepoPaths;
import dev.seance.core.parser.FrontEnd;
import dev.seance.core.semantic.Validator;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The alphanumeric literals that {@link SchemaBuilder} collects from conditions. */
class SchemaBuilderTest {

    private static final List<String> DATA = List.of(
            "       77 X PIC X.",
            "       77 Y PIC X(3).",
            "       77 Z PIC X(5).",
            "       77 I PIC 9(2).",
            "       77 J PIC 9(3).",
            "       77 K PIC 9(3).");

    /** A program with the items of {@link #DATA} and the given procedure lines (without the 7-column indent). */
    private static InputSchema schema(String... procedure) {
        List<String> lines = new ArrayList<>(List.of(
                "       IDENTIFICATION DIVISION.",
                "       PROGRAM-ID. LITS.",
                "       DATA DIVISION.",
                "       WORKING-STORAGE SECTION."));
        lines.addAll(DATA);
        lines.add("       PROCEDURE DIVISION.");
        for (String line : procedure) {
            lines.add("       " + line);
        }
        String source = String.join("\n", lines) + "\n";
        return new InputGenerator().schema(new Validator().validate(new FrontEnd().parse(source)));
    }

    @Test
    void anIfComparisonInEitherOperandOrder() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    ACCEPT X.",
                "    IF X = 'A' DISPLAY 'ONE' END-IF.",
                "    IF 'B' = X DISPLAY 'TWO' END-IF.",
                "    STOP RUN.");
        assertThat(s.literals()).containsExactly(Map.entry("X", List.of("A", "B")));
    }

    @Test
    void whenValuesAndRangeEndsAndAcceptsInBranches() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    EVALUATE X ALSO TRUE",
                "        WHEN 'A' THRU 'C' ALSO ANY ACCEPT Y",
                "        WHEN NOT 'D' ALSO Y = 'E' OR 'F'",
                "            IF X = 'G' NEXT SENTENCE END-IF",
                "            ACCEPT X",
                "        WHEN > 'H' ALSO FALSE CONTINUE",
                "        WHEN OTHER PERFORM 2 TIMES ACCEPT Y END-PERFORM",
                "    END-EVALUATE.",
                "    EVALUATE 7 WHEN 8 THRU 9 STOP RUN.");
        // TRUE against FALSE never matches, so 'H' decides nothing.
        assertThat(s.literalsFor("X")).containsExactly("A", "C", "D", "G");
        assertThat(s.literalsFor("Y")).containsExactly("E", "F");
        assertThat(s.constants()).extracting(c -> c.toPlainString()).containsExactlyInAnyOrder("7", "8", "9");
        assertThat(s.entries()).extracting(SchemaEntry::targetName).containsExactly("Y", "X", "Y");
        assertThat(s.entries()).extracting(SchemaEntry::repeatable).containsExactly(false, false, true);
    }

    @Test
    void notEqualAndTheWordedOperators() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    IF X NOT = 'A' DISPLAY 'ONE' END-IF.",
                "    IF X IS NOT EQUAL TO 'B' DISPLAY 'TWO' END-IF.",
                "    IF 'C' GREATER THAN X DISPLAY 'THREE' END-IF.",
                "    IF X <= 'D' DISPLAY 'FOUR' END-IF.",
                "    STOP RUN.");
        assertThat(s.literalsFor("X")).containsExactly("A", "B", "C", "D");
    }

    @Test
    void outOfLineAndInlinePerformUntil() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    PERFORM ASK UNTIL X = 'N' OR X = 'n'.",
                "    PERFORM UNTIL 'Q' = Y",
                "        ACCEPT Y",
                "    END-PERFORM.",
                "    STOP RUN.",
                "ASK.",
                "    ACCEPT X.");
        assertThat(s.literalsFor("X")).containsExactly("N", "n");
        assertThat(s.literalsFor("Y")).containsExactly("Q");
    }

    @Test
    void outOfLineAndInlinePerformVarying() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    PERFORM ASK VARYING I FROM 1 BY 1 UNTIL I > 5 OR X = 'S'.",
                "    PERFORM VARYING I FROM 1 BY 1 UNTIL Y NOT = 'GO'",
                "        ACCEPT Y",
                "    END-PERFORM.",
                "    STOP RUN.",
                "ASK.",
                "    ACCEPT X.");
        assertThat(s.literalsFor("X")).containsExactly("S");
        assertThat(s.literalsFor("Y")).containsExactly("GO");
    }

    @Test
    void nestedAndOrNotAndParentheses() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    IF NOT (X = 'A' AND (Y = 'BB' OR NOT 'C' < X))",
                "        DISPLAY 'ONE'",
                "    END-IF.",
                "    STOP RUN.");
        assertThat(s.literalsFor("X")).containsExactly("A", "C");
        assertThat(s.literalsFor("Y")).containsExactly("BB");
    }

    @Test
    void conditionsInsideIfBranchesAndInlineLoopsAreFound() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    IF I > 1",
                "        DISPLAY 'BIG'",
                "    ELSE",
                "        PERFORM 2 TIMES",
                "            IF Z = 'DEEP' DISPLAY 'D' END-IF",
                "        END-PERFORM",
                "    END-IF.",
                "    STOP RUN.");
        assertThat(s.literalsFor("Z")).containsExactly("DEEP");
    }

    @Test
    void literalsKeepTheirExactTextEvenWhenLongerThanTheField() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    IF Y = 'LONGER' OR Y = 'ab ' OR Y = 'AB' DISPLAY 'ONE' END-IF.",
                "    STOP RUN.");
        // The schema keeps the literal as written; the generator cuts it to the field length.
        assertThat(s.literalsFor("Y")).containsExactly("LONGER", "ab ", "AB");
    }

    @Test
    void anItemComparedWithSeveralLiteralsKeepsEachOnceInSourceOrder() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    IF Z = 'B' OR Z = 'A' DISPLAY 'ONE' END-IF.",
                "    IF Z = 'A' OR 'C' = Z DISPLAY 'TWO' END-IF.",
                "    STOP RUN.");
        assertThat(s.literalsFor("Z")).containsExactly("B", "A", "C");
    }

    @Test
    void atMostSixtyFourLiteralsPerItem() {
        List<String> procedure = new ArrayList<>(List.of("MAIN-PARA."));
        for (int i = 0; i < 70; i++) {
            procedure.add("    IF Y = 'L" + (10 + i) + "' DISPLAY 'HIT' END-IF.");
        }
        procedure.add("    IF X = 'Q' DISPLAY 'X' END-IF.");
        procedure.add("    STOP RUN.");
        InputSchema s = schema(procedure.toArray(String[]::new));
        assertThat(SchemaBuilder.MAX_LITERALS_PER_ITEM).isEqualTo(64);
        assertThat(s.literalsFor("Y")).hasSize(64).startsWith("L10", "L11").endsWith("L73");
        assertThat(s.literalsFor("X")).containsExactly("Q");
    }

    @Test
    void theTextJustOutsideARangeIsRecorded() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    EVALUATE X WHEN 'B' THRU 'D' CONTINUE END-EVALUATE.",
                "    IF Y > 'M' OR 'AB' > Y DISPLAY 'ONE' END-IF.",
                "    IF Z = 'Q' OR Z NOT = 'R' DISPLAY 'TWO' END-IF.",
                "    STOP RUN.");
        assertThat(s.literalsFor("X")).containsExactly("B", "D");
        assertThat(s.outsideRangesOf("X")).containsExactly("A", "E");
        // > 'M' starts right above it, and < 'AB' ends right below it.
        assertThat(s.outsideRangesOf("Y")).containsExactly("M !", "AA~");
        assertThat(s.outsideRangesOf("Z")).isEmpty();
    }

    @Test
    void theNumbersJustOutsideAThruAreRecordedAndThoseOfOtherComparisonsAreNot() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    EVALUATE J WHEN 10 THRU 20",
                "        WHEN NOT 30 THRU 999 CONTINUE END-EVALUATE.",
                "    IF K > 5 AND K < 9 DISPLAY 'ONE' END-IF.",
                "    STOP RUN.");
        assertThat(s.outsideRangesOf("J")).containsExactly("9", "21", "29");
        assertThat(s.outsideRangesOf("K")).isEmpty();
    }

    /** {@code count} WHENs for the numbers from {@code first} on. */
    private static List<String> menu(String subject, int first, int count) {
        List<String> lines = new ArrayList<>(List.of("    EVALUATE " + subject));
        for (int i = 0; i < count; i++) {
            lines.add("        WHEN " + (first + i) + " DISPLAY 'HIT'");
        }
        lines.add("    END-EVALUATE.");
        return lines;
    }

    private static List<String> texts(List<java.math.BigDecimal> values) {
        return values.stream().map(java.math.BigDecimal::toPlainString).toList();
    }

    @Test
    void aProgramWithFewConstantsHasNoSharesOfThem() {
        List<String> procedure = new ArrayList<>(List.of("MAIN-PARA.", "    ACCEPT I."));
        procedure.addAll(menu("I", 1, SchemaBuilder.FEW_CONSTANTS));
        assertThat(schema(procedure.toArray(String[]::new)).itemConstants()).isEmpty();
        procedure.add("    IF I = 7 CONTINUE.");
        assertThat(schema(procedure.toArray(String[]::new)).itemConstants()).containsOnlyKeys("I");
    }

    @Test
    void withManyConstantsEachTargetHasItsOwnAndThoseOfOtherItems() {
        List<String> procedure = new ArrayList<>(List.of("MAIN-PARA.", "    ACCEPT I. ACCEPT J."));
        procedure.addAll(menu("I", 1, 18));
        procedure.addAll(menu("J", 101, 2));
        procedure.addAll(menu("K", 201, 1));
        procedure.addAll(menu("I + J", 301, 1));
        procedure.add("    IF J >= 40 AND J <= 50 OR J * 2 > 77 DISPLAY 'IN'.");
        procedure.add("    IF I - 88 IS POSITIVE DISPLAY 'BIG'.");
        InputSchema s = schema(procedure.toArray(String[]::new));
        ItemConstants i = s.itemConstants().get("I");
        assertThat(texts(i.own())).hasSize(18).startsWith("1", "2").endsWith("18");
        assertThat(texts(i.other())).containsExactly("201", "301", "77", "88").doesNotContain("101", "40");
        // Upper ends come behind the other values, and the values just outside come last.
        assertThat(texts(s.itemConstants().get("J").own())).containsExactly("101", "102", "40", "50", "39", "51");
        assertThat(s.itemConstants()).containsOnlyKeys("I", "J");
    }

    @Test
    void atMostSixtyFourConstantsPerProgramButEachTargetKeepsItsOwn() {
        List<String> procedure = new ArrayList<>(List.of("MAIN-PARA.", "    ACCEPT I. ACCEPT J."));
        procedure.addAll(menu("I", 1, 70));
        procedure.addAll(menu("J", 101, 40));
        InputSchema s = schema(procedure.toArray(String[]::new));
        assertThat(texts(s.constants())).hasSize(64).endsWith("64");
        assertThat(texts(s.itemConstants().get("I").own())).hasSize(64).endsWith("64");
        assertThat(texts(s.itemConstants().get("J").own())).hasSize(40).endsWith("140");
    }

    @Test
    void itemToItemFiguresAndNumbersAreNotLiterals() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    IF X = Y OR X = SPACES OR Y = ZERO OR I = 5",
                "        DISPLAY 'ONE'",
                "    END-IF.",
                "    STOP RUN.");
        assertThat(s.literals()).isEmpty();
        assertThat(s.constants()).isNotEmpty();
    }

    @Test
    void literalsInDisplayAndMoveAreNotCollected() {
        InputSchema s = schema(
                "MAIN-PARA.",
                "    MOVE 'A' TO X.",
                "    DISPLAY 'B' X.",
                "    STOP RUN.");
        assertThat(s.literals()).isEmpty();
    }

    @Test
    void theSamplesAndTheMenuFixture() throws IOException {
        assertThat(schemaOf(RepoPaths.samples().resolve("grade-calculator.cbl")).literals())
                .containsExactly(Map.entry("WS-GRADE", List.of("A", "B", "F")));
        for (String sample : List.of("compound-interest", "payroll", "savings-goal", "simple-interest",
                "tax-calculator")) {
            assertThat(schemaOf(RepoPaths.samples().resolve(sample + ".cbl")).literals()).as(sample).isEmpty();
        }
        assertThat(schemaOf(menuFixture()).literals()).containsExactly(Map.entry("WS-AGAIN", List.of("N", "n")));
    }

    static java.nio.file.Path menuFixture() {
        return RepoPaths.root().resolve("seance-core/src/test/resources/fixtures/simple-interest-menu.cbl");
    }

    private static InputSchema schemaOf(java.nio.file.Path file) throws IOException {
        return new InputGenerator().schema(new Validator().validate(new FrontEnd().parse(Files.readString(file))));
    }
}
