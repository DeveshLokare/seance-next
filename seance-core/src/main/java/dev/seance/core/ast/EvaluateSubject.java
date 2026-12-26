package dev.seance.core.ast;

import java.util.Objects;

/** What stands between {@code EVALUATE} and {@code WHEN}, one per {@code ALSO}. */
public sealed interface EvaluateSubject {

    /** An item, a literal or an arithmetic expression, compared with the values of each WHEN. */
    record Of(Expression value) implements EvaluateSubject {
        public Of {
            Objects.requireNonNull(value, "value");
        }
    }

    /** A condition; its WHEN objects are TRUE and FALSE. */
    record Test(Condition condition) implements EvaluateSubject {
        public Test {
            Objects.requireNonNull(condition, "condition");
        }
    }

    /** {@code TRUE} or {@code FALSE}; its WHEN objects are conditions. */
    record Truth(boolean value) implements EvaluateSubject {
    }
}
