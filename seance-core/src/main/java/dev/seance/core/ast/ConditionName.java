package dev.seance.core.ast;

import java.util.List;
import java.util.Objects;

/** A level-88 entry: a name for "the item above has one of these values". */
public record ConditionName(String name, List<ValueRange> values, int line, int column) {

    public ConditionName {
        Objects.requireNonNull(name, "name");
        values = List.copyOf(values);
        if (values.isEmpty()) {
            throw new IllegalArgumentException("a condition name needs a value");
        }
    }

    /** The comparisons that the name stands for, applied to {@code item}. */
    public Condition test(DataItem item) {
        Identifier id = new Identifier(item.name(), item.line(), item.column());
        Condition result = null;
        for (ValueRange range : values) {
            Condition one = range.high().isEmpty()
                    ? new Relational(id, RelOp.EQ, operand(range.low()))
                    : new And(new Relational(id, RelOp.GE, operand(range.low())),
                            new Relational(id, RelOp.LE, operand(range.high().get())));
            result = result == null ? one : new Or(result, one);
        }
        return result;
    }

    /** What {@code SET name TO TRUE} stores: the first value, or the low end of the first range. */
    public DisplayOperand settingValue() {
        return switch (values.get(0).low()) {
            case NumericValue n -> new NumberLiteral(n.value(), line, column, n.value().toPlainString());
            case StringValue s -> new StringLiteral(s.value(), line, column);
            case FigurativeValue f -> new FigurativeOperand(f.kind(), f.all(), line, column);
        };
    }

    private Expression operand(Value v) {
        return switch (v) {
            case NumericValue n -> new NumberLiteral(n.value(), line, column, n.value().toPlainString());
            case StringValue s -> new StringLiteral(s.value(), line, column);
            case FigurativeValue f -> new FigurativeOperand(f.kind(), f.all(), line, column);
        };
    }
}
