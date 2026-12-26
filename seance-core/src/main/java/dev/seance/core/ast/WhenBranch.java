package dev.seance.core.ast;

import java.util.List;

/**
 * The statements behind one or more WHEN phrases, any of which selects them. {@code WHEN OTHER} has no phrases.
 *
 * @param line position of the first WHEN
 */
public record WhenBranch(List<WhenPhrase> phrases, List<Statement> statements, int line, int column) {

    public WhenBranch {
        phrases = List.copyOf(phrases);
        statements = List.copyOf(statements);
    }

    public boolean isOther() {
        return phrases.isEmpty();
    }
}
