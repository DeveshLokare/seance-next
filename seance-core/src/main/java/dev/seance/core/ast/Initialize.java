package dev.seance.core.ast;

import java.util.List;
import java.util.Objects;

/**
 * {@code INITIALIZE target ... [REPLACING category DATA BY value ...]}. A target is an elementary item or a group.
 *
 * @param replacing each category at most once; empty for an INITIALIZE to zeros and spaces
 */
public record Initialize(List<Identifier> targets, List<Replacement> replacing, int line, int column,
                         String statementText) implements Statement {

    private static final FigurativeOperand ZERO = new FigurativeOperand(Figurative.ZERO);
    private static final FigurativeOperand SPACES = new FigurativeOperand(Figurative.SPACE);

    /** The category of an item, as REPLACING names it. */
    public enum Category {
        NUMERIC, ALPHANUMERIC;

        static Category of(DataItem item) {
            return switch (item.pic().orElseThrow()) {
                case NumericPic n -> NUMERIC;
                case AlphanumericPic a -> ALPHANUMERIC;
            };
        }
    }

    /** One {@code category DATA BY value} of the REPLACING phrase. */
    public record Replacement(Category category, DisplayOperand value) {

        public Replacement {
            Objects.requireNonNull(category, "category");
            Objects.requireNonNull(value, "value");
        }
    }

    public Initialize {
        targets = List.copyOf(targets);
        replacing = List.copyOf(replacing);
        Objects.requireNonNull(statementText, "statementText");
        if (targets.isEmpty()) {
            throw new IllegalArgumentException("INITIALIZE needs a target");
        }
        if (replacing.stream().map(Replacement::category).distinct().count() < replacing.size()) {
            throw new IllegalArgumentException("a category is replaced twice");
        }
    }

    /**
     * What an elementary item gets, by the MOVE rules, or null when it keeps its value: with REPLACING, only the
     * named categories change (probe S7).
     */
    public DisplayOperand valueFor(DataItem item) {
        Category category = Category.of(item);
        if (replacing.isEmpty()) {
            return category == Category.NUMERIC ? ZERO : SPACES;
        }
        return replacing.stream().filter(r -> r.category() == category).map(Replacement::value).findFirst()
                .orElse(null);
    }
}
