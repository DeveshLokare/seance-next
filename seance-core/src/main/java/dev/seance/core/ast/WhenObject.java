package dev.seance.core.ast;

import java.util.Objects;
import java.util.Optional;

/** What a WHEN phrase says about one subject of its EVALUATE. */
public sealed interface WhenObject {

    /** {@code ANY}: matches always. */
    record Any() implements WhenObject {
    }

    /** {@code [NOT] low [THRU high]}, for a subject that is a value. NOT applies to the whole range. */
    record Range(boolean negated, Expression low, Optional<Expression> high) implements WhenObject {
        public Range {
            Objects.requireNonNull(low, "low");
            Objects.requireNonNull(high, "high");
        }
    }

    /**
     * {@code > 10 AND < 20}, for a subject that is a value. The condition is complete: the subject, which the source
     * leaves out, is the left operand of its first comparison or sign test.
     */
    record Partial(Condition condition) implements WhenObject {
        public Partial {
            Objects.requireNonNull(condition, "condition");
        }
    }

    /** A condition, for the subject TRUE or FALSE. */
    record Test(Condition condition) implements WhenObject {
        public Test {
            Objects.requireNonNull(condition, "condition");
        }
    }

    /** {@code TRUE} or {@code FALSE}, for a subject that is a condition or TRUE or FALSE itself. */
    record Truth(boolean value) implements WhenObject {
    }
}
