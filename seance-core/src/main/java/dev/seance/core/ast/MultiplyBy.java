package dev.seance.core.ast;

import java.util.Objects;
import java.util.Optional;

/** {@code MULTIPLY a BY b [ROUNDED]}: b = a * b (the result goes into b). */
public record MultiplyBy(Operand multiplier, RoundTarget target,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public MultiplyBy {
        Objects.requireNonNull(multiplier, "multiplier");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a size-error phrase. */
    public MultiplyBy(Operand multiplier, RoundTarget target,
            int line, int column, String statementText) {
        this(multiplier, target, Optional.empty(), line, column, statementText);
    }
}
