package dev.seance.core.ast;

import java.util.Objects;

/** {@code NEXT SENTENCE}: jumps to the end of the enclosing {@link Sentence}, out of every open block. */
public record NextSentence(int line, int column, String statementText) implements Statement {

    public NextSentence {
        Objects.requireNonNull(statementText, "statementText");
    }
}
