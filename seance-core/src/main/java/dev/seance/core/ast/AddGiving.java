package dev.seance.core.ast;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** {@code ADD a b ... GIVING c [ROUNDED]}: c = sum(addends). */
public record AddGiving(List<Operand> addends, RoundTarget giving,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public AddGiving {
        addends = List.copyOf(addends);
        Objects.requireNonNull(giving, "giving");
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a size-error phrase. */
    public AddGiving(List<Operand> addends, RoundTarget giving,
            int line, int column, String statementText) {
        this(addends, giving, Optional.empty(), line, column, statementText);
    }
}
