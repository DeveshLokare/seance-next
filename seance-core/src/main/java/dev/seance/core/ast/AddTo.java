package dev.seance.core.ast;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** {@code ADD a b ... TO c [ROUNDED] d [ROUNDED] ...}: each target = target + sum(addends). */
public record AddTo(List<Operand> addends, List<RoundTarget> targets,
        Optional<SizeErrorPhrase> sizeError, int line, int column, String statementText)
        implements Arithmetic {

    public AddTo {
        addends = List.copyOf(addends);
        targets = List.copyOf(targets);
        Objects.requireNonNull(sizeError, "sizeError");
        Objects.requireNonNull(statementText, "statementText");
    }

    /** Without a size-error phrase. */
    public AddTo(List<Operand> addends, List<RoundTarget> targets,
            int line, int column, String statementText) {
        this(addends, targets, Optional.empty(), line, column, statementText);
    }
}
