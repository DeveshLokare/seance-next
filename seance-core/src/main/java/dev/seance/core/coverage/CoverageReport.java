package dev.seance.core.coverage;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Everything in a program that Séance cannot translate.
 *
 * @param findings   in source order, at most {@link CoverageCollector#MAX_FINDINGS}
 * @param counts     construct name to the number of times it was found (all of them, also beyond the limit of
 *                   {@code findings}), most frequent first
 * @param statements the statements seen; a statement skipped as part of an unsupported one is not counted
 * @param supported  the statements without a finding
 * @param stoppedAt  the first error that is not an unsupported construct (malformed source, or a line that cannot
 *                   be read any further); empty when the whole source was scanned
 */
public record CoverageReport(List<Finding> findings, Map<String, Integer> counts, int statements, int supported,
                             Optional<Finding> stoppedAt) {

    public CoverageReport {
        findings = List.copyOf(findings);
        counts = Collections.unmodifiableMap(new LinkedHashMap<>(counts));
    }

    public boolean complete() {
        return stoppedAt.isEmpty();
    }

    /** Whether the program is inside the supported subset. */
    public boolean translatable() {
        return complete() && counts.isEmpty();
    }
}
