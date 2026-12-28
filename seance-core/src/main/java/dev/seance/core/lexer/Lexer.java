package dev.seance.core.lexer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.seance.core.ParseException;
import dev.seance.core.SeanceException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.source.NormalizedLine;

/**
 * Converts Normalized_Lines into positioned tokens (Req 5). Keywords are not recognized here; the
 * parser decides what a WORD means.
 *
 * <p>One context rule: the character string after {@code PIC} / {@code PICTURE} (and an optional
 * {@code IS}) is delivered as a single WORD token holding the whole PIC string, so that symbols such
 * as {@code 9(3)V99} or edited symbols ({@code $ , .}) reach the PicParser intact. A trailing period
 * followed by whitespace or end of line is still a separate PERIOD token.
 */
public final class Lexer {

    public static final int MAX_NUMERIC_DIGITS = 18;

    /** Every token of the source, ending with EOF, and the errors met on the way, in source order. */
    public record LenientResult(List<Token> tokens, List<SeanceException> errors) {
    }

    public List<Token> tokenize(List<NormalizedLine> lines) {
        LenientResult r = tokenizeLenient(lines);
        if (!r.errors().isEmpty()) {
            throw r.errors().get(0);
        }
        return r.tokens();
    }

    /**
     * Tokenizes the whole source and returns the errors instead of throwing, so that the FrontEnd can report an
     * earlier parser error first. A character that starts no token becomes an OPERATOR token that no rule accepts.
     */
    public LenientResult tokenizeLenient(List<NormalizedLine> lines) {
        return tokenizeLenient(lines, false);
    }

    /**
     * @param decimalComma whether {@code 1,5} is one number, as after DECIMAL-POINT IS COMMA. Only a coverage scan sets
     *                     it, to read on behind that unsupported clause.
     */
    public LenientResult tokenizeLenient(List<NormalizedLine> lines, boolean decimalComma) {
        return new Run(lines, decimalComma).run();
    }

    private static final class Run {
        private final List<SeanceException> errors = new ArrayList<>();
        private final List<NormalizedLine> lines;
        private final boolean decimalComma;
        private final List<Token> tokens = new ArrayList<>();
        /** 0 = normal, 1 = after PIC/PICTURE (IS allowed), 2 = after PIC IS. */
        private int picState;
        /** Open parentheses in the current sentence; a comma or semicolon separates nothing inside them. */
        private int parentheses;

        Run(List<NormalizedLine> lines, boolean decimalComma) {
            this.lines = lines;
            this.decimalComma = decimalComma;
        }

        LenientResult run() {
            for (NormalizedLine line : lines) {
                lexLine(line);
            }
            if (tokens.isEmpty()) {
                tokens.add(new Token(TokenType.EOF, "", 1, 1, ""));
            } else {
                Token last = tokens.get(tokens.size() - 1);
                tokens.add(new Token(TokenType.EOF, "", last.line(), last.endColumn(), ""));
            }
            return new LenientResult(List.copyOf(tokens), List.copyOf(errors));
        }

        private void fail(SeanceException e) {
            errors.add(e);
        }

        private void lexLine(NormalizedLine nl) {
            String s = nl.code();
            int n = s.length();
            int i = 0;
            while (i < n) {
                char c = s.charAt(i);
                if (c == ' ') {
                    i++;
                    continue;
                }
                if (picState != 0) {
                    i = lexPicContext(s, i, nl);
                    continue;
                }
                if (isLetter(c) || isDigit(c)) {
                    i = lexWordOrNumber(s, i, nl);
                } else if ((c == '+' || c == '-') && startsNumber(s, i + 1)) {
                    i = lexNumber(s, i, i + 1, nl);
                } else if (c == '.' && startsNumber(s, i) && !joined(s, i)) {
                    i = lexNumber(s, i, i, nl);
                } else if (c == '\'' || c == '"') {
                    i = lexString(s, i, nl);
                } else if (c == '*') {
                    if (i + 1 < n && s.charAt(i + 1) == '*') {
                        add(TokenType.OPERATOR, "**", nl.lineOf(i), nl.columnOf(i), "**");
                        i += 2;
                    } else {
                        add(TokenType.OPERATOR, "*", nl.lineOf(i), nl.columnOf(i), "*");
                        i++;
                    }
                } else if (c == '>' || c == '<') {
                    if (i + 1 < n && (s.charAt(i + 1) == '=' || c == '<' && s.charAt(i + 1) == '>')) {
                        String op = s.substring(i, i + 2);
                        add(TokenType.OPERATOR, op, nl.lineOf(i), nl.columnOf(i), op);
                        i += 2;
                    } else {
                        add(TokenType.OPERATOR, String.valueOf(c), nl.lineOf(i), nl.columnOf(i), String.valueOf(c));
                        i++;
                    }
                } else if (c == '+' || c == '-' || c == '/' || c == '=' || c == '(' || c == ')') {
                    parentheses = Math.max(0, parentheses + (c == '(' ? 1 : c == ')' ? -1 : 0));
                    add(TokenType.OPERATOR, String.valueOf(c), nl.lineOf(i), nl.columnOf(i), String.valueOf(c));
                    i++;
                } else if (c == '.' && (i + 1 == n || endsSentence(s.charAt(i + 1)))) {
                    parentheses = 0;
                    add(TokenType.PERIOD, ".", nl.lineOf(i), nl.columnOf(i), ".");
                    i++;
                } else if (isSeparator(c) && parentheses == 0) {
                    i++; // the same as a space (probe S12)
                } else {
                    fail(new ParseException("Unexpected character '" + printable(c) + "'",
                            nl.lineOf(i), nl.columnOf(i)));
                    add(TokenType.OPERATOR, String.valueOf(c), nl.lineOf(i), nl.columnOf(i), String.valueOf(c));
                    i++;
                }
            }
        }

        /** Whether a number without a sign starts at {@code i}: a digit, or a point and a digit ({@code .5}). */
        private static boolean startsNumber(String s, int i) {
            return i < s.length() && (isDigit(s.charAt(i))
                    || s.charAt(i) == '.' && i + 1 < s.length() && isDigit(s.charAt(i + 1)));
        }

        /** Whether a word, a literal, a parenthesis or another point ends right before {@code i}, as in {@code A.5}. */
        private static boolean joined(String s, int i) {
            return i > 0 && " (=<>*/+-,;".indexOf(s.charAt(i - 1)) < 0;
        }

        /** Whether a period in front of {@code next} is a separator and not part of a number. */
        private static boolean endsSentence(char next) {
            return next == ' ' || isSeparator(next) || isLetter(next);
        }

        /** Handles the optional IS and the PIC character string after PIC/PICTURE. */
        private int lexPicContext(String s, int i, NormalizedLine nl) {
            int n = s.length();
            int end = i;
            while (end < n && s.charAt(end) != ' ') {
                end++;
            }
            String chunk = s.substring(i, end);
            while (!chunk.isEmpty() && isSeparator(chunk.charAt(chunk.length() - 1))) {
                chunk = chunk.substring(0, chunk.length() - 1);
            }
            if (chunk.isEmpty()) {
                return end;
            }
            // A period ending the chunk (followed by whitespace or end of line) is a separator.
            boolean trailingPeriod = chunk.endsWith(".");
            String body = trailingPeriod ? chunk.substring(0, chunk.length() - 1) : chunk;

            if (picState == 1 && body.equalsIgnoreCase("IS")) {
                add(TokenType.WORD, "IS", nl.lineOf(i), nl.columnOf(i), body);
                picState = 2;
            } else {
                if (!body.isEmpty()) {
                    add(TokenType.WORD, body.toUpperCase(Locale.ROOT), nl.lineOf(i), nl.columnOf(i), body);
                }
                picState = 0;
            }
            if (trailingPeriod) {
                add(TokenType.PERIOD, ".", nl.lineOf(i + chunk.length() - 1), nl.columnOf(i + chunk.length() - 1), ".");
                picState = 0;
            }
            return end;
        }

        private int lexWordOrNumber(String s, int start, NormalizedLine nl) {
            int n = s.length();
            int end = start;
            boolean hasLetter = false;
            while (end < n && (isLetter(s.charAt(end)) || isDigit(s.charAt(end)) || s.charAt(end) == '-')) {
                hasLetter |= isLetter(s.charAt(end));
                end++;
            }
            if (!hasLetter) {
                return lexNumber(s, start, start, nl);
            }
            String raw = s.substring(start, end);
            if (raw.endsWith("-")) {
                fail(new ParseException("Invalid word '" + raw + "': a word must not end with a hyphen",
                        nl.lineOf(start), nl.columnOf(start)));
            }
            String word = raw.toUpperCase(Locale.ROOT);
            add(TokenType.WORD, word, nl.lineOf(start), nl.columnOf(start), raw);
            if (word.equals("PIC") || word.equals("PICTURE")) {
                picState = 1;
            }
            return end;
        }

        /** {@code start} is the first character (maybe a sign); {@code digitsStart} the first digit or point. */
        private int lexNumber(String s, int start, int digitsStart, NormalizedLine nl) {
            int n = s.length();
            int i = digitsStart;
            while (i < n && isDigit(s.charAt(i))) {
                i++;
            }
            int digits = i - digitsStart;
            if (i + 1 < n && (s.charAt(i) == '.' || decimalComma && s.charAt(i) == ',') && isDigit(s.charAt(i + 1))) {
                i++;
                int fracStart = i;
                while (i < n && isDigit(s.charAt(i))) {
                    i++;
                }
                digits += i - fracStart;
            }
            String raw = s.substring(start, i);
            if (digits > MAX_NUMERIC_DIGITS) {
                fail(new UnsupportedFeatureException("More than 18 digits",
                        "Numeric literal " + raw + " has " + digits + " digits; at most "
                                + MAX_NUMERIC_DIGITS + " digits are supported",
                        nl.lineOf(start), nl.columnOf(start)));
            }
            add(TokenType.NUMERIC_LITERAL, raw.replace(',', '.'), nl.lineOf(start), nl.columnOf(start), raw);
            return i;
        }

        private int lexString(String s, int start, NormalizedLine nl) {
            char delim = s.charAt(start);
            int n = s.length();
            StringBuilder content = new StringBuilder();
            int i = start + 1;
            while (true) {
                if (i >= n) {
                    fail(new ParseException("Unterminated alphanumeric literal; missing closing " + delim,
                            nl.lineOf(start), nl.columnOf(start)));
                    break;
                }
                char c = s.charAt(i);
                if (c == delim) {
                    if (i + 1 < n && s.charAt(i + 1) == delim) {
                        content.append(delim);
                        i += 2;
                        continue;
                    }
                    i++;
                    break;
                }
                content.append(c);
                i++;
            }
            add(TokenType.ALPHANUMERIC_LITERAL, content.toString(), nl.lineOf(start), nl.columnOf(start),
                    s.substring(start, i));
            return i;
        }

        private void add(TokenType type, String text, int line, int column, String raw) {
            tokens.add(new Token(type, text, line, column, raw));
        }
    }

    private static boolean isSeparator(char c) {
        return c == ',' || c == ';';
    }

    private static boolean isLetter(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static String printable(char c) {
        if (c < 0x20 || c == 0x7f) {
            return String.format("\\u%04x", (int) c);
        }
        return String.valueOf(c);
    }
}
