package dev.seance.core.ast;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** {@code SUBTRACT a b ... FROM c [ROUNDED]}: c = c - sum(subtrahends). */
public record SubtractFrom(List<Operand> subtrahends, RoundTarget target,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public SubtractFrom {
        subtrahends = List.copyOf(subtrahends);
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a size-error phrase. */
    public SubtractFrom(List<Operand> subtrahends, RoundTarget target,
            int line, int column, String statementText) {
        this(subtrahends, target, Optional.empty(), line, column, statementText);
    }
}
