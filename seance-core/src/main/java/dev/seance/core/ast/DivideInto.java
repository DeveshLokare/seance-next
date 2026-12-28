package dev.seance.core.ast;

import java.util.Objects;
import java.util.Optional;

/** {@code DIVIDE a INTO b [ROUNDED]}: b = b / a. */
public record DivideInto(Operand divisor, RoundTarget target,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public DivideInto {
        Objects.requireNonNull(divisor, "divisor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a size-error phrase. */
    public DivideInto(Operand divisor, RoundTarget target,
            int line, int column, String statementText) {
        this(divisor, target, Optional.empty(), line, column, statementText);
    }
}
