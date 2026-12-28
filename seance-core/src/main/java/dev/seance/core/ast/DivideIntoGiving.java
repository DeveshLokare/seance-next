package dev.seance.core.ast;

import java.util.Objects;
import java.util.Optional;

/** {@code DIVIDE a INTO b GIVING c [ROUNDED] [REMAINDER r]}: c = b / a. */
public record DivideIntoGiving(Operand divisor, Operand dividend, RoundTarget giving, Optional<Identifier> remainder,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public DivideIntoGiving {
        Objects.requireNonNull(divisor, "divisor");
        Objects.requireNonNull(dividend, "dividend");
        Objects.requireNonNull(giving, "giving");
        Objects.requireNonNull(remainder, "remainder");
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a REMAINDER and a size-error phrase. */
    public DivideIntoGiving(Operand divisor, Operand dividend, RoundTarget giving,
            int line, int column, String statementText) {
        this(divisor, dividend, giving, Optional.empty(), Optional.empty(), line, column, statementText);
    }
}
