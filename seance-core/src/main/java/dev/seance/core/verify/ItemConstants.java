package dev.seance.core.verify;

import java.math.BigDecimal;
import java.util.List;

/**
 * The numeric constants for one ACCEPT target of a program with more than {@link SchemaBuilder#FEW_CONSTANTS} of them.
 * A random choice among so many reaches only some, so the first inputs go through these lists in order
 * ({@link NumericDomain#constantLine}).
 *
 * @param own   compared with the target itself, then the upper ends of ranges, then the values just outside the ranges
 * @param other compared with something that is not an ACCEPT target, and may depend on this one
 */
public record ItemConstants(List<BigDecimal> own, List<BigDecimal> other) {

    public ItemConstants {
        own = List.copyOf(own);
        other = List.copyOf(other);
    }
}
