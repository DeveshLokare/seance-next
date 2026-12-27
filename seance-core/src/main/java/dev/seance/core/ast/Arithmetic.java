package dev.seance.core.ast;

import java.util.List;
import java.util.Optional;

/** ADD, SUBTRACT, MULTIPLY, DIVIDE or COMPUTE in one of its forms. */
public sealed interface Arithmetic extends Statement
        permits AddTo, AddGiving, SubtractFrom, SubtractGiving, MultiplyBy, MultiplyGiving,
                DivideInto, DivideIntoGiving, DivideByGiving, Compute {

    /** Empty also for a statement that only has its END- word, which changes nothing (probe S2). */
    Optional<SizeErrorPhrase> sizeError();

    @Override
    default List<List<Statement>> blocks() {
        return sizeError().map(SizeErrorPhrase::blocks).orElse(List.of());
    }
}
