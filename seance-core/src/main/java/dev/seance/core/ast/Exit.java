package dev.seance.core.ast;

import java.util.Objects;

/** {@code EXIT}, which does nothing, wherever it stands. */
public record Exit(int line, int column, String statementText) implements Statement {

    public Exit {
        Objects.requireNonNull(statementText, "statementText");
    }
}
