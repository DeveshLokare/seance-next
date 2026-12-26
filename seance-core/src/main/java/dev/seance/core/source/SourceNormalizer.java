package dev.seance.core.source;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.seance.core.ParseException;
import dev.seance.core.SeanceException;
import dev.seance.core.UnsupportedFeatureException;

/**
 * Converts COBOL source into code lines (Req 4, and coverage-and-syntax Req 4).
 *
 * <ul>
 *   <li>The source starts in fixed format; {@code >>SOURCE FORMAT IS FREE} or {@code FIXED}, on a line of its own,
 *       switches.</li>
 *   <li>Fixed format: columns 1-6 (sequence area) and everything after column 72 are discarded. Column 7 is the
 *       indicator: {@code * / D d} mark comment lines, {@code -} continues the line before, a space is a normal
 *       line, anything else is an error. Lines shorter than 7 characters are blank. Any tab character is rejected
 *       at its exact position.</li>
 *   <li>Free format: code may start in column 1, and a tab counts as a space.</li>
 *   <li>Inline comments and blank lines are dropped in both formats.</li>
 * </ul>
 */
public final class SourceNormalizer {

    /** GnuCOBOL cuts longer free-format lines. */
    private static final int MAX_FREE_LINE = 512;
    private static final Pattern FORMAT = Pattern.compile(
            ">>\\s*SOURCE(?:\\s+FORMAT)?(?:\\s+IS)?\\s+(FREE|FIXED)\\s*(?:\\*>.*)?", Pattern.CASE_INSENSITIVE);
    private static final Pattern DEBUG_DIRECTIVE = Pattern.compile(">>D(?:\\s.*)?", Pattern.CASE_INSENSITIVE);
    private static final String FREE_HINT = ". For free-format source, put >>SOURCE FORMAT IS FREE on the first line";

    private static final int INDICATOR_INDEX = 6;  // column 7
    private static final int CODE_START_INDEX = 7; // column 8
    private static final int CODE_END_INDEX = 72;  // exclusive: column 72 is the last code column

    /** Lines normalized before the first error, and that error (null when there is none). */
    public record Result(List<NormalizedLine> lines, SeanceException error) {
    }

    public List<NormalizedLine> normalize(String source) {
        Result r = normalizePartial(source);
        if (r.error() != null) {
            throw r.error();
        }
        return r.lines();
    }

    /**
     * Normalizes up to the first error and returns it instead of throwing, so that the FrontEnd can
     * report an earlier parser error first (Req 19.6).
     */
    public Result normalizePartial(String source) {
        LineAssembler result = new LineAssembler();
        boolean free = false;
        int lineNumber = 0;
        int start = 0;
        int length = source.length();
        while (start <= length) {
            int end = start;
            while (end < length && source.charAt(end) != '\n' && source.charAt(end) != '\r') {
                end++;
            }
            lineNumber++;
            String line = source.substring(start, end);
            try {
                Boolean switched = directive(line, lineNumber, free);
                if (switched != null) {
                    free = switched;
                } else if (free) {
                    freeLine(line, lineNumber, result);
                } else {
                    fixedLine(line, lineNumber, result);
                }
            } catch (SeanceException e) {
                return new Result(result.lines(), e);
            }

            if (end >= length) {
                break;
            }
            // Consume the line terminator: \r\n, \n, or \r.
            if (source.charAt(end) == '\r' && end + 1 < length && source.charAt(end + 1) == '\n') {
                start = end + 2;
            } else {
                start = end + 1;
            }
            if (start == length) {
                break; // a trailing terminator does not start a new line
            }
        }
        return new Result(result.lines(), null);
    }

    /**
     * Handles a line that starts with {@code >>}.
     *
     * @return whether the source is in free format from here on, or null when the line is not a directive
     */
    private static Boolean directive(String line, int lineNumber, boolean free) {
        int start = 0;
        while (start < line.length() && line.charAt(start) == ' ') {
            start++;
        }
        if (!free && start < INDICATOR_INDEX && !line.startsWith(">>", start) && line.length() > INDICATOR_INDEX) {
            start = INDICATOR_INDEX; // behind a sequence number
            while (start < line.length() && line.charAt(start) == ' ') {
                start++;
            }
        }
        if (!line.startsWith(">>", start)) {
            return null;
        }
        String text = line.substring(start).strip();
        Matcher format = FORMAT.matcher(text);
        if (format.matches()) {
            return format.group(1).equalsIgnoreCase("FREE");
        }
        if (free && DEBUG_DIRECTIVE.matcher(text).matches()) {
            return true;
        }
        if (!free && start < INDICATOR_INDEX) {
            return null; // the sequence area may hold anything
        }
        throw new UnsupportedFeatureException("Compiler directive",
                "Compiler directives other than >>SOURCE FORMAT IS FREE or FIXED are not supported",
                lineNumber, start + 1);
    }

    private static void freeLine(String line, int lineNumber, LineAssembler out) {
        if (line.length() > MAX_FREE_LINE) {
            throw new UnsupportedFeatureException("Free-format line over 512 characters",
                    "Free-format lines over " + MAX_FREE_LINE + " characters are not supported", lineNumber,
                    MAX_FREE_LINE + 1);
        }
        out.line(line.replace('\t', ' '), lineNumber, 1);
    }

    private static void fixedLine(String line, int lineNumber, LineAssembler out) {
        int tab = line.indexOf('\t');
        // A tab in the sequence area precedes the indicator in source order.
        if (tab >= 0 && tab < INDICATOR_INDEX) {
            throw tabError(lineNumber, tab);
        }
        if (line.length() <= INDICATOR_INDEX) {
            return; // shorter than 7 characters: blank line
        }
        char indicator = line.charAt(INDICATOR_INDEX);
        switch (indicator) {
            case '*', '/', 'D', 'd' -> {
                if (tab >= 0) {
                    throw tabError(lineNumber, tab);
                }
                return; // comment or debug line
            }
            case ' ', '-' -> {
                // code
            }
            case '\t' -> throw tabError(lineNumber, INDICATOR_INDEX);
            default -> throw new ParseException(
                    "Invalid indicator character '" + printable(indicator)
                            + "' in column 7; expected a space, '*', '/', 'D' or '-'" + FREE_HINT,
                    lineNumber, INDICATOR_INDEX + 1);
        }
        if (tab >= 0) {
            throw tabError(lineNumber, tab);
        }
        String code = line.length() <= CODE_START_INDEX ? ""
                : line.substring(CODE_START_INDEX, Math.min(line.length(), CODE_END_INDEX));
        if (indicator == '-') {
            out.continuation(code, lineNumber, CODE_START_INDEX + 1);
        } else if (!code.isBlank()) {
            out.line(code, lineNumber, CODE_START_INDEX + 1);
        }
    }

    private static ParseException tabError(int lineNumber, int index) {
        return new ParseException(
                "Tab characters are not allowed in fixed-format source; use spaces", lineNumber, index + 1);
    }

    static String printable(char c) {
        if (c < 0x20 || c == 0x7f) {
            return String.format("\\u%04x", (int) c);
        }
        return String.valueOf(c);
    }
}
