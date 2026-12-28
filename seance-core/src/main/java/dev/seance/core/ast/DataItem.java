package dev.seance.core.ast;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A WORKING-STORAGE entry. An empty {@code pic} means a Group_Item.
 *
 * @param name           upper-case name; for FILLER and unnamed entries a name made by {@link #fillerName}
 * @param conditionNames the level-88 entries that belong to the item
 * @param column Original_Column of the data name (used by duplicate-name diagnostics)
 * @param valueColumn Original_Column of the VALUE keyword, or 0 when there is no VALUE clause
 * @param valueLine Original_Line_Number of the VALUE keyword, or 0 when there is no VALUE clause
 */
public record DataItem(int level, String name, Optional<TypedPic> pic, Optional<Value> value, List<DataItem> children,
                       List<ConditionName> conditionNames, int line, int column, int valueLine, int valueColumn) {

    private static final String FILLER = "FILLER ";

    public DataItem {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(pic, "pic");
        Objects.requireNonNull(value, "value");
        children = List.copyOf(children);
        conditionNames = List.copyOf(conditionNames);
    }

    /** Convenience constructor without positions (tests, generators). */
    public DataItem(int level, String name, Optional<TypedPic> pic, Optional<Value> value, List<DataItem> children) {
        this(level, name, pic, value, children, List.of(), 0, 0, 0, 0);
    }

    /** The name of the {@code n}-th FILLER. It contains a space, so no program can refer to it. */
    public static String fillerName(int n) {
        return FILLER + n;
    }

    public boolean isFiller() {
        return name.startsWith(FILLER);
    }

    public boolean isGroup() {
        return pic.isEmpty();
    }

    /**
     * The elementary items that INITIALIZE of this item reaches, in source order: the item itself, or everything in
     * the group that has a name, also inside a FILLER group (probe S7b).
     */
    public List<DataItem> initializedItems() {
        List<DataItem> out = new ArrayList<>();
        addInitialized(out);
        return out;
    }

    private void addInitialized(List<DataItem> out) {
        if (isGroup()) {
            children.forEach(c -> c.addInitialized(out));
        } else if (!isFiller()) {
            out.add(this);
        }
    }
}
