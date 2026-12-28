package dev.seance.core.ast;

import java.util.Objects;
import java.util.Optional;

/** {@code MULTIPLY a BY b GIVING c [ROUNDED]}: c = a * b. */
public record MultiplyGiving(Operand a, Operand b, RoundTarget giving,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public MultiplyGiving {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Objects.requireNonNull(giving, "giving");
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a size-error phrase. */
    public MultiplyGiving(Operand a, Operand b, RoundTarget giving,
            int line, int column, String statementText) {
        this(a, b, giving, Optional.empty(), line, column, statementText);
    }
}
