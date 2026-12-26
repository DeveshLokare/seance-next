package dev.seance.core.source;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import dev.seance.core.ParseException;
import dev.seance.core.SeanceException;
import dev.seance.core.UnsupportedFeatureException;

class SourceNormalizerTest {

    private final SourceNormalizer normalizer = new SourceNormalizer();

    private static String code(String text) {
        return "       " + text; // columns 1-6 blank, blank indicator in column 7
    }

    @Test
    void splitsOnLf() {
        List<NormalizedLine> lines = normalizer.normalize(code("A") + "\n" + code("B") + "\n");
        assertThat(lines).containsExactly(new NormalizedLine("A", 1), new NormalizedLine("B", 2));
    }

    @Test
    void splitsOnCrLf() {
        List<NormalizedLine> lines = normalizer.normalize(code("A") + "\r\n" + code("B") + "\r\n");
        assertThat(lines).containsExactly(new NormalizedLine("A", 1), new NormalizedLine("B", 2));
    }

    @Test
    void splitsOnBareCr() {
        List<NormalizedLine> lines = normalizer.normalize(code("A") + "\r" + code("B"));
        assertThat(lines).containsExactly(new NormalizedLine("A", 1), new NormalizedLine("B", 2));
    }

    @Test
    void mixedLineEndingsCountEveryLine() {
        List<NormalizedLine> lines = normalizer.normalize(code("A") + "\r\n\n" + code("B") + "\r" + code("C"));
        assertThat(lines).containsExactly(
                new NormalizedLine("A", 1), new NormalizedLine("B", 3), new NormalizedLine("C", 4));
    }

    @Test
    void emptySourceHasNoLines() {
        assertThat(normalizer.normalize("")).isEmpty();
    }

    @Test
    void discardsSequenceArea() {
        List<NormalizedLine> lines = normalizer.normalize("000100 MOVE A TO B.");
        assertThat(lines).containsExactly(new NormalizedLine("MOVE A TO B.", 1));
    }

    @Test
    void discardsEverythingAfterColumn72() {
        String codeArea = "X".repeat(65); // columns 8-72
        String line = "123456 " + codeArea + "SEQ00010";
        List<NormalizedLine> lines = normalizer.normalize(line);
        assertThat(lines).singleElement().satisfies(nl -> {
            assertThat(nl.code()).isEqualTo(codeArea);
            assertThat(nl.code()).hasSize(65);
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"*", "/", "D", "d"})
    void excludesCommentAndDebugLines(String indicator) {
        String src = code("A") + "\n" + "000200" + indicator + " THIS IS IGNORED: @#$ 'unterminated\n" + code("B");
        assertThat(normalizer.normalize(src))
                .containsExactly(new NormalizedLine("A", 1), new NormalizedLine("B", 3));
    }

    @Test
    void linesShorterThanSevenCharactersAreBlank() {
        String src = "12345\n" + "?!@#$%\n" + code("A");
        assertThat(normalizer.normalize(src)).containsExactly(new NormalizedLine("A", 3));
    }

    @Test
    void blankCodeAreaLinesAreDropped() {
        String src = "       \n" + "000100       \n" + code("A");
        assertThat(normalizer.normalize(src)).containsExactly(new NormalizedLine("A", 3));
    }

    @Test
    void continuedCodeKeepsItsPositions() {
        List<NormalizedLine> lines = normalizer.normalize(code("MOVE A TO LONG-") + "\n\n      -      NAME B");
        assertThat(lines).hasSize(1);
        NormalizedLine line = lines.get(0);
        assertThat(line.code()).isEqualTo("MOVE A TO LONG-NAME B");
        assertThat(line.lineOf(14)).isEqualTo(1);
        assertThat(line.columnOf(14)).isEqualTo(22);
        assertThat(line.lineOf(15)).isEqualTo(3);
        assertThat(line.columnOf(15)).isEqualTo(14);
        assertThat(line.columnOf(20)).isEqualTo(19);
    }

    @Test
    void anOpenLiteralIsPaddedToColumn72() {
        assertThat(normalizer.normalize(code("'AB") + "\n      -  'CD'").get(0).code())
                .isEqualTo("'AB" + " ".repeat(62) + "CD'");
        assertThatThrownBy(() -> normalizer.normalize(code("'AB") + "\n      -  \"CD\""))
                .isInstanceOf(ParseException.class).hasMessageContaining("must start again with '")
                .satisfies(e -> assertThat(((SeanceException) e).column()).isEqualTo(10));
    }

    @Test
    void aContinuationWithNothingBeforeItIsAnOrdinaryLine() {
        assertThat(normalizer.normalize("      -    A").get(0).code()).isEqualTo("    A");
    }

    @Test
    void formatDirectivesSwitch() {
        String src = ">>source free\nA\n* not a comment\n>>D DISPLAY\n  >>SOURCE FORMAT IS FIXED *> back\n"
                + "123456 B" + " ".repeat(64) + "cut\n000100 >>SOURCE FORMAT FREE\nC";
        assertThat(normalizer.normalize(src)).extracting(l -> l.originalLineNumber() + ":" + l.code().strip())
                .containsExactly("2:A", "3:* not a comment", "6:B", "8:C");
        assertThat(normalizer.normalize(src).get(0).columnOf(0)).isEqualTo(1);
    }

    @Test
    void freeFormatLinesHaveALimit() {
        String free = ">>SOURCE FREE\n";
        assertThat(normalizer.normalize(free + "A".repeat(512))).hasSize(1);
        assertThatThrownBy(() -> normalizer.normalize(free + "A".repeat(513)))
                .isInstanceOf(UnsupportedFeatureException.class).hasMessageContaining("512");
    }

    @Test
    void anInvalidIndicatorPointsToFreeFormat() {
        assertThatThrownBy(() -> normalizer.normalize("identification division."))
                .hasMessageContaining(">>SOURCE FORMAT IS FREE");
    }

    @Test
    void invalidIndicatorIsParseErrorAtColumn7() {
        String src = code("A") + "\n" + "000200X MOVE";
        assertThatThrownBy(() -> normalizer.normalize(src))
                .isExactlyInstanceOf(ParseException.class)
                .hasMessageContaining("'X'")
                .satisfies(e -> {
                    assertThat(((SeanceException) e).line()).isEqualTo(2);
                    assertThat(((SeanceException) e).column()).isEqualTo(7);
                });
    }

    @Test
    void tabInCodeAreaIsRejectedAtItsPosition() {
        String src = code("A") + "\n" + code("MOVE\tA");
        assertThatThrownBy(() -> normalizer.normalize(src))
                .isExactlyInstanceOf(ParseException.class)
                .hasMessageContaining("Tab")
                .satisfies(e -> {
                    assertThat(((SeanceException) e).line()).isEqualTo(2);
                    assertThat(((SeanceException) e).column()).isEqualTo(12);
                });
    }

    @Test
    void tabInSequenceAreaIsRejectedAtItsPosition() {
        assertThatThrownBy(() -> normalizer.normalize("12\t456 MOVE"))
                .isExactlyInstanceOf(ParseException.class)
                .satisfies(e -> {
                    assertThat(((SeanceException) e).line()).isEqualTo(1);
                    assertThat(((SeanceException) e).column()).isEqualTo(3);
                });
    }

    @Test
    void tabInCommentLineAndPastColumn72IsStillRejected() {
        assertThatThrownBy(() -> normalizer.normalize("      * comment\twith tab"))
                .isExactlyInstanceOf(ParseException.class)
                .satisfies(e -> assertThat(((SeanceException) e).column()).isEqualTo(16));
        String past72 = code("X".repeat(65)) + "\t";
        assertThatThrownBy(() -> normalizer.normalize(past72))
                .isExactlyInstanceOf(ParseException.class)
                .satisfies(e -> assertThat(((SeanceException) e).column()).isEqualTo(73));
    }

    @Test
    void firstTabIsReported() {
        assertThatThrownBy(() -> normalizer.normalize(code("A\tB\tC")))
                .satisfies(e -> assertThat(((SeanceException) e).column()).isEqualTo(9));
    }

    @Test
    void offsetMapsToColumnEightPlusK() {
        NormalizedLine nl = normalizer.normalize("000100    MOVE").get(0);
        assertThat(nl.code()).isEqualTo("   MOVE");
        int k = nl.code().indexOf('M');
        assertThat(nl.columnOf(k)).isEqualTo(11);
        assertThat(nl.columnOf(0)).isEqualTo(8);
    }
}
