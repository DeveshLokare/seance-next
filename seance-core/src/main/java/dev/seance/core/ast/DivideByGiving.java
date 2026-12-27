package dev.seance.core.ast;

import java.util.Objects;
import java.util.Optional;

/** {@code DIVIDE a BY b GIVING c [ROUNDED] [REMAINDER r]}: c = a / b. */
public record DivideByGiving(Operand dividend, Operand divisor, RoundTarget giving, Optional<Identifier> remainder,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public DivideByGiving {
        Objects.requireNonNull(dividend, "dividend");
        Objects.requireNonNull(divisor, "divisor");
        Objects.requireNonNull(giving, "giving");
        Objects.requireNonNull(remainder, "remainder");
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a REMAINDER and a size-error phrase. */
    public DivideByGiving(Operand dividend, Operand divisor, RoundTarget giving,
            int line, int column, String statementText) {
        this(dividend, divisor, giving, Optional.empty(), Optional.empty(), line, column, statementText);
    }
}
