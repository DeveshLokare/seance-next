package dev.seance.core.ast;

import java.util.Objects;

/** @param all the literal of {@code ALL literal}, otherwise empty */
public record FigurativeOperand(Figurative kind, String all, int line, int column)
        implements Expression, DisplayOperand {

    public FigurativeOperand {
        Objects.requireNonNull(kind, "kind");
        if (all.isEmpty() == (kind == Figurative.ALL)) {
            throw new IllegalArgumentException("only ALL has a literal, and it is not empty");
        }
    }

    public FigurativeOperand(Figurative kind, int line, int column) {
        this(kind, "", line, column);
    }

    public FigurativeOperand(Figurative kind) {
        this(kind, 0, 0);
    }

    /** The text that is repeated to fill the other operand. */
    public String pattern() {
        return kind == Figurative.ALL ? all : kind.text();
    }
}
