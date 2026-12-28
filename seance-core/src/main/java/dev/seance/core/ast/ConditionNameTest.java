package dev.seance.core.ast;

import java.util.Objects;

/** A level-88 name used as a condition. */
public record ConditionNameTest(Identifier name) implements Condition {

    public ConditionNameTest {
        Objects.requireNonNull(name, "name");
    }
}
