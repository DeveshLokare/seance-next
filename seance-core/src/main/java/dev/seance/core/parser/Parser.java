package dev.seance.core.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.DataItem;
import dev.seance.core.ast.Program;
import dev.seance.core.coverage.CoverageCollector;
import dev.seance.core.lexer.Token;
import dev.seance.core.lexer.TokenType;

/**
 * Recursive-descent parser for the Supported_Subset (Reqs 8-16). Produces an unvalidated
 * {@link Program}; semantic checks are the Validator's job.
 *
 * <p>A Parser instance parses one token list; {@link #currentToken()} reports where it stopped, which
 * the FrontEnd exception boundary uses to position unexpected internal errors.
 */
public final class Parser {

    private TokenCursor cursor;

    public Program parse(List<Token> tokens) {
        cursor = new TokenCursor(tokens);
        return program();
    }

    /**
     * Parses as {@link #parse} does, but records every unsupported construct and continues after it. A
     * ParseException is recorded too and ends the scan.
     *
     * @return the parts that were understood, or null when the scan ended before the PROCEDURE DIVISION
     */
    Program scan(List<Token> tokens, CoverageCollector coverage) {
        cursor = new TokenCursor(tokens, coverage);
        try {
            return program();
        } catch (ParseException e) {
            if (!cursor.behindCopybook() || cursor.current().type() != TokenType.EOF) { // else the rest is in the copybook
                cursor.stop(e);
            }
        }
        return null;
    }

    /** The token that a scan had reached when an error ended it, or null. */
    Token stoppedAt() {
        return cursor.stoppedAt();
    }

    /** Whether a scan skipped the token at this position as part of an unsupported construct. */
    boolean wasSkipped(int line, int column) {
        return cursor.wasSkipped(line, column);
    }

    /** Whether the token at this position belongs to a comment entry such as AUTHOR. */
    boolean isComment(int line, int column) {
        return cursor.isComment(line, column);
    }

    private Program program() {
        TokenCursor c = cursor;

        Token first = c.peek();
        identificationDivision(c);
        if (c.atWord("ENVIRONMENT")) {
            environmentDivision(c);
        }
        List<DataItem> workingStorage = List.of();
        if (c.atWord("DATA")) {
            workingStorage = dataDivision(c);
        }
        ProcedureParser.Body body = procedureDivision(c);
        if (ProcedureParser.atEndProgram(c)) {
            endProgram(c);
        }
        if (!c.atEof()) {
            throw c.expected("end of source");
        }
        String programId = this.programId;
        return new Program(programId, workingStorage, body.leading(), body.paragraphs(), first.line());
    }

    /** The token the parser was looking at, or null before parsing started. */
    public Token currentToken() {
        return cursor == null ? null : cursor.current();
    }

    private static final Set<String> PROGRAM_ATTRIBUTES = Set.of("INITIAL", "COMMON", "RECURSIVE");

    private String programId;
    /** The program name in the case of the source. */
    private String writtenId;

    /**
     * {@code END PROGRAM name.}, which leaves no trace in the AST. GnuCOBOL compares the name with its case, takes it
     * in quotes too, and does without the period at the end of the source (probe S11b).
     */
    private void endProgram(TokenCursor c) {
        c.advance();
        c.advance();
        Token name = c.peek();
        boolean word = name.type() == TokenType.WORD && !Keywords.isReserved(name.text());
        if (!word && name.type() != TokenType.ALPHANUMERIC_LITERAL) {
            throw c.expected("the program name after END PROGRAM");
        }
        String written = word ? name.raw() : name.text();
        if (!written.equals(writtenId)) {
            throw new ParseException("END PROGRAM " + written + " does not match PROGRAM-ID " + writtenId
                    + (written.equalsIgnoreCase(writtenId) ? "; GnuCOBOL distinguishes upper and lower case here" : ""),
                    name.line(), name.column());
        }
        c.advance();
        if (!c.atEof() && !ProcedureParser.atProgramStart(c)) {
            c.expectPeriod("after END PROGRAM " + written);
        }
        while (c.atPeriod()) {
            c.advance();
        }
        if (ProcedureParser.atProgramStart(c) || c.atWord("PROGRAM-ID") || c.atWord("FUNCTION-ID")) {
            ProcedureParser.secondProgram(c);
        }
        if (!c.atEof()) {
            throw c.expected("the end of the source after END PROGRAM");
        }
    }

    // ------------------------------------------------------------------ IDENTIFICATION

    private void identificationDivision(TokenCursor c) {
        c.expectWord("IDENTIFICATION", "IDENTIFICATION DIVISION");
        c.expectWord("DIVISION", "DIVISION after IDENTIFICATION");
        c.expectPeriod("after IDENTIFICATION DIVISION");
        c.expectWord("PROGRAM-ID", "the PROGRAM-ID paragraph");
        if (c.atPeriod()) {
            c.advance();
        }
        Token name = c.peek();
        if (name.type() != TokenType.WORD || Keywords.isReserved(name.text())) {
            throw c.expected("the program name after PROGRAM-ID");
        }
        c.advance();
        programId = name.text();
        writtenId = name.raw();
        int attribute = c.peek().isWord("IS") ? 1 : 0;
        if (PROGRAM_ATTRIBUTES.contains(c.peek(attribute).text())) {
            report(c, TokenCursor.unsupported(c.peek(attribute), "PROGRAM-ID ... " + c.peek(attribute).text()));
            skipPhrase(c);
        }
        c.expectPeriod("after the program name");

        while (c.peek().type() == TokenType.WORD && Keywords.IGNORABLE_ID_PARAGRAPHS.contains(c.peek().text())) {
            Token header = c.advance();
            c.expectPeriod("after " + header.text());
            // Comment entry: skip everything up to the next header, also text that is no COBOL (probe S25c).
            int from = c.position();
            try {
                while (!c.atEof() && !atIdentificationParagraph(c) && !atDivisionHeader(c)) {
                    c.advance();
                }
            } finally {
                c.markComment(from);
            }
        }
    }

    private static boolean atIdentificationParagraph(TokenCursor c) {
        Token t = c.peek();
        return t.type() == TokenType.WORD && Keywords.IGNORABLE_ID_PARAGRAPHS.contains(t.text())
                && c.peek(1).type() == TokenType.PERIOD;
    }

    private static boolean atDivisionHeader(TokenCursor c) {
        Token t = c.peek();
        return (t.isWord("ENVIRONMENT") || t.isWord("DATA") || t.isWord("PROCEDURE") || t.isWord("IDENTIFICATION"))
                && c.peek(1).isWord("DIVISION");
    }

    // ------------------------------------------------------------------ ENVIRONMENT

    private static void environmentDivision(TokenCursor c) {
        c.advance(); // ENVIRONMENT
        c.expectWord("DIVISION", "DIVISION after ENVIRONMENT");
        c.expectPeriod("after ENVIRONMENT DIVISION");
        if (c.atWord("CONFIGURATION")) {
            c.advance();
            c.expectWord("SECTION", "SECTION after CONFIGURATION");
            c.expectPeriod("after CONFIGURATION SECTION");
            while (!c.atEof() && !atDivisionHeader(c) && !atInputOutput(c)) {
                configurationWord(c);
                c.advance();
            }
        }
        if (atInputOutput(c)) {
            report(c, TokenCursor.unsupported(c.peek(), "INPUT-OUTPUT SECTION", "INPUT-OUTPUT SECTION (file I/O)"));
            skipUntil(c, () -> atDivisionHeader(c));
        }
        if (!atDivisionHeader(c)) {
            throw c.expected("CONFIGURATION SECTION, DATA DIVISION or PROCEDURE DIVISION");
        }
    }

    /**
     * The CONFIGURATION SECTION is skipped, except for the entries that change what a program does (probes S24 to S24c)
     * or that define names it can use (S24d). Each has a word of its own; names of computers and devices do no harm.
     */
    private static void configurationWord(TokenCursor c) {
        Token t = c.peek();
        if (t.type() != TokenType.WORD) {
            return;
        }
        int next = c.peek(1).isWord("IS") ? 2 : 1;
        switch (t.text()) {
            case "DECIMAL-POINT" -> report(c, TokenCursor.unsupported(t, "DECIMAL-POINT IS COMMA"));
            case "SEQUENCE" -> report(c, TokenCursor.unsupported(t, "COLLATING SEQUENCE", "A COLLATING SEQUENCE"));
            case "DEBUGGING" -> report(c, TokenCursor.unsupported(t, "WITH DEBUGGING MODE"));
            case "CONSOLE" -> {
                if (c.peek(next).isWord("CRT")) {
                    report(c, TokenCursor.unsupported(t, "CONSOLE IS CRT"));
                }
            }
            case "NUMERIC" -> {
                if (c.peek(1).isWord("SIGN")) {
                    report(c, TokenCursor.unsupported(t, "NUMERIC SIGN"));
                }
            }
            case "SYMBOLIC" -> {
                report(c, TokenCursor.unsupported(t, "SYMBOLIC CHARACTERS"));
                for (int k = 1; c.peek(k).type() == TokenType.WORD; k++) {
                    c.coverage().uncertain(c.peek(k).text());
                }
            }
            case "ON", "OFF" -> {
                report(c, TokenCursor.unsupported(t, "Switch in SPECIAL-NAMES", "A switch (" + t.text() + " STATUS)"));
                int k = c.peek(1).isWord("STATUS") ? 2 : 1;
                c.coverage().uncertain(c.peek(c.peek(k).isWord("IS") ? k + 1 : k).text());
            }
            case "CLASS" -> c.addClassName(c.peek(1).text());
            default -> {
            }
        }
    }

    /** In a translation the first unsupported construct ends parsing; a coverage scan records it and goes on. */
    private static void report(TokenCursor c, UnsupportedFeatureException e) {
        if (!c.collecting()) {
            throw e;
        }
        c.coverage().unsupported(e);
    }

    /** Skips tokens and forgets nothing: every word in them may be a name that the program uses later. */
    private static void skipUntil(TokenCursor c, BooleanSupplier end) {
        int from = c.position();
        while (!c.atEof() && !end.getAsBoolean()) {
            Token t = c.advance();
            if (t.type() == TokenType.WORD && !Keywords.isReserved(t.text())) {
                c.coverage().uncertain(t.text());
            }
        }
        c.markSkipped(from);
    }

    private static boolean atInputOutput(TokenCursor c) {
        return c.atWord("INPUT-OUTPUT") && c.peek(1).isWord("SECTION");
    }

    // ------------------------------------------------------------------ DATA

    /** Sections that a coverage scan reads like WORKING-STORAGE. */
    private static final Set<String> DATA_ENTRY_SECTIONS = Set.of("FILE", "LINKAGE", "LOCAL-STORAGE");
    private static final Set<String> OTHER_DATA_SECTIONS = Set.of("FILE", "LINKAGE", "LOCAL-STORAGE", "REPORT",
            "SCREEN", "COMMUNICATION");

    private static List<DataItem> dataDivision(TokenCursor c) {
        c.advance(); // DATA
        c.expectWord("DIVISION", "DIVISION after DATA");
        c.expectPeriod("after DATA DIVISION");
        List<DataItem> items = new ArrayList<>();
        boolean seenWorkingStorage = false;
        while (c.peek().type() == TokenType.WORD && c.peek(1).isWord("SECTION")) {
            Token section = c.peek();
            if (!section.isWord("WORKING-STORAGE")) {
                boolean known = OTHER_DATA_SECTIONS.contains(section.text());
                report(c, TokenCursor.unsupported(section, known ? section.text() + " SECTION" : "Unknown section",
                        section.text() + " SECTION"));
                skipUntil(c, c::atPeriod);
                c.expectPeriod("after " + section.text() + " SECTION");
                if (DATA_ENTRY_SECTIONS.contains(section.text())) {
                    items.addAll(new DataDivisionParser(c).entries());
                }
                skipUntil(c, () -> atDivisionHeader(c) || c.peek(1).isWord("SECTION"));
                continue;
            }
            if (seenWorkingStorage) {
                throw new dev.seance.core.ParseException("Duplicate WORKING-STORAGE SECTION",
                        section.line(), section.column());
            }
            seenWorkingStorage = true;
            c.advance();
            c.advance(); // SECTION
            c.expectPeriod("after WORKING-STORAGE SECTION");
            items.addAll(new DataDivisionParser(c).entries());
        }
        return items;
    }

    // ------------------------------------------------------------------ PROCEDURE

    private static void skipPhrase(TokenCursor c) {
        int from = c.position();
        while (!c.atEof() && !c.atPeriod()) {
            c.advance();
        }
        c.markSkipped(from);
    }

    private static ProcedureParser.Body procedureDivision(TokenCursor c) {
        c.expectWord("PROCEDURE", "PROCEDURE DIVISION");
        c.expectWord("DIVISION", "DIVISION after PROCEDURE");
        if (c.atWord("USING")) {
            report(c, TokenCursor.unsupported(c.peek(), "PROCEDURE DIVISION USING"));
            skipPhrase(c);
        }
        if (c.atWord("RETURNING")) {
            report(c, TokenCursor.unsupported(c.peek(), "PROCEDURE DIVISION RETURNING"));
            skipPhrase(c);
        }
        c.expectPeriod("after PROCEDURE DIVISION");
        return new ProcedureParser(c).body();
    }
}
