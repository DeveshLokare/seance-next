package dev.seance.core.ast;

import java.util.Objects;

/** {@code EXIT}, which does nothing. The Validator accepts it only as the whole content of a paragraph. */
public record Exit(int line, int column, String statementText) implements Statement {

    public Exit {
        Objects.requireNonNull(statementText, "statementText");
    }
}
