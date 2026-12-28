package dev.seance.core.ast;

import java.util.Objects;

/** @param all the literal of {@code ALL literal}, otherwise empty */
public record FigurativeValue(Figurative kind, String all) implements Value {

    public FigurativeValue {
        Objects.requireNonNull(kind, "kind");
        if (all.isEmpty() == (kind == Figurative.ALL)) {
            throw new IllegalArgumentException("only ALL has a literal, and it is not empty");
        }
    }

    public FigurativeValue(Figurative kind) {
        this(kind, "");
    }

    /** The text that is repeated to fill the item. */
    public String pattern() {
        return kind == Figurative.ALL ? all : kind.text();
    }
}
