package dev.seance.core.ast;

import java.util.Objects;
import java.util.Optional;

public record Compute(Identifier target, boolean rounded, Expression expr,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public Compute {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(expr, "expr");
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a size-error phrase. */
    public Compute(Identifier target, boolean rounded, Expression expr,
            int line, int column, String statementText) {
        this(target, rounded, expr, Optional.empty(), line, column, statementText);
    }
}
