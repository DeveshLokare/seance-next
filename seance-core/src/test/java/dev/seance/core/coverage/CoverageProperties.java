package dev.seance.core.coverage;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.regex.Pattern;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Example;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

import dev.seance.core.Seance;
import dev.seance.core.SeanceException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.gen.ProgramArbitraries;
import dev.seance.core.gen.TextArbitraries;
import dev.seance.core.parser.FrontEnd;
import dev.seance.core.print.CobolPrinter;
import dev.seance.core.semantic.Validator;

class CoverageProperties {

    @Provide
    Arbitrary<String> texts() {
        return TextArbitraries.arbitraryText();
    }

    @Provide
    Arbitrary<Long> seeds() {
        return Arbitraries.longs();
    }

    // Feature: coverage-and-syntax, Property 1: Coverage agrees with translate
    @Property(tries = 1000)
    void coverageAgreesWithTranslate(@ForAll("texts") String source) {
        assertAgreement(source);
    }

    /** Unsupported statements and damage together: the text that real users paste. */
    @Property(tries = 1000)
    void coverageAgreesOnDamagedPrograms(@ForAll("seeds") long seed) {
        Random r = new Random(seed);
        List<String> lines = new ArrayList<>(insert(seed, r.nextInt(4)).lines);
        for (int i = r.nextInt(4); i > 0; i--) {
            int at = r.nextInt(lines.size());
            switch (r.nextInt(6)) {
                case 0 -> lines.remove(at);
                case 1 -> lines.add(at, lines.get(r.nextInt(lines.size())));
                case 2 -> lines.set(at, lines.get(at).replace(".", ""));
                case 3, 4 -> { // one word less, or the same word twice
                    List<String> words = new ArrayList<>(Arrays.asList(lines.get(at).strip().split(" +")));
                    int word = r.nextInt(words.size());
                    String removed = words.remove(word);
                    if (r.nextBoolean()) {
                        words.addAll(word, List.of(removed, removed));
                    }
                    lines.set(at, "           " + String.join(" ", words));
                }
                default -> lines.set(at, lines.get(at).replaceFirst("(\\S+) *$", ""));
            }
        }
        assertAgreement(String.join("\n", lines) + "\n");
    }

    @Example
    void aWordCutShortAfterEndIsAName() {
        assertAgreement(CoverageTest.program(List.of("01 A PIC 9."), "    DIVIDE A BY 2 GIVING A", "    END-P"));
    }

    @Example
    void aCharacterThatStopsTheLexerAlsoStopsTheParser() {
        assertAgreement(CoverageTest.program(List.of("01 G.", "    0@ A PIC 9."), "    CONTINUE."));
    }

    @Example
    void textAfterAnUnreadableCharacterStillCountsForTheParser() {
        String source = CoverageTest.program(List.of("01 A PIC 9."), "    CONTINUE.")
                .replace("WORKING-STORAGE SECTION", "WORKING-STORAG; SECTION");
        assertAgreement(source);
    }

    @Example
    void anInvalidWordThatLooksLikeAnotherReceiverIsAnError() {
        assertAgreement(CoverageTest.program(List.of("01 A PIC 9."), "    MULTIPLY A BY A ROUNDED END-"));
    }

    @Example
    void anUnreadableCharacterInsideAnUnsupportedConditionIsAnError() {
        assertAgreement(CoverageTest.program(List.of("01 A PIC 9."), "    IF A = 1 OR A \\ CONTINUE."));
    }

    static void assertAgreement(String source) {
        SeanceException thrown = null;
        try {
            new Validator().validate(new FrontEnd().parse(source));
        } catch (SeanceException e) {
            thrown = e;
        }
        CoverageReport report = Seance.coverage(source);
        assertThat(report.stoppedAt().map(Finding::message).orElse("")).doesNotContain("Internal error");
        assertThat(report.translatable()).as("%s", thrown).isEqualTo(thrown == null);
        assertThat(report.supported()).isBetween(0, report.statements());
        if (thrown instanceof UnsupportedFeatureException u) {
            assertThat(report.findings()).contains(new Finding(u.construct(), u.getMessage(), u.line(), u.column()));
        } else if (thrown != null) {
            assertThat(report.stoppedAt())
                    .isEqualTo(Optional.of(new Finding("", thrown.getMessage(), thrown.line(), thrown.column())));
        }
        assertThat(report.findings()).isSortedAccordingTo((a, b) -> a.line() != b.line()
                ? Integer.compare(a.line(), b.line()) : Integer.compare(a.column(), b.column()));
    }

    // Feature: coverage-and-syntax, Property 2: Coverage finds every insertion
    @Property(tries = 1000)
    void everyInsertedConstructIsFound(@ForAll("seeds") long seed) {
        Inserted program = insert(seed, 1 + new Random(seed).nextInt(12));
        CoverageReport report = Seance.coverage(String.join("\n", program.lines) + "\n");
        assertThat(report.stoppedAt()).as(String.join("\n", program.lines)).isEmpty();
        assertThat(report.findings().stream().map(Finding::line).toList()).isEqualTo(program.insertedAt);
    }

    record Inserted(List<String> lines, List<Integer> insertedAt) {
    }

    private static final Pattern STATEMENT = Pattern.compile(
            " +(MOVE|ADD|SUBTRACT|MULTIPLY|DIVIDE|COMPUTE|IF|PERFORM|DISPLAY|ACCEPT|STOP|GOBACK|CONTINUE|SET|EVALUATE|NEXT|INITIALIZE|EXIT)\\b.*");

    /** Each is one statement with one unsupported construct, which starts on its first line. */
    private static final List<String> STATEMENTS = List.of(
            "GO TO ZZ-PARA",
            "EVALUATE ZZ-T(1) ALSO TRUE|WHEN 1 THRU 5 ALSO ANY DISPLAY 'A'|WHEN OTHER IF 1 = 2|DISPLAY 'B' ELSE|"
                    + "DISPLAY 'C' END-IF|END-EVALUATE",
            "READ ZZ-FILE NEXT RECORD INTO ZZ-A|AT END DISPLAY 'E'|NOT AT END CONTINUE|END-READ",
            "CALL 'SUB' USING BY REFERENCE ZZ-A|ON EXCEPTION DISPLAY 'E'|END-CALL",
            "SEARCH ZZ-T AT END DISPLAY 'N'|WHEN ZZ-T(1) = 5 DISPLAY 'F'|END-SEARCH",
            "STRING 'A' DELIMITED BY SIZE INTO ZZ-A|ON OVERFLOW DISPLAY 'O' END-STRING",
            "INSPECT ZZ-A TALLYING ZZ-N FOR ALL 'X' BEFORE INITIAL 'Y'",
            "EXEC SQL|SELECT NAME INTO :ZZ-A FROM T WHERE ID = @1|DELETE FROM T|END-EXEC",
            "ADD CORRESPONDING ZZ-A TO ZZ-B ON SIZE ERROR|DISPLAY 'S' NOT ON SIZE ERROR DISPLAY 'T'|END-ADD",
            "COMPUTE ZZ-A ZZ-B = 1 NOT ON SIZE ERROR|IF 1 = 2 DISPLAY 'S'|ON SIZE ERROR DISPLAY 'T'|END-COMPUTE",
            "DIVIDE ZZ-A BY 2 GIVING ZZ-B REMAINDER ZZ-C ROUNDED|SIZE ERROR ADD 1 TO N1 SIZE ERROR DISPLAY 'U'|"
                    + "NOT SIZE ERROR DISPLAY 'V'|NOT SIZE ERROR DISPLAY 'W' END-DIVIDE",
            "MULTIPLY FUNCTION ABS(ZZ-A) BY ZZ-B",
            "PERFORM ZZ-A THRU ZZ-B UNTIL ZZ-A = 1",
            "PERFORM WITH TEST AFTER UNTIL ZZ-A = 1|DISPLAY 'L'|END-PERFORM",
            "PERFORM DISPLAY 'ONCE'|END-PERFORM",
            "IF (1 = 2) OR 3|DISPLAY 'A' ELSE|DISPLAY 'B'|END-IF",
            "MOVE FUNCTION MAX(1 2) TO ZZ-A",
            "MOVE ZZ-T(3) TO ZZ-A",
            "MOVE ZZ-T (3) TO ZZ-A",
            "MOVE 16 TO RETURN-CODE",
            "STOP 'X'",
            "ADD ZZ-A ZERO 5 GIVING ZZ-B ON SIZE ERROR|DISPLAY 'S' END-ADD",
            "ENABLE INPUT ZZ-A WITH KEY 'K'",
            "ACCEPT ZZ-A MESSAGE COUNT",
            "IF ZZ-A IS NOT NUMERIC OR ZZ-B = 1|DISPLAY 'A' ELSE|DISPLAY 'B'|END-IF",
            "PERFORM UNTIL (ZZ-A ALPHABETIC)|DISPLAY 'L'|END-PERFORM",
            "EVALUATE ZZ-A (1:2) WHEN NUMERIC|DISPLAY 'A' WHEN OTHER|DISPLAY 'B' END-EVALUATE",
            "SET ZZ-A TO 1",
            "SORT ZZ-S ON ASCENDING KEY ZZ-K|INPUT PROCEDURE IS ZZ-P OUTPUT PROCEDURE IS ZZ-Q",
            "EXIT PERFORM",
            "EXIT PERFORM CYCLE",
            "EXIT PARAGRAPH",
            "EXIT PROGRAM",
            "INITIALIZE ZZ-A REPLACING ALPHABETIC DATA BY 'A'|NUMERIC BY 1",
            "INITIALIZE ZZ-A WITH FILLER ALL TO VALUE|THEN TO DEFAULT",
            "INITIALIZE ZZ-A REPLACING NUMERIC BY FUNCTION ABS(-1)|ALPHANUMERIC BY ZZ-B",
            "WRITE ZZ-R FROM ZZ-A AFTER ADVANCING 2 LINES|INVALID KEY DISPLAY 'K' END-WRITE");

    private static final List<String> DATA = List.of(
            "01 ZD# PIC ZZ9.|   88 ZC# VALUE 5.",
            "01 ZD# PIC S9(5) COMP-3 VALUE ZERO.",
            "COPY ZB# REPLACING ==:TAG:== BY ==ZT#==.",
            "REPLACE ==:TAG:== BY ==ZT#==.",
            "77 COPY ZB#. VALUE 5.",
            "01 ZD# PIC S9 TRAILING SEPARATE.",
            "01 ZD# IS EXTERNAL.|   05 ZE# PIC 9.",
            "01 ZD# USAGE IS INDEX.|   05 ZE#.|   05 ZF#.",
            "COPY ZB# REPLACING ==01 :TAG:-REC.==|   BY ==01 ZT#-REC.==.",
            "01 ZD# OCCURS 5 TIMES INDEXED BY ZI#.|   05 ZE# PIC 9.|   05 ZF# PIC X.",
            "01 ZD# REDEFINES ZX.|   05 ZE# PIC 9.");

    private static final List<String> CONFIGURATION = List.of(
            "SPECIAL-NAMES. DECIMAL-POINT IS COMMA.",
            "SPECIAL-NAMES. CONSOLE IS CRT|    CLASS VOWEL IS 'A' 'E'.",
            "SPECIAL-NAMES. SYMBOLIC CHARACTERS ZZ-S IS 43.",
            "SOURCE-COMPUTER. X WITH DEBUGGING MODE.|OBJECT-COMPUTER. X.",
            "OBJECT-COMPUTER. X COLLATING SEQUENCE IS E.|SPECIAL-NAMES. ALPHABET E IS EBCDIC.");

    /** Inserts unsupported statements and data entries into a random valid program, at random places. */
    static Inserted insert(long seed, int count) {
        Random r = new Random(seed ^ 0x5EA9CEL);
        List<String> lines = new ArrayList<>(Arrays.asList(
                new CobolPrinter().print(ProgramArbitraries.program(seed)).split("\n")));
        if (r.nextInt(3) == 0) {
            lines.add("       END PROGRAM " + ProgramArbitraries.program(seed).programId() + ".");
        }
        List<Integer> insertedAt = new ArrayList<>();
        for (int k = 0; k < count; k++) {
            List<Integer> places = new ArrayList<>();
            int procedure = lines.indexOf("       PROCEDURE DIVISION.");
            boolean data = r.nextInt(4) == 0 && lines.contains("       WORKING-STORAGE SECTION.");
            if (data) {
                places.add(procedure);
            } else {
                for (int i = procedure + 1; i < lines.size(); i++) {
                    // A PERFORM between EXIT and the next statement would make it EXIT PERFORM.
                    if (STATEMENT.matcher(lines.get(i)).matches() && !lines.get(i - 1).strip().equals("EXIT")) {
                        places.add(i);
                    }
                }
            }
            if (places.isEmpty()) {
                continue;
            }
            int at = places.get(r.nextInt(places.size()));
            List<String> pool = data ? DATA : STATEMENTS;
            String[] text = pool.get(r.nextInt(pool.size())).replace("#", String.valueOf(k)).split("\\|");
            for (int i = 0; i < insertedAt.size(); i++) {
                if (insertedAt.get(i) > at) {
                    insertedAt.set(i, insertedAt.get(i) + text.length);
                }
            }
            for (int i = 0; i < text.length; i++) {
                lines.add(at + i, (data ? "       " : "           ") + text[i]);
            }
            insertedAt.add(at + 1);
        }
        if (count > 0 && r.nextInt(4) == 0) {
            List<String> text = new ArrayList<>(List.of("ENVIRONMENT DIVISION.", "CONFIGURATION SECTION."));
            text.addAll(List.of(CONFIGURATION.get(r.nextInt(CONFIGURATION.size())).split("\\|")));
            int at = lines.contains("       DATA DIVISION.") ? lines.indexOf("       DATA DIVISION.")
                    : lines.indexOf("       PROCEDURE DIVISION.");
            lines.addAll(at, text.stream().map(l -> "       " + l).toList());
            insertedAt.replaceAll(line -> line + text.size());
            insertedAt.add(at + 3);
        }
        if (r.nextInt(4) == 0) { // text that no rule reads
            lines.add(2, "       AUTHOR. JOHN'S (OLD CODE @ 1234567890123456789012.");
            insertedAt.replaceAll(line -> line + 1);
        }
        insertedAt.sort(null);
        return new Inserted(lines, insertedAt);
    }
}
