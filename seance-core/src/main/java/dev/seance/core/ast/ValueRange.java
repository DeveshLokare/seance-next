package dev.seance.core.ast;

import java.util.Objects;
import java.util.Optional;

/** One value of a level-88 entry, or a range {@code low THRU high}. */
public record ValueRange(Value low, Optional<Value> high) {

    public ValueRange {
        Objects.requireNonNull(low, "low");
        Objects.requireNonNull(high, "high");
    }
}
