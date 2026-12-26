package dev.seance.core.ast;

import java.util.List;
import java.util.Objects;

/** {@code SET condition-name ... TO TRUE}. */
public record SetTrue(List<Identifier> names, int line, int column, String statementText) implements Statement {

    public SetTrue {
        names = List.copyOf(names);
        Objects.requireNonNull(statementText, "statementText");
    }
}
