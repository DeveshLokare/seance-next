package dev.seance.core.ast;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** {@code SUBTRACT a ... FROM b GIVING c [ROUNDED]}: c = b - sum(subtrahends). */
public record SubtractGiving(List<Operand> subtrahends, Operand minuend, RoundTarget giving,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public SubtractGiving {
        subtrahends = List.copyOf(subtrahends);
        Objects.requireNonNull(minuend, "minuend");
        Objects.requireNonNull(giving, "giving");
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a size-error phrase. */
    public SubtractGiving(List<Operand> subtrahends, Operand minuend, RoundTarget giving,
            int line, int column, String statementText) {
        this(subtrahends, minuend, giving, Optional.empty(), line, column, statementText);
    }
}
