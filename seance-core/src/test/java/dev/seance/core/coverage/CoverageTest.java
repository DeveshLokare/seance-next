package dev.seance.core.coverage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dev.seance.core.Seance;
import dev.seance.core.samples.SampleFiles;

class CoverageTest {

    static String source(String... lines) {
        StringBuilder sb = new StringBuilder();
        for (String l : lines) {
            sb.append("       ").append(l).append('\n');
        }
        return sb.toString();
    }

    /** Data entries from line 5 on, then PROCEDURE DIVISION and the statements. */
    static String program(List<String> data, String... statements) {
        StringBuilder sb = new StringBuilder(source("IDENTIFICATION DIVISION.", "PROGRAM-ID. T.", "DATA DIVISION.",
                "WORKING-STORAGE SECTION."));
        sb.append(source(data.toArray(String[]::new))).append(source("PROCEDURE DIVISION.", "MAIN-PARA."));
        return sb.append(source(statements)).toString();
    }

    static List<String> found(CoverageReport r) {
        return r.findings().stream().map(f -> f.line() + " " + f.construct()).toList();
    }

    private static final List<String> A = List.of("01 A PIC 9(3).", "01 X PIC X(3).");

    @Test
    void samplesAreFullyCovered() {
        for (Path sample : SampleFiles.cblFiles()) {
            String id = SampleFiles.baseName(sample);
            CoverageReport r = Seance.coverage(SampleFiles.read(sample));
            assertThat(r.translatable()).as(id).isTrue();
            assertThat(r.supported()).as(id).isEqualTo(r.statements()).isPositive();
        }
    }

    @Test
    void aLegacyBatchProgramIsScannedToTheEnd() {
        CoverageReport r = Seance.coverage(source(
                "IDENTIFICATION DIVISION.",                               // 1
                "PROGRAM-ID. LEGACY.",
                "ENVIRONMENT DIVISION.",
                "INPUT-OUTPUT SECTION.",                                  // 4
                "FILE-CONTROL.",
                "    SELECT CUST ASSIGN TO 'CUST.DAT' FILE STATUS FS.",
                "DATA DIVISION.",
                "FILE SECTION.",                                          // 8
                "FD CUST.",
                "01 CUST-REC.",
                "   05 CUST-NAME PIC X(20).",
                "   05 CUST-BAL PIC S9(5)V99 COMP-3.",                    // 12
                "WORKING-STORAGE SECTION.",
                "01 FS PIC XX.",
                "01 WS-EOF PIC X VALUE 'N'.",
                "   88 AT-EOF VALUE 'Y'.",                                // 16
                "01 WS-TABLE.",
                "   05 WS-ROW OCCURS 10 TIMES INDEXED BY IX.",            // 18
                "      10 WS-AMT PIC 9(5).",
                "01 WS-OUT PIC ZZ,ZZ9.99.",                               // 20
                "01 WS-TOTAL PIC 9(7)V99.",
                "PROCEDURE DIVISION.",
                "0000-MAIN SECTION.",                                     // 23
                "0000-START.",
                "    OPEN INPUT CUST",                                    // 25
                "    PERFORM 1000-READ THRU 1000-EXIT UNTIL AT-EOF",      // 26
                "    PERFORM UNTIL AT-EOF",
                "        READ CUST",                                      // 28
                "            AT END MOVE 'Y' TO WS-EOF",
                "            NOT AT END ADD 1 TO WS-TOTAL",
                "        END-READ",
                "    END-PERFORM",
                "    IF AT-EOF DISPLAY 'DONE' ELSE DISPLAY 'MORE' END-IF",
                "    MOVE WS-TOTAL TO WS-OUT",
                "    MOVE WS-AMT(3) TO WS-TOTAL",                         // 35
                "    PERFORM 2000-SUB",
                "    STOP RUN.",
                "2000-SUB SECTION.",                                      // 38
                "0000-START.",
                "    EVALUATE TRUE",                                      // 40
                "        WHEN AT-EOF DISPLAY 'A'",
                "        WHEN WS-TOTAL > 5",
                "            IF WS-TOTAL > 7 DISPLAY 'B' ELSE DISPLAY 'C' END-IF",
                "        WHEN OTHER CONTINUE",
                "    END-EVALUATE.",
                "1000-READ.",
                "    ADD 1 TO WS-TOTAL ON SIZE ERROR DISPLAY 'BIG'",
                "        NOT ON SIZE ERROR DISPLAY 'FINE' END-ADD.",
                "1000-EXIT.",
                "    EXIT."));                                            // 50
        assertThat(r.stoppedAt()).isEmpty();
        assertThat(found(r)).containsExactly("4 INPUT-OUTPUT SECTION", "8 FILE SECTION", "12 USAGE COMP-3",
                "18 OCCURS", "20 Edited PIC", "23 PROCEDURE DIVISION section", "25 OPEN",
                "26 PERFORM ... THRU", "28 READ", "35 Subscript or reference modification",
                "38 PROCEDURE DIVISION section");
        assertThat(r.statements() - r.supported()).isEqualTo(4);
    }

    @Test
    void everyClauseOfADataEntryIsReported() {
        CoverageReport r = Seance.coverage(program(List.of("01 G.",
                "   03 FILLER PIC ZZ9 OCCURS 3 TIMES DEPENDING ON A COMP-3.", "   03 FILLER PIC X.", "01 A PIC 9."),
                "    DISPLAY A."));
        assertThat(r.complete()).isTrue();
        assertThat(found(r)).containsExactly("6 Edited PIC", "6 OCCURS", "6 USAGE COMP-3");
    }

    @Test
    void aSkippedCopybookExplainsUnknownNames() {
        CoverageReport r = Seance.coverage(program(List.of("COPY CUSTREC.", "01 REC. COPY BODY.", "01 A PIC 9."),
                "    MOVE CUST-ID TO A", "    IF CUST-OK DISPLAY A END-IF", "    PERFORM IN-COPYBOOK."));
        assertThat(r.stoppedAt()).isEmpty();
        assertThat(found(r)).containsExactly("5 COPY", "6 COPY");
    }

    @Test
    void theTextThatCopyReplacesIsNoCobol() {
        CoverageReport r = Seance.coverage(program(List.of("COPY R REPLACING ==:TAG:== BY ==W==.",      // 5
                        "COPY S REPLACING ==01 :T:-REC.== BY ==01 W-REC.==", "   ==:P:== BY ==PIC X(5)==.", // 6, 7
                        "01 A PIC 9."),
                "    MOVE W-ID TO A", "    GO TO MAIN-PARA."));
        assertThat(r.stoppedAt()).isEmpty();
        assertThat(found(r)).containsExactly("5 COPY", "6 COPY", "12 GO TO");
        // Without a closing == the statement ends at its first period.
        assertThat(found(Seance.coverage(program(List.of("COPY R REPLACING ==:T: BY X.", "01 A PIC 9."),
                "    GO TO MAIN-PARA.")))).containsExactly("5 COPY", "9 GO TO");
    }

    @Test
    void theScanGoesOnBehindTheConfigurationSection() {
        CoverageReport r = Seance.coverage(source("IDENTIFICATION DIVISION.", "PROGRAM-ID. T.", "ENVIRONMENT DIVISION.",
                "CONFIGURATION SECTION.",
                "SOURCE-COMPUTER. X WITH DEBUGGING MODE.",                                       // 5
                "OBJECT-COMPUTER. X COLLATING SEQUENCE E.",
                "SPECIAL-NAMES. ALPHABET E IS EBCDIC",
                "    SYMBOLIC CHARACTERS STAR IS 43",                                            // 8
                "    SWITCH-1 IS SW ON STATUS IS SW-ON",
                "    CLASS VOWEL IS 'A' 'E'",
                "    DECIMAL-POINT IS COMMA.",                                                   // 11
                "DATA DIVISION.", "WORKING-STORAGE SECTION.",
                "01 A PIC 9(3)V99 VALUE 1,5.", "01 X PIC X.",
                "PROCEDURE DIVISION.",
                "    COMPUTE A = (1,5 + A) * 2,25",
                "    IF SW-ON DISPLAY STAR END-IF",
                "    IF X IS VOWEL OR A = 1,5 GO TO Q END-IF."));                                // 19
        assertThat(r.stoppedAt()).isEmpty();
        assertThat(found(r)).containsExactly("5 WITH DEBUGGING MODE", "6 COLLATING SEQUENCE", "8 SYMBOLIC CHARACTERS",
                "9 Switch in SPECIAL-NAMES", "11 DECIMAL-POINT IS COMMA", "19 Class of SPECIAL-NAMES", "19 GO TO");
    }

    @Test
    void formsOfTheNistSuiteDoNotEndTheScan() {
        CoverageReport r = Seance.coverage(source("IDENTIFICATION DIVISION.", "PROGRAM-ID. T IS INITIAL.",               // 2
                "REMARKS. THE COMPILER'S ABILITY TO (READ @.", "DATA DIVISION.", "WORKING-STORAGE SECTION.",
                "01 G. 05 A PIC 9.", "01 H.", "   05 A PIC X.",                                                          // 8
                "PROCEDURE DIVISION.", "DECLARATIVES.",                                                                 // 10
                "D-1 SECTION.", "    USE AFTER STANDARD ERROR PROCEDURE ON F.",                                          // 12
                "D-1-1.", "    DISPLAY A.", "END DECLARATIVES.",
                "MAIN SECTION.", "00.", "    MOVE 5 TO A PERFORM 00 THRU 10.",                                           // 18
                "10.", "    ADD 1 ZERO GIVING A STOP 'WAIT' GO TO 00."));                                               // 20
        assertThat(found(r)).containsExactly("2 PROGRAM-ID ... INITIAL", "8 Duplicate name", "10 DECLARATIVES",
                "11 PROCEDURE DIVISION section", "12 USE", "16 PROCEDURE DIVISION section", "17 Numeric paragraph name",
                "18 Numeric paragraph name", "19 Numeric paragraph name", "20 ZERO in an arithmetic statement",
                "20 STOP literal", "20 GO TO");
        assertThat(r.stoppedAt()).isEmpty();
    }

    @Test
    void theRestOfAProgramMayBeInACopybook() {
        assertThat(Seance.coverage(source("IDENTIFICATION DIVISION.", "PROGRAM-ID. T.", "ENVIRONMENT DIVISION.",
                "COPY REST.")).stoppedAt()).isEmpty();
        assertThat(Seance.coverage(source("IDENTIFICATION DIVISION.", "PROGRAM-ID. T.", "ENVIRONMENT DIVISION."))
                .stoppedAt()).isPresent();
        CoverageReport r = Seance.coverage(program(List.of("77 COPY A.", "    14003.", "77 COPY B. VALUE 5.", "77 C PIC 9."),
                "    COPY IF-HEADER.", "    DISPLAY C ELSE DISPLAY 'N'.", "    GO TO MAIN-PARA."));
        assertThat(r.stoppedAt()).isEmpty();
        assertThat(found(r)).containsExactly("5 COPY", "7 COPY", "11 COPY", "13 GO TO");
    }

    @Test
    void aCopybookExplainsNoErrorInFrontOfIt() {
        assertThat(Seance.coverage(program(List.of("01 A PIC 9 : .", "COPY R."), "    DISPLAY A."))
                .stoppedAt().orElseThrow().message()).isEqualTo("Unexpected character ':'");
        assertThat(Seance.coverage(program(List.of("01 G.", "77 A PIC 9.", "COPY R."), "    DISPLAY A."))
                .stoppedAt().orElseThrow().message()).isEqualTo("Elementary item G has no PIC clause");
        assertThat(Seance.coverage(program(A, "    MOVE A X.", "    COPY R.")).stoppedAt().orElseThrow().message())
                .contains("Expected TO in MOVE");
        assertThat(Seance.coverage(program(List.of("77 A PIC 9.", "01 G.", "COPY R."), "    DISPLAY A.")).stoppedAt())
                .isEmpty();
    }

    @Test
    void whatIsKnownOfAStatementIsReportedNextToUncertainNames() {
        CoverageReport r = Seance.coverage(program(List.of("01 A PIC 9.", "01 P PIC S9(5) COMP-3.", "COPY REST."),
                "    COMPUTE P = P * (1 + A) ** A",                                                    // 10
                "    IF P = 1 AND A = 2 ** A DISPLAY A END-IF",                                        // 11
                "    IF P > A * 3 ** A DISPLAY A END-IF",                                              // 12
                "    MOVE 4 TO RETURN-CODE",                                                           // 13
                "    COMPUTE P = P ** 2."));
        assertThat(r.stoppedAt()).isEmpty();
        assertThat(found(r)).containsExactly("6 USAGE COMP-3", "7 COPY", "10 Variable exponent",
                "11 Variable exponent", "12 Variable exponent", "13 RETURN-CODE");
    }

    @Test
    void aRegisterIsReportedEvenIfTheProgramDeclaresItsName() { // probe S23
        CoverageReport r = Seance.coverage(program(List.of("01 TALLY PIC 9.", "01 COB-CRT-STATUS PIC 9(4)."),
                "    DISPLAY TALLY", "    DISPLAY COB-CRT-STATUS."));
        assertThat(found(r)).containsExactly("9 TALLY");
        assertThat(found(Seance.coverage(program(A, "    DISPLAY COB-CRT-STATUS.")))).containsExactly("9 COB-CRT-STATUS");
    }

    @Test
    void unsupportedChecksOfTheValidatorAreReportedToo() {
        CoverageReport r = Seance.coverage(program(List.of("01 A PIC 9.", "01 X PIC X.", "01 G.", "   05 B PIC 9."),
                "    MOVE X TO A", "    MOVE G TO X", "    IF 1 / A > 2 DISPLAY G END-IF", "    PERFORM MAIN-PARA."));
        assertThat(r.complete()).isTrue();
        assertThat(found(r)).containsExactly("11 Alphanumeric to numeric MOVE", "12 Group item as an operand",
                "13 Division in a condition", "13 Group item as an operand", "14 Recursive PERFORM");
        assertThat(r.supported()).isZero();
    }

    @Test
    void aSyntaxErrorEndsTheScanAndKeepsWhatCameBefore() {
        CoverageReport r = Seance.coverage(program(A, "    GO TO MAIN-PARA.", "    MOVE A X.", "    GO TO MAIN-PARA."));
        assertThat(found(r)).containsExactly("9 GO TO");
        assertThat(r.complete()).isFalse();
        assertThat(r.stoppedAt().orElseThrow().line()).isEqualTo(10);
        assertThat(r.stoppedAt().orElseThrow().message()).contains("Expected TO in MOVE");
    }

    @Test
    void anUnknownNameIsStillAnError() {
        CoverageReport r = Seance.coverage(program(A, "    GO TO MAIN-PARA.", "    MOVE NOWHERE TO A."));
        assertThat(r.stoppedAt().orElseThrow().message()).contains("Unknown identifier NOWHERE");
    }

    @Test
    void textThatTheLexerCannotReadIsIgnoredOnlyInsideASkippedStatement() {
        assertThat(Seance.coverage(program(A, "    EXEC SQL SELECT 1 INTO :A FROM T@X END-EXEC.", "    DISPLAY A."))
                .stoppedAt()).isEmpty();
        assertThat(Seance.coverage(program(List.of("01 EXEC PIC 9."), "    MOVE 1 TO EXEC.")).translatable()).isTrue();
        CoverageReport r = Seance.coverage(program(A, "    DISPLAY A.", "    DISPLAY A @ X."));
        assertThat(r.stoppedAt().orElseThrow().message()).isEqualTo("Unexpected character '@'");
    }

    @Test
    void separatorsAreSpacesOutsideParentheses() {
        assertThat(Seance.coverage(program(A, "    DISPLAY A, X; A.")).translatable()).isTrue();
        assertThat(Seance.coverage(program(A, "    COMPUTE A = (1 +, 2).")).stoppedAt().orElseThrow().message())
                .isEqualTo("Unexpected character ','");
    }

    @Test
    void nextSentenceAfterAListOfNamesIsNotANameInIt() {
        assertThat(Seance.coverage(program(A, "    MOVE 1 TO A NEXT SENTENCE.")).translatable()).isTrue();
        assertThat(found(Seance.coverage(program(A, "    MOVE FUNCTION X TO A NEXT SENTENCE.", "    EXIT PARAGRAPH."))))
                .containsExactly("9 FUNCTION", "10 EXIT PARAGRAPH");
    }

    @Test
    void initializeAndExitAreReportedByTheirPhrase() {
        CoverageReport r = Seance.coverage(program(List.of("01 G.", "   05 A PIC 9.", "   05 B PIC X OCCURS 2.",
                        "   05 E PIC Z9."),
                "    INITIALIZE G REPLACING NUMERIC BY 1 ALPHANUMERIC BY -1",  // 11: B and E are not known well enough
                "    INITIALIZE G A REPLACING NUMERIC BY 'A'",                 // 12
                "    INITIALIZE G WITH FILLER ALL TO VALUE",                   // 13
                "    INITIALIZE A REPLACING ALPHABETIC BY 'X' NUMERIC BY 1",   // 14
                "    PERFORM 2 TIMES EXIT PERFORM CYCLE END-PERFORM",          // 15
                "    EXIT PROGRAM.",                                           // 16
                "B-PARA.",
                "    EXIT.",
                "C-PARA.",
                "    GO TO B-PARA.",                                           // 20
                "    EVALUATE A",
                "        WHEN 1 EXIT",                                         // 22
                "        WHEN OTHER EXIT",
                "    END-EVALUATE",
                "    EXIT."));
        assertThat(r.stoppedAt()).isEmpty();
        assertThat(found(r)).containsExactly("7 OCCURS", "8 Edited PIC", "12 Alphanumeric to numeric MOVE",
                "13 INITIALIZE ... WITH FILLER", "14 INITIALIZE REPLACING ALPHABETIC", "15 EXIT PERFORM CYCLE",
                "16 EXIT PROGRAM", "20 GO TO", "22 EXIT in front of WHEN");
    }

    @Test
    void aSecondProgramEndsTheScan() {
        String first = program(A, "    GO TO MAIN-PARA.");
        for (String end : List.of("END PROGRAM T.", "END PROGRAM T", "")) {
            CoverageReport r = Seance.coverage(first + source(end, "IDENTIFICATION DIVISION.", "PROGRAM-ID. U.",
                    "PROCEDURE DIVISION.", "    GO TO NOWHERE @.", "    MOVE NOPE TO NOPE."));
            assertThat(found(r)).containsExactly("9 GO TO", "11 Second program");
            assertThat(r.stoppedAt()).isEmpty();
        }
    }

    @Test
    void everyPartOfAnEvaluateIsReported() {
        CoverageReport r = Seance.coverage(program(A,
                "    EVALUATE A ALSO TRUE",
                "        WHEN A(1) ALSO ANY GO TO MAIN-PARA",           // 10
                "        WHEN 1 ALSO A = (1 OR > 2) DISPLAY 'A'",       // 11
                "        WHEN 2 ALSO 1 / A = 2",                        // 12
                "        WHEN 3 ALSO A = 1 OR 2",
                "            SEARCH T AT END DISPLAY 'N'",              // 14
                "                WHEN T(1) = 5 GO TO MAIN-PARA",        // 15
                "            END-SEARCH",
                "        WHEN OTHER EXIT",                              // 17
                "    END-EVALUATE",
                "    EVALUATE A(1) WHEN 1 WHEN X DISPLAY 'B' WHEN OTHER EXIT."));
        assertThat(r.stoppedAt()).isEmpty();
        assertThat(found(r)).containsExactly("10 Subscript or reference modification", "10 GO TO",
                "11 Abbreviated condition", "12 Division in a condition", "14 SEARCH", "15 GO TO",
                "19 Subscript or reference modification");
        assertThat(r.statements() - r.supported()).isEqualTo(5);
    }

    @Test
    void aNameThatStartsWithEndIsOrdinary() {
        CoverageReport r = Seance.coverage(program(List.of("01 END-DATE PIC 9(8)."), "    GO TO MAIN-PARA",
                "    MOVE 1 TO END-DATE", "    DISPLAY END-DATE."));
        assertThat(found(r)).containsExactly("8 GO TO");
        assertThat(r.supported()).isEqualTo(2);
    }

    @Test
    void everyFindingNamesItsConstruct() {
        CoverageReport r = Seance.coverage(program(A, "    SORT A.", "    MERGE A.", "    RELEASE A.", "    RETURN A.",
                "    CANCEL 'X'.", "    COMPUTE A X = 1.", "    ADD 1 TO A GIVING X.", "    ACCEPT A FROM DATE.",
                "    DISPLAY A UPON CONSOLE.", "    IF (A = 1) OR 2 CONTINUE.",
                "    IF NOT ZERO = A CONTINUE.", "    EVALUATE TRUE WHEN A = 1 THRU 2 CONTINUE."));
        assertThat(r.counts().keySet()).containsExactlyInAnyOrder("SORT", "MERGE", "RELEASE", "RETURN", "CANCEL",
                "Several receiving fields", "ADD ... TO ... GIVING", "ACCEPT FROM", "DISPLAY UPON",
                "Abbreviated condition", "NOT ZERO", "THRU after a condition");
    }

    @Test
    void countsGoBeyondTheListOfFindings() {
        String[] many = new String[600];
        java.util.Arrays.fill(many, "    GO TO MAIN-PARA.");
        CoverageReport r = Seance.coverage(program(A, many));
        assertThat(r.findings()).hasSize(500);
        assertThat(r.counts()).containsExactly(java.util.Map.entry("GO TO", 600));
        assertThat(r.statements()).isEqualTo(600);
        assertThat(r.supported()).isZero();
    }

    @Test
    void theFolderToolSumsUpFiles(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("good.cbl"), program(A, "    DISPLAY A."));
        Files.writeString(dir.resolve("one.COB"), program(A, "    GO TO MAIN-PARA.", "    GO TO MAIN-PARA."));
        Files.writeString(dir.resolve("two.cobol"), program(A, "    GO TO MAIN-PARA.", "    SET A TO 1."));
        Files.writeString(dir.resolve("bad.cbl"), "not cobol");
        Files.writeString(dir.resolve("notes.txt"), "ignored");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CoverageMain.print(dir, new PrintStream(out, true, StandardCharsets.UTF_8));
        String text = out.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertThat(text).contains("4 files: 1 translate, 1 scanned only in part", "    2      3  GO TO\n    1      1  SET")
                .containsPattern("OK +1 of +1 statements +good.cbl").doesNotContain("notes.txt");
    }
}
