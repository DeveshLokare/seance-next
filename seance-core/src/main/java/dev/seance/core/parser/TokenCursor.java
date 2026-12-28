package dev.seance.core.parser;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.DataItem;
import dev.seance.core.coverage.CoverageCollector;
import dev.seance.core.lexer.Token;
import dev.seance.core.lexer.TokenType;

/** Position in the token stream plus the error helpers shared by the parser parts. */
final class TokenCursor {

    private final List<Token> tokens;
    private int pos;
    private final Set<String> conditionNames = new HashSet<>();
    private final Set<String> classNames = new HashSet<>();
    private int fillers;
    /** Null in a translation, where the first error ends parsing. */
    private final CoverageCollector coverage;
    private Token stoppedAt;
    private final Set<Long> skipped = new HashSet<>();
    private final Set<Long> comments = new HashSet<>();
    private Set<String> numericParagraphs;

    TokenCursor(List<Token> tokens) {
        this(tokens, null);
    }

    TokenCursor(List<Token> tokens, CoverageCollector coverage) {
        this.coverage = coverage;
        if (tokens.isEmpty() || tokens.get(tokens.size() - 1).type() != TokenType.EOF) {
            throw new IllegalArgumentException("token list must end with EOF");
        }
        this.tokens = tokens;
    }

    /** The current token. A COPY or REPLACE word is rejected as soon as the parser reaches it (Req 16.3). */
    Token peek() {
        Token t = tokens.get(pos);
        if (t.isWord("COPY") || t.isWord("REPLACE")) {
            throw copy(t);
        }
        return t;
    }

    /** Lookahead without the COPY check; {@code k = 0} is the current token. */
    Token peek(int k) {
        return tokens.get(Math.min(pos + k, tokens.size() - 1));
    }

    Token advance() {
        Token t = peek();
        if (t.type() != TokenType.EOF) {
            pos++;
        }
        return t;
    }

    int position() {
        return pos;
    }

    /** Remembers the tokens from {@code from} up to the current one as a comment, which may hold any text. */
    void markComment(int from) {
        for (int i = from; i < pos; i++) {
            comments.add(position(tokens.get(i).line(), tokens.get(i).column()));
        }
    }

    boolean isComment(int line, int column) {
        return comments.contains(position(line, column));
    }

    /** The numbers in the source that stand where a paragraph or section name does. */
    boolean isNumericParagraph(Token t) {
        if (t.type() != TokenType.NUMERIC_LITERAL) {
            return false;
        }
        if (numericParagraphs == null) {
            numericParagraphs = new HashSet<>();
            for (int i = 1; i + 1 < tokens.size(); i++) {
                if (tokens.get(i).type() == TokenType.NUMERIC_LITERAL && isWhole(tokens.get(i))
                        && tokens.get(i - 1).type() == TokenType.PERIOD
                        && (tokens.get(i + 1).type() == TokenType.PERIOD || tokens.get(i + 1).isWord("SECTION"))) {
                    numericParagraphs.add(tokens.get(i).text());
                }
            }
        }
        return numericParagraphs.contains(t.text());
    }

    private static boolean isWhole(Token number) {
        return number.text().chars().allMatch(ch -> ch >= '0' && ch <= '9');
    }

    /** Position of the current token, for the exception boundary. */
    Token current() {
        return tokens.get(pos);
    }

    boolean atEof() {
        return peek().type() == TokenType.EOF;
    }

    boolean atWord(String word) {
        return peek().isWord(word);
    }

    boolean atOperator(String op) {
        return peek().isOperator(op);
    }

    boolean atPeriod() {
        return peek().type() == TokenType.PERIOD;
    }

    boolean acceptWord(String word) {
        if (atWord(word)) {
            advance();
            return true;
        }
        return false;
    }

    Token expectWord(String word, String expected) {
        if (!atWord(word)) {
            throw expected(expected);
        }
        return advance();
    }

    Token expectPeriod(String context) {
        if (!atPeriod()) {
            throw expected("'.' " + context);
        }
        return advance();
    }

    /** A ParseException at the current token naming what was expected and what was found. */
    ParseException expected(String expected) {
        Token t = peek();
        return expectedAt(t, expected);
    }

    static ParseException expectedAt(Token t, String expected) {
        if (t.type() == TokenType.EOF) {
            return new ParseException("Expected " + expected + " but reached the end of the source",
                    t.line(), t.column());
        }
        return new ParseException("Expected " + expected + " but found " + t.describe(), t.line(), t.column());
    }

    static UnsupportedFeatureException copy(Token t) {
        if (t.isWord("REPLACE")) {
            return unsupported(t, "REPLACE", "The REPLACE statement");
        }
        return new UnsupportedFeatureException("COPY", "COPY is not supported (copybooks are out of scope)",
                t.line(), t.column());
    }

    /** For a construct whose description {@code what} is already short and always the same. */
    static UnsupportedFeatureException unsupported(Token t, String what) {
        return unsupported(t, what, what);
    }

    static UnsupportedFeatureException unsupported(Token t, String construct, String what) {
        return new UnsupportedFeatureException(construct, what + " is not supported", t.line(), t.column());
    }

    /** Level-88 names, declared before the statements that use them. */
    void addConditionName(String name) {
        conditionNames.add(name);
    }

    boolean isConditionName(String word) {
        return conditionNames.contains(word);
    }

    /** The names of CLASS clauses in SPECIAL-NAMES. */
    void addClassName(String name) {
        classNames.add(name);
    }

    boolean isClassName(String word) {
        return classNames.contains(word);
    }

    String nextFillerName() {
        return DataItem.fillerName(++fillers);
    }

    // ------------------------------------------------------------------ coverage scan

    /** Whether a scan skipped a copybook in front of the current token, which may then be the rest of its text. */
    boolean behindCopybook() {
        return coverage != null && coverage.hasCopybookBefore(current().line(), current().column());
    }

    boolean collecting() {
        return coverage != null;
    }

    CoverageCollector coverage() {
        return coverage;
    }

    /** Records {@code e} as the end of the scan and lets every open rule finish without reading more. */
    void stop(ParseException e) {
        if (stoppedAt == null) {
            stoppedAt = tokens.get(pos);
        }
        coverage.stopped(e);
        pos = tokens.size() - 1;
    }

    /** The token that the scan had reached when it was stopped, or null. */
    Token stoppedAt() {
        return stoppedAt;
    }

    /** Remembers that the tokens from {@code from} up to the current one were skipped, not understood. */
    void markSkipped(int from) {
        for (int i = from; i < pos; i++) {
            skipped.add(position(tokens.get(i).line(), tokens.get(i).column()));
        }
    }

    boolean wasSkipped(int line, int column) {
        return skipped.contains(position(line, column));
    }

    private static long position(int line, int column) {
        return (long) line << 32 | column;
    }

    /** Whether a token from {@code from} up to the current one is a name that a skipped construct declared. */
    boolean touchesUncertainName(int from) {
        for (int i = from; i <= pos; i++) {
            if (tokens.get(i).type() == TokenType.WORD && coverage.isUncertain(tokens.get(i).text(), true)) {
                return true;
            }
        }
        return false;
    }

    /** Statement_Text: raw text of tokens [from, to) joined by single spaces. */
    String text(int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to && i < tokens.size(); i++) {
            Token t = tokens.get(i);
            if (t.type() == TokenType.EOF) {
                break;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(t.raw());
        }
        return sb.toString();
    }
}
