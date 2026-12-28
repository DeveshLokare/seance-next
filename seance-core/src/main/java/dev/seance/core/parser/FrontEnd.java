package dev.seance.core.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import dev.seance.core.ParseException;
import dev.seance.core.SeanceException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.Program;
import dev.seance.core.coverage.CoverageCollector;
import dev.seance.core.lexer.Lexer;
import dev.seance.core.lexer.Token;
import dev.seance.core.lexer.TokenType;
import dev.seance.core.source.NormalizedLine;
import dev.seance.core.source.SourceNormalizer;

/**
 * Single entry point: SourceNormalizer, then Lexer, then Parser. Returns an unvalidated Program.
 *
 * <p>{@link #parse} is an exception boundary (Req 20.2): any exception that is not a
 * {@link SeanceException} is an internal bug and is rethrown as a {@link ParseException} at the
 * parser's current token (else line 1, column 1) with the original throwable as its cause.
 */
public final class FrontEnd {

    private final SourceNormalizer normalizer = new SourceNormalizer();
    private final Lexer lexer = new Lexer();

    public Program parse(String source) {
        Parser parser = new Parser();
        return guarded(() -> run(source, parser), parser::currentToken);
    }

    /** The pipeline without the exception boundary; used by robustness tests to detect internal bugs. */
    Program parseUnguarded(String source) {
        return run(source, new Parser());
    }

    /**
     * Runs the stages so that the reported error is the first one in source order (Req 19.6): a
     * normalizer or lexer error is held back while the source is parsed, and a parser error
     * wins if it lies earlier. The normalizer cuts the source off at its error; a parser error at that
     * artificial end does not count, because it is only a consequence of the cut.
     */
    private Program run(String source, Parser parser) {
        SourceNormalizer.Result normalized = normalizer.normalizePartial(source);
        Lexer.LenientResult lexed = lexer.tokenizeLenient(normalized.lines());
        Program program = null;
        SeanceException parseError = null;
        try {
            program = parser.parse(lexed.tokens());
        } catch (SeanceException e) {
            parseError = e;
        }
        SeanceException pending = lexed.errors().stream().filter(e -> !parser.isComment(e.line(), e.column())).findFirst()
                .orElse(normalized.error());
        if (parseError != null
                && (pending == null || parserFirst(parseError, parser.currentToken(), pending, normalized))) {
            throw parseError;
        }
        if (pending != null) {
            throw pending;
        }
        return program;
    }

    private static boolean parserFirst(SeanceException parseError, Token reached, SeanceException pending,
                                       SourceNormalizer.Result normalized) {
        boolean atArtificialEnd = normalized.error() != null && reached != null && reached.type() == TokenType.EOF;
        return !atArtificialEnd && before(parseError, pending);
    }

    /**
     * Reads the whole source, recording every unsupported construct in {@code coverage} instead of stopping at the
     * first one.
     *
     * @return the parts that were understood, or null when there is too little for the Validator
     */
    public Program scan(String source, CoverageCollector coverage) {
        SourceNormalizer.Result normalized = normalizer.normalizePartial(source);
        Lexer.LenientResult lexed = lexer.tokenizeLenient(normalized.lines());
        if (hasDecimalComma(lexed.tokens())) {
            lexed = lexer.tokenizeLenient(normalized.lines(), true);
        }
        Set<Token> copied = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Token> tokens = withoutCopy(lexed.tokens(), coverage, copied);
        Set<List<Integer>> copiedAt = copied.stream().map(t -> List.of(t.line(), t.column())).collect(Collectors.toSet());
        Parser parser = new Parser();
        Program program = parser.scan(tokens, coverage);

        List<SeanceException> errors =
                lexed.errors().stream().filter(e -> !parser.isComment(e.line(), e.column())).toList();
        for (SeanceException e : errors) {
            if (e instanceof UnsupportedFeatureException u) {
                coverage.unsupported(u);
            }
        }

        // The scan ends at the first error that no unsupported construct explains. Its order
        // is that of run().
        SeanceException unreadable = normalized.error();
        for (SeanceException e : errors) {
            // Text inside a skipped construct may be unreadable, but not the text that the construct was found at.
            boolean explained = copiedAt.contains(List.of(e.line(), e.column()))
                    || parser.wasSkipped(e.line(), e.column()) && !coverage.hasFindingAt(e.line(), e.column());
            if (!(e instanceof UnsupportedFeatureException) && !explained
                    && (unreadable == null || before(e, unreadable))) {
                unreadable = e;
            }
        }
        if (normalized.error() instanceof UnsupportedFeatureException u) {
            coverage.unsupported(u);
        }
        SeanceException parseError = coverage.stop().orElse(null);
        if (parseError != null
                && (unreadable == null || parserFirst(parseError, parser.stoppedAt(), unreadable, normalized))) {
            coverage.dropFindingsAfter(parser.stoppedAt().line(), parser.stoppedAt().column());
        } else if (unreadable != null) {
            coverage.cutOff(unreadable);
        }
        return program;
    }

    /** Whether SPECIAL-NAMES says DECIMAL-POINT IS COMMA, which is unsupported but changes how the rest is read. */
    private static boolean hasDecimalComma(List<Token> tokens) {
        boolean specialNames = false;
        for (Token t : tokens) {
            if (t.isWord("PROCEDURE") || t.isWord("DATA")) {
                return false;
            }
            if (specialNames && t.isWord("DECIMAL-POINT")) {
                return true;
            }
            specialNames |= t.isWord("SPECIAL-NAMES");
        }
        return false;
    }

    /**
     * Removes COPY and REPLACE statements; the period stays when it ends an entry or a sentence that began before COPY.
     *
     * @param copied receives the tokens behind each COPY; REPLACING may hold text that is no COBOL, such as {@code :TAG:}
     */
    private static List<Token> withoutCopy(List<Token> tokens, CoverageCollector coverage, Set<Token> copied) {
        List<Token> out = new ArrayList<>(tokens.size());
        for (int i = 0; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            if (!t.isWord("COPY") && !t.isWord("REPLACE")) {
                out.add(t);
                continue;
            }
            coverage.unsupported(TokenCursor.copy(t));
            coverage.copybook(t.line(), t.column());
            int end = endOfCopy(tokens, i);
            copied.addAll(tokens.subList(i + 1, end));
            i = end;
            boolean ownSentence = out.isEmpty() || out.get(out.size() - 1).type() == TokenType.PERIOD;
            if (tokens.get(i).type() == TokenType.EOF || !ownSentence) {
                out.add(tokens.get(i));
            }
        }
        return out;
    }

    /** The period that ends the COPY at {@code from}. One between {@code ==} and {@code ==} belongs to the replaced text. */
    private static int endOfCopy(List<Token> tokens, int from) {
        int first = -1;
        boolean text = false;
        for (int i = from; ; i++) {
            Token t = tokens.get(i);
            if (t.type() == TokenType.EOF) {
                return first < 0 ? i : first; // without a closing == the text has no known end
            }
            if (t.type() == TokenType.PERIOD) {
                if (!text) {
                    return i;
                }
                first = first < 0 ? i : first;
            } else if (t.isOperator("=") && tokens.get(i + 1).isOperator("=")
                    && tokens.get(i + 1).line() == t.line() && tokens.get(i + 1).column() == t.endColumn()) {
                text = !text;
                i++;
            } else if (t.type() == TokenType.WORD && t.text().endsWith("==")) {
                text = !text; // the lexer reads PIC X(5)== as one word
            }
        }
    }

    private static boolean before(SeanceException a, SeanceException b) {
        return a.line() < b.line() || a.line() == b.line() && a.column() < b.column();
    }

    static <T> T guarded(Supplier<T> body, Supplier<Token> position) {
        try {
            return body.get();
        } catch (SeanceException e) {
            throw e;
        } catch (RuntimeException | Error e) {
            Token at = safePosition(position);
            int line = at == null ? 1 : Math.max(1, at.line());
            int column = at == null ? 1 : Math.max(1, at.column());
            throw new ParseException("Internal error while parsing (" + e.getClass().getSimpleName()
                    + "); please report this source", line, column, e);
        }
    }

    private static Token safePosition(Supplier<Token> position) {
        try {
            return position.get();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
