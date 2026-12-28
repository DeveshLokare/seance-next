package dev.seance.core.verify;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The ACCEPT statements of a program in source order, the numeric constants that its conditions compare
 * with, and the alphanumeric literals that its conditions compare each alphanumeric item with. A line is more
 * likely to be one of those values (or, for a number, a neighbour of one), because a decision between two
 * branches changes there.
 *
 * @param literals alphanumeric item name to the literals its conditions compare it with: source order, exact
 *                 case, no duplicates, at most {@link SchemaBuilder#MAX_LITERALS_PER_ITEM} per item
 * @param sizeErrorRoles name of each item in a statement with a size-error phrase to what it does there
 * @param outsideRanges item name to the lines just outside the ranges its conditions compare it with, at most
 *                 {@link SchemaBuilder#MAX_OUTSIDE_PER_ITEM} per item: for text every comparison by order, for
 *                 numbers only THRU
 * @param itemConstants numeric ACCEPT target to its share of the constants; empty for a program with few constants,
 *                 where every target uses all of them
 */
public record InputSchema(List<SchemaEntry> entries, List<BigDecimal> constants, Map<String, List<String>> literals,
                          Map<String, SizeErrorRole> sizeErrorRoles, Map<String, List<String>> outsideRanges,
                          Map<String, ItemConstants> itemConstants) {

    public InputSchema {
        entries = List.copyOf(entries);
        constants = List.copyOf(constants);
        literals = copy(literals);
        sizeErrorRoles = Map.copyOf(sizeErrorRoles);
        outsideRanges = copy(outsideRanges);
        itemConstants = Map.copyOf(itemConstants);
    }

    private static Map<String, List<String>> copy(Map<String, List<String>> lists) {
        Map<String, List<String>> copy = new LinkedHashMap<>();
        lists.forEach((name, values) -> copy.put(name, List.copyOf(values)));
        return Collections.unmodifiableMap(copy);
    }

    public InputSchema(List<SchemaEntry> entries, List<BigDecimal> constants, Map<String, List<String>> literals) {
        this(entries, constants, literals, Map.of(), Map.of(), Map.of());
    }

    public InputSchema(List<SchemaEntry> entries, List<BigDecimal> constants) {
        this(entries, constants, Map.of());
    }

    public InputSchema(List<SchemaEntry> entries) {
        this(entries, List.of());
    }

    public boolean hasRepeatable() {
        return entries.stream().anyMatch(SchemaEntry::repeatable);
    }

    /** The entry that the {@code lineIndex}-th line of a Test_Input is for. */
    public SchemaEntry entryForLine(int lineIndex) {
        return entries.get(lineIndex % entries.size());
    }

    /** The literals compared with {@code itemName}; empty when there are none. */
    public List<String> literalsFor(String itemName) {
        return literals.getOrDefault(itemName, List.of());
    }

    /** The lines just outside the ranges that {@code itemName} is compared with; empty when there are none. */
    public List<String> outsideRangesOf(String itemName) {
        return outsideRanges.getOrDefault(itemName, List.of());
    }
}
