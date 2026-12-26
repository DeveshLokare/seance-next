package dev.seance.core.parser;

import dev.seance.core.ast.Figurative;
import dev.seance.core.ast.FigurativeOperand;
import dev.seance.core.ast.Identifier;
import dev.seance.core.lexer.Token;
import dev.seance.core.lexer.TokenType;

/** Small token-level helpers shared by the statement and expression parsers. */
final class StatementSupport {

    private StatementSupport() {
    }

    /** Whether the current token can be a data name or paragraph name. */
    static boolean atIdentifier(TokenCursor c) {
        Token t = c.peek();
        return t.type() == TokenType.WORD && !Keywords.isReserved(t.text()) && !atExec(c);
    }

    static boolean atFigurative(TokenCursor c) {
        Token t = c.peek();
        return t.type() == TokenType.WORD && (Keywords.FIGURATIVE_ZERO.contains(t.text())
                || Keywords.FIGURATIVE_SPACE.contains(t.text()) || Keywords.OTHER_FIGURATIVES.contains(t.text()));
    }

    static boolean atZero(TokenCursor c) {
        return c.peek().type() == TokenType.WORD && Keywords.FIGURATIVE_ZERO.contains(c.peek().text());
    }

    /** Consumes a figurative constant, including {@code ALL literal}; {@link #atFigurative} must hold. */
    static FigurativeOperand figurative(TokenCursor c) {
        Token t = c.advance();
        if (t.isWord("ALL")) {
            Token literal = c.peek();
            if (atFigurative(c) && !literal.isWord("ALL")) {
                return figurative(c); // ALL adds nothing to ZEROS, SPACES, ...
            }
            if (literal.type() != TokenType.ALPHANUMERIC_LITERAL) {
                throw c.expected("an alphanumeric literal after ALL");
            }
            c.advance();
            // GnuCOBOL takes an empty literal as one space.
            return new FigurativeOperand(Figurative.ALL, literal.text().isEmpty() ? " " : literal.text(),
                    t.line(), t.column());
        }
        Figurative kind = switch (t.text()) {
            case "HIGH-VALUE", "HIGH-VALUES" -> Figurative.HIGH_VALUE;
            case "LOW-VALUE", "LOW-VALUES" -> Figurative.LOW_VALUE;
            case "QUOTE", "QUOTES" -> Figurative.QUOTE;
            default -> Keywords.FIGURATIVE_ZERO.contains(t.text()) ? Figurative.ZERO : Figurative.SPACE;
        };
        return new FigurativeOperand(kind, t.line(), t.column());
    }

    /** {@code EXEC SQL} and the like. EXEC alone is not reserved in GnuCOBOL, so it can be a name. */
    static boolean atExec(TokenCursor c) {
        Token next = c.peek(1);
        return c.atWord("EXEC") && (next.isWord("SQL") || next.isWord("CICS") || next.isWord("DLI"));
    }

    /**
     * Consumes a data name. Qualification ({@code OF}/{@code IN}) and subscripts or reference
     * modification ({@code A(1)}, {@code A(1:2)}) are rejected as unsupported.
     */
    static Identifier identifier(TokenCursor c) {
        if (!atIdentifier(c)) {
            throw c.expected("an identifier");
        }
        Token name = c.advance();
        Token next = c.peek();
        if (next.isWord("OF") || next.isWord("IN")) {
            throw TokenCursor.unsupported(next, "Qualified data name", "Qualified data names (" + next.text() + ")");
        }
        if (next.isOperator("(") && next.line() == name.line() && next.column() == name.endColumn()) {
            throw TokenCursor.unsupported(next, "Subscript or reference modification", "Subscripts and reference modification on " + name.text());
        }
        return new Identifier(name.text(), name.line(), name.column());
    }
}
