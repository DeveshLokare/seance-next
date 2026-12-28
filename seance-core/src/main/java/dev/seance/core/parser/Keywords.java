package dev.seance.core.parser;

import java.util.Set;

/** COBOL words with a fixed meaning in the supported subset. None of them can name a data item or paragraph. */
final class Keywords {

    private Keywords() {
    }

    static final Set<String> SUPPORTED_VERBS = Set.of(
            "MOVE", "ADD", "SUBTRACT", "MULTIPLY", "DIVIDE", "COMPUTE", "IF", "PERFORM",
            "DISPLAY", "ACCEPT", "STOP", "GOBACK", "CONTINUE", "SET", "EVALUATE",
            "INITIALIZE", "EXIT");

    /** Req 16.2: statements outside the subset that are rejected as unsupported. */
    static final Set<String> UNSUPPORTED_VERBS = Set.of(
            "GO", "ALTER", "STRING", "UNSTRING", "INSPECT", "CALL", "COPY", "OPEN", "CLOSE",
            "READ", "WRITE", "REWRITE", "DELETE", "START", "SEARCH", "SORT", "MERGE",
            "RELEASE", "RETURN", "CANCEL", "GENERATE", "INITIATE", "TERMINATE", "SUPPRESS", "USE",
            "ENABLE", "DISABLE", "SEND", "RECEIVE", "PURGE", "UNLOCK", "COMMIT", "ROLLBACK", "ENTRY", "EXHIBIT", "TRANSFORM");

    static final Set<String> IGNORABLE_ID_PARAGRAPHS = Set.of(
            "AUTHOR", "INSTALLATION", "DATE-WRITTEN", "DATE-COMPILED", "SECURITY", "REMARKS");

    static final Set<String> FIGURATIVE_ZERO = Set.of("ZERO", "ZEROS", "ZEROES");
    static final Set<String> FIGURATIVE_SPACE = Set.of("SPACE", "SPACES");

    /** Figurative constants outside the subset. */
    static final Set<String> UNSUPPORTED_FIGURATIVES = Set.of(
            "NULL", "NULLS");
    /** The remaining figurative constants; ALL is followed by a literal or another constant. */
    static final Set<String> OTHER_FIGURATIVES = Set.of(
            "HIGH-VALUE", "HIGH-VALUES", "LOW-VALUE", "LOW-VALUES", "QUOTE", "QUOTES", "ALL");

    /** USAGE values other than DISPLAY. */
    static final Set<String> UNSUPPORTED_USAGES = Set.of(
            "COMP", "COMP-1", "COMP-2", "COMP-3", "COMP-4", "COMP-5", "COMP-6", "COMP-X",
            "COMPUTATIONAL", "COMPUTATIONAL-1", "COMPUTATIONAL-2", "COMPUTATIONAL-3", "COMPUTATIONAL-4",
            "COMPUTATIONAL-5", "COMPUTATIONAL-6", "COMPUTATIONAL-X",
            "BINARY", "PACKED-DECIMAL", "INDEX", "POINTER", "FLOAT-SHORT", "FLOAT-LONG", "NATIONAL");

    /** Data description clauses outside the subset (besides OCCURS and REDEFINES, named explicitly). */
    static final Set<String> UNSUPPORTED_DATA_CLAUSES = Set.of(
            "OCCURS", "REDEFINES", "RENAMES", "JUSTIFIED", "JUST", "BLANK", "SIGN", "SYNCHRONIZED", "SYNC",
            "EXTERNAL", "GLOBAL", "BASED", "ANY");

    /** Arithmetic scope terminators; they are optional. */
    static final Set<String> ARITHMETIC_END_WORDS = Set.of(
            "END-ADD", "END-SUBTRACT", "END-MULTIPLY", "END-DIVIDE", "END-COMPUTE");

    /** The categories that INITIALIZE can name; only the first two are supported. */
    static final Set<String> CATEGORIES = Set.of("NUMERIC", "ALPHANUMERIC", "ALPHABETIC", "NUMERIC-EDITED",
            "ALPHANUMERIC-EDITED", "NATIONAL", "NATIONAL-EDITED");

    /** The words of a class condition ({@code A IS NUMERIC}). */
    static final Set<String> CLASSES = Set.of("NUMERIC", "ALPHABETIC", "ALPHABETIC-LOWER", "ALPHABETIC-UPPER");

    private static final Set<String> OTHER_RESERVED = Set.of(
            "TO", "FROM", "BY", "INTO", "GIVING", "ROUNDED", "REMAINDER", "ON", "SIZE", "ERROR",
            "NOT", "ELSE", "THEN", "END-IF", "END-PERFORM", "END-ADD", "END-SUBTRACT", "END-MULTIPLY",
            "END-DIVIDE", "END-COMPUTE", "END-EVALUATE", "END-STRING", "END-UNSTRING", "END-SEARCH",
            "END-CALL", "END-READ", "END-WRITE", "END-DISPLAY", "END-ACCEPT", "END-DELETE", "END-REWRITE",
            "END-RETURN", "END-START", "WHEN", "ALSO", "OTHER", "AT", "INVALID",
            "UNTIL", "VARYING", "TIMES", "WITH", "TEST", "BEFORE", "AFTER", "THRU", "THROUGH",
            "NO", "ADVANCING", "UPON", "AND", "OR", "IS", "EQUAL", "GREATER", "LESS", "THAN",
            "POSITIVE", "NEGATIVE", "ZERO", "ZEROS", "ZEROES", "SPACE", "SPACES", "FUNCTION", "RUN",
            "CORRESPONDING", "CORR", "ALL", "HIGH-VALUE", "HIGH-VALUES", "LOW-VALUE", "LOW-VALUES",
            "QUOTE", "QUOTES", "NULL", "NULLS", "OF", "IN", "DIVISION", "SECTION", "PIC", "PICTURE",
            "VALUE", "VALUES", "USAGE", "OCCURS", "REDEFINES", "FILLER", "IDENTIFICATION", "ENVIRONMENT",
            "DATA", "PROCEDURE", "WORKING-STORAGE", "NEXT", "SENTENCE", "TRUE", "FALSE", "PROGRAM-ID", "USING", "RETURNING",
            "REPLACING", "DEFAULT", "END", "DECLARATIVES", "REPLACE");

    static boolean isReserved(String word) {
        return SUPPORTED_VERBS.contains(word) || UNSUPPORTED_VERBS.contains(word) || OTHER_RESERVED.contains(word)
                || UNSUPPORTED_USAGES.contains(word) || CATEGORIES.contains(word) || CLASSES.contains(word)
                || UNSUPPORTED_DATA_CLAUSES.contains(word);
    }

    static boolean isVerb(String word) {
        return SUPPORTED_VERBS.contains(word) || UNSUPPORTED_VERBS.contains(word);
    }
}
