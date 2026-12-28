package dev.seance.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import dev.seance.core.ast.Program;
import dev.seance.core.parser.FrontEnd;
import dev.seance.core.semantic.Validator;

/**
 * Req 16.1, 16.5, 19.5, 22.3: one minimal program per Unsupported_Construct, each rejected with an
 * UnsupportedFeatureException that names the construct and points at its first token.
 */
class UnsupportedConstructsTest {

    /** Lines 1-8 are fixed; the line under test is line {@value #TEST_LINE} (data) or later. */
    private static final List<String> HEADER = List.of(
            "IDENTIFICATION DIVISION.",   // 1
            "PROGRAM-ID. T.",             // 2
            "DATA DIVISION.",             // 3
            "WORKING-STORAGE SECTION.",   // 4
            "01 N PIC 9(3).",             // 5
            "01 X PIC X(3).",             // 6
            "01 G.",                      // 7
            "   05 GC PIC 9.");           // 8
    private static final int TEST_LINE = 9;
    /** Procedure statements start on this line in {@link #proc}. */
    private static final int PROC_LINE = 10;

    private record Case(String name, String source, int line, int column, String messagePart) {
        @Override
        public String toString() {
            return name;
        }
    }

    private static String join(List<String> codeLines) {
        StringBuilder sb = new StringBuilder();
        for (String l : codeLines) {
            sb.append("       ").append(l).append('\n');
        }
        return sb.toString();
    }

    /** A data entry on line 9, then an empty procedure division. */
    private static Case data(String name, String entry, String marker, String messagePart) {
        List<String> lines = new ArrayList<>(HEADER);
        lines.add(entry);
        lines.add("PROCEDURE DIVISION.");
        return new Case(name, join(lines), TEST_LINE, 8 + entry.indexOf(marker), messagePart);
    }

    /** Statements on lines 10 and following (the construct is on line 10 + lineOffset). */
    private static Case proc(String name, String marker, String messagePart, int lineOffset, String... statements) {
        List<String> lines = new ArrayList<>(HEADER);
        lines.add("PROCEDURE DIVISION.");
        lines.addAll(List.of(statements));
        String target = statements[lineOffset];
        return new Case(name, join(lines), PROC_LINE + lineOffset, 8 + target.indexOf(marker), messagePart);
    }

    private static Case proc(String name, String statement, String marker, String messagePart) {
        return proc(name, marker, messagePart, 0, statement);
    }

    static Stream<Arguments> cases() {
        List<Case> cases = new ArrayList<>(List.of(
                // source format and lexical
                new Case("compiler directive", join(HEADER) + "       >>IF A DEFINED\n", TEST_LINE, 8, "Compiler directives"),
                data("numeric literal over 18 digits", "01 B PIC 9 VALUE 1234567890123456789.", "1234", "18 digits"),
                // PIC
                data("edited PIC", "01 B PIC ZZ9.", "ZZ9", "'Z'"),
                data("edited PIC currency", "01 B PIC $$9.", "$$9", "'$'"),
                data("misplaced S", "01 B PIC 9S.", "9S", "'S'"),
                data("second V", "01 B PIC 9V9V9.", "9V9V9", "'V'"),
                data("X mixed with 9", "01 B PIC X9.", "X9", "mixing 'X'"),
                data("PIC over 18 digits", "01 B PIC 9(19).", "9(19)", "18"),
                // divisions and sections
                new Case("INPUT-OUTPUT SECTION", join(List.of("IDENTIFICATION DIVISION.", "PROGRAM-ID. T.",
                        "ENVIRONMENT DIVISION.", "INPUT-OUTPUT SECTION.")), 4, 8, "INPUT-OUTPUT SECTION"),
                new Case("FILE SECTION", join(List.of("IDENTIFICATION DIVISION.", "PROGRAM-ID. T.", "DATA DIVISION.",
                        "FILE SECTION.")), 4, 8, "FILE SECTION"),
                data("LINKAGE SECTION", "LINKAGE SECTION.", "LINKAGE", "LINKAGE SECTION"),
                // data entries
                data("level 66", "66 R RENAMES N.", "66", "Level 66"),
                data("VALUE ALL on a decimal item", "01 T PIC 9V9 VALUE ALL '1'.", "VALUE", "VALUE ALL"),
                data("OCCURS", "01 T PIC 9 OCCURS 3.", "OCCURS", "OCCURS"),
                data("REDEFINES", "01 T REDEFINES N PIC 9(3).", "REDEFINES", "REDEFINES"),
                data("COMP", "01 T PIC 9 COMP.", "COMP", "COMP"),
                data("COMP-3", "01 T PIC 9 COMP-3.", "COMP-3", "COMP-3"),
                data("BINARY", "01 T PIC 9 USAGE BINARY.", "BINARY", "BINARY"),
                data("RENAMES", "66 R RENAMES G.", "66", "Level 66"),
                data("VALUE on group", "01 H VALUE SPACES. 05 HC PIC X.", "VALUE", "VALUE on a group"),
                data("level 77 as a group", "77 H. 05 HC PIC X.", "05", "Level 77"),
                data("numeric HIGH-VALUES", "01 T PIC 9 VALUE HIGH-VALUES.", "VALUE", "HIGH-VALUES"),
                data("COPY", "COPY MEMBERS.", "COPY", "COPY"),
                // procedure division structure
                proc("SECTION", "MAIN SECTION.", "MAIN", "SECTION"),
                new Case("PROCEDURE DIVISION USING", join(List.of("IDENTIFICATION DIVISION.", "PROGRAM-ID. T.",
                        "PROCEDURE DIVISION USING N.")), 3, 27, "USING"),
                new Case("PROCEDURE DIVISION RETURNING", join(List.of("IDENTIFICATION DIVISION.", "PROGRAM-ID. T.",
                        "PROCEDURE DIVISION RETURNING N.")), 3, 27, "RETURNING"),
                // statements and phrases
                proc("REMAINDER ROUNDED", "DIVIDE 2 INTO N GIVING N REMAINDER N ROUNDED.", "ROUNDED", "ROUNDED after REMAINDER"),
                proc("** 0 with ON SIZE ERROR", "COMPUTE N = N ** 0 ON SIZE ERROR CONTINUE.", "N ** 0", "exponent 0"),
                proc("in a size error branch", "ADD 1 TO N ON SIZE ERROR GO TO P1.", "GO", "GO TO"),
                proc("INITIALIZE of a FILLER too", "INITIALIZE G WITH FILLER.", "WITH", "WITH FILLER"),
                proc("INITIALIZE FILLER", "INITIALIZE G FILLER.", "FILLER", "WITH FILLER"),
                proc("INITIALIZE to VALUE", "INITIALIZE G ALL TO VALUE.", "ALL", "TO VALUE"),
                proc("INITIALIZE category to VALUE", "INITIALIZE G N NUMERIC TO VALUE.", "NUMERIC", "TO VALUE"),
                proc("INITIALIZE TO VALUE", "INITIALIZE G TO VALUE.", "TO", "TO VALUE"),
                proc("INITIALIZE to DEFAULT", "INITIALIZE G TO DEFAULT.", "TO", "TO DEFAULT"),
                proc("INITIALIZE DEFAULT", "INITIALIZE G DEFAULT.", "DEFAULT", "TO DEFAULT"),
                proc("INITIALIZE THEN", "INITIALIZE G THEN TO DEFAULT.", "THEN", "THEN"),
                proc("REPLACING THEN", "INITIALIZE G REPLACING NUMERIC BY 1 THEN TO DEFAULT.", "THEN", "THEN"),
                proc("REPLACING ALPHABETIC", "INITIALIZE G REPLACING NUMERIC BY 1 ALPHABETIC BY 'A'.", "ALPHABETIC",
                        "REPLACING ALPHABETIC"),
                proc("REPLACING NUMERIC-EDITED", "INITIALIZE G REPLACING NUMERIC-EDITED BY 1.", "NUMERIC-", "NUMERIC-EDITED"),
                proc("a category twice", "INITIALIZE G REPLACING NUMERIC BY 1 NUMERIC BY 2.", "NUMERIC BY 2", "NUMERIC twice"),
                proc("text into a number", "INITIALIZE G REPLACING NUMERIC BY '1'.", "INIT", "Alphanumeric-to-numeric MOVE into GC"),
                proc("a decimal into text", "INITIALIZE X REPLACING ALPHANUMERIC BY 1.5.", "INIT", "Numeric-to-alphanumeric MOVE into X"),
                proc("HIGH-VALUES into a number", "INITIALIZE G REPLACING NUMERIC BY HIGH-VALUES.", "HIGH", "HIGH-VALUES"),
                proc("a group as value", "INITIALIZE X REPLACING ALPHANUMERIC BY G.", "G.", "Group item G"),
                proc("a function as value", "INITIALIZE N REPLACING NUMERIC BY FUNCTION ABS(1).", "FUNCTION", "FUNCTION"),
                proc("INITIALIZE of a subscripted item", "INITIALIZE N(1).", "(", "Subscripts"),
                proc("EXIT PARAGRAPH", "EXIT PARAGRAPH.", "EXIT", "EXIT PARAGRAPH"),
                proc("EXIT SECTION", "EXIT SECTION.", "EXIT", "EXIT SECTION"),
                proc("EXIT PROGRAM", "EXIT PROGRAM.", "EXIT", "EXIT PROGRAM"),
                proc("EXIT PERFORM", "EXIT", "EXIT PERFORM is", 1, "PERFORM 2 TIMES", "EXIT PERFORM", "END-PERFORM."),
                proc("EXIT PERFORM CYCLE", "EXIT", "EXIT PERFORM CYCLE", 1, "PERFORM 2 TIMES", "EXIT PERFORM CYCLE",
                        "END-PERFORM."),
                proc("EXIT alone in a WHEN", "WHEN 1", "in front of the next WHEN", 1, "EVALUATE N", "WHEN 1 EXIT",
                        "WHEN 2 DISPLAY N."),
                proc("EXIT at the end of a WHEN", "WHEN 1", "in front of the next WHEN", 1, "EVALUATE N",
                        "WHEN 1 DISPLAY N EXIT", "WHEN OTHER DISPLAY N."),
                proc("EXIT in the last WHEN of an inner EVALUATE", "WHEN 1", "in front of the next WHEN", 1, "EVALUATE N",
                        "WHEN 1 EVALUATE N WHEN 5 EXIT END-EVALUATE", "WHEN OTHER DISPLAY N."),
                proc("EXIT behind an inner EVALUATE with an empty WHEN", "WHEN 1", "empty WHEN", 1, "EVALUATE N",
                        "WHEN 1 EVALUATE N WHEN 5 END-EVALUATE EXIT", "END-EVALUATE."),
                proc("second program", "IDENT", "second program", 2, "DISPLAY N.", "END PROGRAM T.",
                        "IDENTIFICATION DIVISION.", "PROGRAM-ID. U."),
                proc("second program, short", "PROGRAM-ID", "second program", 1, "END PROGRAM T.", "PROGRAM-ID. U."),
                proc("second program, no period", "ID", "second program", 1, "END PROGRAM T", "ID DIVISION."),
                proc("nested program", "IDENT", "second program", 1, "DISPLAY N.", "IDENTIFICATION DIVISION.", "PROGRAM-ID. U."),
                proc("FUNCTION", "COMPUTE N = FUNCTION ABS(N).", "FUNCTION", "FUNCTION"),
                proc("abbreviation after a parenthesis", "IF (N = 1) OR 2 CONTINUE END-IF.", "2 ", "Abbreviated"),
                proc("operator in a list of values", "IF N = (1 OR > 2) CONTINUE END-IF.", "> 2", "Abbreviated"),
                proc("NOT ZERO", "IF NOT ZERO = N CONTINUE END-IF.", "NOT", "ZERO"),
                proc("PERFORM THRU", "PERFORM P1 THRU P2.", "THRU", "THRU"),
                proc("PERFORM THROUGH", "PERFORM P1 THROUGH P2.", "THROUGH", "THROUGH"),
                proc("WITH TEST AFTER", "PERFORM P1 WITH TEST AFTER UNTIL N > 1.", "WITH", "TEST AFTER"),
                proc("VARYING AFTER", "PERFORM P1 VARYING N FROM 1 BY 1 UNTIL N > 2 AFTER N", "AFTER", "AFTER"),
                proc("ACCEPT FROM", "ACCEPT N FROM DATE.", "FROM", "ACCEPT FROM"),
                proc("DISPLAY UPON", "DISPLAY N UPON CONSOLE.", "UPON", "DISPLAY UPON"),
                proc("MOVE CORRESPONDING", "MOVE CORRESPONDING G TO G.", "CORRESPONDING", "CORRESPONDING"),
                proc("qualified name", "MOVE GC OF G TO N.", "OF", "Qualified"),
                proc("subscript", "DISPLAY N(1).", "(", "Subscripts"),
                proc("subscript behind a space", "DISPLAY N (1).", "(", "Subscripts"),
                proc("reference modification behind a space", "IF X (1:2) = 'AB' CONTINUE END-IF.", "(", "Subscripts"),
                proc("IS NUMERIC", "IF X IS NUMERIC CONTINUE END-IF.", "NUMERIC", "IS NUMERIC"),
                proc("NOT NUMERIC in parentheses", "IF N = 1 OR (X NOT NUMERIC) CONTINUE END-IF.", "NUMERIC", "IS NUMERIC"),
                proc("NOT in front of a class condition", "IF NOT X ALPHABETIC CONTINUE END-IF.", "ALPHABETIC", "IS ALPHABETIC"),
                proc("ALPHABETIC-LOWER", "PERFORM P1 UNTIL (X ALPHABETIC-LOWER).", "ALPHABETIC", "IS ALPHABETIC-LOWER"),
                proc("class condition in WHEN", "EVALUATE N WHEN NUMERIC CONTINUE.", "NUMERIC", "IS NUMERIC"),
                proc("NOT class condition in WHEN", "EVALUATE N WHEN NOT NUMERIC CONTINUE.", "NUMERIC", "IS NUMERIC"),
                proc("IS class condition in WHEN", "EVALUATE N WHEN IS NOT NUMERIC CONTINUE.", "NUMERIC", "IS NUMERIC"),
                proc("class condition as subject", "EVALUATE X NUMERIC WHEN TRUE CONTINUE.", "NUMERIC", "IS NUMERIC"),
                proc("STOP literal", "STOP 'WAIT'.", "'WAIT'", "STOP literal"),
                proc("ZERO as an addend", "ADD N ZERO GIVING N.", "ZERO", "ZERO as an operand"),
                proc("ZEROES as a minuend", "SUBTRACT N FROM ZEROES GIVING N.", "ZEROES", "ZEROES as an operand"),
                proc("ACCEPT MESSAGE COUNT", "ACCEPT N MESSAGE COUNT.", "MESSAGE", "MESSAGE COUNT"),
                proc("ACCEPT COUNT", "ACCEPT N COUNT.", "COUNT", "MESSAGE COUNT"),
                proc("numeric paragraph", "10", "numeric paragraph name 10", 1, "DISPLAY N.", "10.", "DISPLAY N."),
                proc("numeric section", "00", "numeric paragraph name 00", 1, "DISPLAY N.", "00 SECTION 50.", "P1."),
                proc("PERFORM of a numeric paragraph", "10", "numeric paragraph name 10", 0, "PERFORM 10.", "10.", "DISPLAY N."),
                proc("REPLACE statement", "REPLACE ==A== BY ==B==.", "REPLACE", "REPLACE statement"),
                proc("DECLARATIVES", "DECLARATIVES.", "DECLARATIVES", "DECLARATIVES"),
                data("IS EXTERNAL", "01 E PIC X IS EXTERNAL.", "EXTERNAL", "EXTERNAL"),
                data("TRAILING without SIGN", "01 E PIC S9 TRAILING SEPARATE.", "TRAILING", "SIGN clause"),
                data("duplicate item", "01 E. 05 GC PIC 9.", "GC", "Duplicate data name GC (first declared at line 8)"),
                // validator
                proc("duplicate paragraph", "P2.", "Duplicate paragraph name P2", 3, "DISPLAY N.", "P2.", "DISPLAY N.",
                        "P2.", "DISPLAY N."),
                proc("LINE-COUNTER", "DISPLAY LINE-COUNTER.", "LINE-COUNTER", "special register LINE-COUNTER"),
                proc("RETURN-CODE", "MOVE 8 TO RETURN-CODE.", "RETURN-CODE", "special register RETURN-CODE"),
                proc("RETURN-CODE in a condition", "IF RETURN-CODE > 4 CONTINUE END-IF.", "RETURN-CODE", "register"),
                proc("TALLY", "ADD 1 TO TALLY.", "TALLY", "special register TALLY"),
                proc("group item misuse", "MOVE G TO N.", "G ", "Group item G"),
                proc("recursive PERFORM", "PERFORM P1.", "Recursive PERFORM", 2, "STOP RUN.", "P1.", "PERFORM P1."),
                proc("non-integer exponent", "COMPUTE N = 2 ** 0.5.", "0.5", "exponent"),
                proc("alphanumeric-to-numeric MOVE", "MOVE X TO N.", "MOVE", "Alphanumeric-to-numeric MOVE"),
                proc("signed numeric-to-alphanumeric MOVE", "MOVE -1 TO X.", "MOVE", "Numeric-to-alphanumeric MOVE"),
                proc("alphanumeric vs numeric comparison", "IF X = N CONTINUE END-IF.", "X =", "Comparing"),
                proc("sign test on alphanumeric", "IF X IS POSITIVE CONTINUE END-IF.", "X IS", "sign condition")));
        for (String verb : List.of("GO", "ALTER", "STRING", "UNSTRING", "INSPECT", "CALL", "COPY", "OPEN",
                "CLOSE", "READ", "WRITE", "REWRITE", "DELETE", "START", "SEARCH", "SET", "USE", "SEND", "RECEIVE",
                "ENABLE", "DISABLE", "SUPPRESS", "EXHIBIT", "TRANSFORM", "UNLOCK")) {
            cases.add(proc(verb + " statement", verb, verb, 1, "DISPLAY N", "   " + verb + " SOMETHING."));
        }
        return cases.stream().map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void isRejectedAsUnsupported(Case c) {
        Throwable t = catchThrowable(() -> {
            Program p = new FrontEnd().parse(c.source());
            new Validator().validate(p);
        });
        assertThat(t).as(c.name()).isExactlyInstanceOf(UnsupportedFeatureException.class);
        UnsupportedFeatureException e = (UnsupportedFeatureException) t;
        assertThat(e.getMessage()).as(c.name()).contains(c.messagePart());
        assertThat(e.line()).as(c.name() + ": " + e.getMessage()).isEqualTo(c.line());
        assertThat(e.column()).as(c.name() + ": " + e.getMessage()).isEqualTo(c.column());
    }
}
