package dev.seance.core.ast;

import java.util.List;

/**
 * {@code [ON] SIZE ERROR onError NOT [ON] SIZE ERROR notOnError}. One of the two lists may be empty: that part is not
 * written, because GnuCOBOL accepts no phrase without a statement (probe S1d).
 */
public record SizeErrorPhrase(List<Statement> onError, List<Statement> notOnError) {

    public SizeErrorPhrase {
        onError = List.copyOf(onError);
        notOnError = List.copyOf(notOnError);
        if (onError.isEmpty() && notOnError.isEmpty()) {
            throw new IllegalArgumentException("a size-error phrase needs a statement");
        }
    }

    /** Always both lists, in this order; exactly one of them runs. */
    List<List<Statement>> blocks() {
        return List.of(onError, notOnError);
    }
}
