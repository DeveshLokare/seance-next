package dev.seance.core.source;

import java.util.ArrayList;
import java.util.List;

import dev.seance.core.ParseException;

/**
 * Removes inline comments ({@code *>}) and joins continuation lines to the line they continue (probes S8 to S8c and
 * S12). It follows alphanumeric literals across lines, because both depend on whether a literal is open.
 */
final class LineAssembler {

    /** Characters in the Code_Area (columns 8 to 72). */
    private static final int CODE_WIDTH = 65;

    private final List<NormalizedLine> out = new ArrayList<>();

    private StringBuilder code;
    private List<NormalizedLine.Segment> segments;
    /** The delimiter of the literal that is open at the end of {@link #code}, or 0. */
    private char open;
    /** Length of the last physical line, without its inline comment. */
    private int lastWidth;

    /** Starts a new line. {@code column} is the original column of the first character of {@code text}. */
    void line(String text, int line, int column) {
        flush();
        open = 0;
        String kept = scan(text, 0);
        if (kept.isBlank()) {
            return;
        }
        code = new StringBuilder(kept);
        segments = new ArrayList<>(List.of(new NormalizedLine.Segment(0, line, column)));
        lastWidth = kept.length();
    }

    /** A line with {@code -} in column 7. A blank one has no effect; without a line to continue it is ordinary. */
    void continuation(String text, int line, int column) {
        if (text.isBlank()) {
            return;
        }
        if (code == null) {
            line(text, line, column);
            return;
        }
        int start = 0;
        while (text.charAt(start) == ' ') {
            start++;
        }
        char first = text.charAt(start);
        if (open != 0) {
            if (first != open) {
                throw new ParseException("The literal continued from the line above must start again with " + open,
                        line, column + start);
            }
            code.append(" ".repeat(Math.max(0, CODE_WIDTH - lastWidth)));
            append(text, start + 1, 0, line, column);
            return;
        }
        boolean afterLiteral = isQuote(first) && code.charAt(code.length() - 1) == first;
        if (afterLiteral && lastWidth == CODE_WIDTH && start + 1 < text.length() && text.charAt(start + 1) == first) {
            // The quote in column 72 and the second quote here are one quote character inside the literal.
            open = first;
            append(text, start + 1, 1, line, column);
            return;
        }
        code.setLength(trimmedLength());
        if (isQuote(first) && code.charAt(code.length() - 1) == first) {
            code.append(' '); // two literals, not a doubled quote
        }
        append(text, start, 0, line, column);
    }

    /** Appends {@code text} from {@code from}; its first {@code known} characters are not looked at. */
    private void append(String text, int from, int known, int line, int column) {
        String kept = text.substring(0, from) + scan(text.substring(from), known);
        segments.add(new NormalizedLine.Segment(code.length(), line, column + from));
        code.append(kept, from, kept.length());
        lastWidth = kept.length();
    }

    /** Updates {@link #open} over {@code text} and returns the text without its inline comment. */
    private String scan(String text, int from) {
        for (int i = from; i < text.length(); i++) {
            char c = text.charAt(i);
            if (open != 0) {
                if (c == open) {
                    open = 0; // the first of a doubled quote closes, the second opens again
                }
            } else if (isQuote(c)) {
                open = c;
            } else if (c == '*' && i + 1 < text.length() && text.charAt(i + 1) == '>') {
                return text.substring(0, i);
            }
        }
        return text;
    }

    private int trimmedLength() {
        int length = code.length();
        while (length > 1 && code.charAt(length - 1) == ' ') {
            length--;
        }
        return length;
    }

    private static boolean isQuote(char c) {
        return c == '\'' || c == '"';
    }

    private void flush() {
        if (code != null) {
            out.add(new NormalizedLine(code.toString(), segments));
            code = null;
        }
    }

    List<NormalizedLine> lines() {
        flush();
        return List.copyOf(out);
    }
}
