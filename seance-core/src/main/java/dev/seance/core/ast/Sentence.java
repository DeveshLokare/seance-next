package dev.seance.core.ast;

import java.util.List;

/**
 * The statements up to a period, kept together because a {@link NextSentence} in them jumps to that period.
 * Every other sentence is not kept: its statements stand directly in the paragraph.
 */
public record Sentence(List<Statement> statements, int line, int column) implements Statement {

    public Sentence {
        statements = List.copyOf(statements);
        if (statements.isEmpty()) {
            throw new IllegalArgumentException("a sentence needs a statement");
        }
    }

    @Override
    public String statementText() {
        return "";
    }

    @Override
    public List<List<Statement>> blocks() {
        return List.of(statements);
    }
}
