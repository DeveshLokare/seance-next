package dev.seance.core.translate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes Java source: 4-space indentation, {@code \n} line endings, deterministic wrapping of long
 * lines, and the escaping that keeps arbitrary COBOL text from changing how javac reads the file.
 */
final class SourceWriter {

    private static final int WIDTH = 100;
    private static final String INDENT = "    ";

    private final StringBuilder out = new StringBuilder();
    private int level;

    void line(String text) {
        String prefix = INDENT.repeat(level);
        if (text.startsWith("//") || prefix.length() + text.length() <= WIDTH) {
            out.append(prefix).append(text).append('\n');
            return;
        }
        String rest = text;
        String current = prefix;
        boolean first = true;
        while (true) {
            int limit = WIDTH - current.length();
            int cut = rest.length() <= limit ? -1 : breakPoint(rest, limit);
            if (cut < 0) {
                out.append(current).append(rest).append('\n');
                return;
            }
            out.append(current).append(rest, 0, cut).append('\n');
            rest = rest.substring(cut).stripLeading();
            if (first) {
                current = prefix + INDENT + INDENT;
                first = false;
            }
        }
    }

    void blank() {
        out.append('\n');
    }

    /** Writes {@code header + " {"} and indents. */
    void open(String header) {
        line(header + " {");
        level++;
    }

    void close() {
        level--;
        line("}");
    }

    /** Closes the current block and opens the next one on the same line, as in {@code } else {}. */
    void closeAndOpen(String middle) {
        level--;
        line("} " + middle + " {");
        level++;
    }

    /**
     * Writes a condition, on one line if it fits. Otherwise every alternative gets a line of its own, and one that is
     * still too long is broken in front of its {@code &&} and {@code ||}.
     */
    void condition(String start, List<String> alternatives, String end) {
        String whole = start + String.join(" || ", alternatives) + end;
        if (fits(whole, 0)) {
            line(whole);
            return;
        }
        List<String> lines = new ArrayList<>();
        for (int k = 0; k < alternatives.size(); k++) {
            String text = (k == 0 ? start : "|| ") + alternatives.get(k) + (k == alternatives.size() - 1 ? end : "");
            if (fits(text, k == 0 ? 0 : 2)) {
                lines.add(text);
            } else {
                lines.addAll(atOperators(text, k == 0 ? start.length() : 0));
            }
        }
        line(lines.get(0));
        level += 2;
        lines.subList(1, lines.size()).forEach(this::line);
        level -= 2;
    }

    private boolean fits(String text, int indent) {
        return INDENT.length() * (level + indent) + text.length() <= WIDTH;
    }

    /** Cuts {@code s} in front of each connective that stands outside parentheses and string literals. */
    private static List<String> atOperators(String s, int from) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        int depth = 0;
        boolean inString = false;
        for (int k = from; k < s.length(); k++) {
            char c = s.charAt(k);
            if (inString) {
                if (c == '\\') {
                    k++;
                } else if (c == '"') {
                    inString = false;
                }
            } else if (c == '"') {
                inString = true;
            } else if (c == '(' || c == ')') {
                depth += c == '(' ? 1 : -1;
            } else if (depth == 0 && k > from && (s.startsWith(" && ", k) || s.startsWith(" || ", k))) {
                parts.add(s.substring(start, k));
                start = k + 1;
            }
        }
        parts.add(s.substring(start));
        return parts;
    }

    void indent() {
        level++;
    }

    void dedent() {
        level--;
    }

    @Override
    public String toString() {
        return out.toString();
    }

    /**
     * The last place at or before {@code limit} where a line may be broken: after {@code ", "} or before
     * a {@code .method} that continues a call chain, outside string literals. -1 when there is none.
     */
    private static int breakPoint(String s, int limit) {
        int best = -1;
        boolean inString = false;
        for (int k = 0; k < s.length() && k <= limit; k++) {
            char c = s.charAt(k);
            if (inString) {
                if (c == '\\') {
                    k++;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == ',' && k + 1 < s.length() && s.charAt(k + 1) == ' ' && k + 1 <= limit && k > 0) {
                best = k + 1;
            } else if (c == '.' && k > 0 && s.charAt(k - 1) == ')' && k <= limit) {
                best = k;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ escaping

    /**
     * Makes text safe inside a {@code //} comment: a backslash is doubled, so {@code \u0041} cannot turn
     * into a Unicode escape (JLS 3.3), and control and non-ASCII characters become {@code ?}.
     */
    static String comment(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int k = 0; k < text.length(); k++) {
            char c = text.charAt(k);
            if (c == '\\') {
                sb.append("\\\\");
            } else if (c < 0x20 || c >= 0x7F) {
                sb.append('?');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * A Java string literal, quotes included, for text whose characters are all below 0x100. Unicode
     * escapes are used only for 0x7F to 0xFF, because javac reads them before it tokenizes and
     * {@code \u000a} or {@code \u0022} would break the literal.
     */
    static String javaString(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 2).append('"');
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\t' -> sb.append("\\t");
                case '\n' -> sb.append("\\n");
                case '\f' -> sb.append("\\f");
                case '\r' -> sb.append("\\r");
                default -> {
                    if (c < 0x20) {
                        sb.append('\\').append(String.format("%03o", (int) c));
                    } else if (c < 0x7F) {
                        sb.append(c);
                    } else if (c <= 0xFF) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        throw new IllegalArgumentException("character above 0xFF in a Java string literal: " + (int) c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    /** True when every character is ASCII. */
    static boolean isAscii(String s) {
        return s.chars().allMatch(c -> c < 0x80);
    }

    /** The UTF-8 bytes of {@code s}, one ISO-8859-1 character per byte. */
    static String utf8AsLatin1(String s) {
        return new String(s.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);
    }
}
