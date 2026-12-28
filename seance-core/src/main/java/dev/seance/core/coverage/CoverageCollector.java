package dev.seance.core.coverage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import dev.seance.core.SeanceException;
import dev.seance.core.UnsupportedFeatureException;

/**
 * Receives what the front end and the Validator find while they scan a whole program instead of stopping at the
 * first error. Without a collector both behave exactly as in a translation.
 *
 * <p>Skipping an unsupported construct loses information (names it declares, for example). The collector remembers
 * what was lost, so that a consequence of an earlier finding is not reported as an error of its own.
 */
public final class CoverageCollector {

    public static final int MAX_FINDINGS = 500;

    private final List<Finding> findings = new ArrayList<>();
    private final Set<Long> findingPositions = new HashSet<>();
    private final Set<String> uncertainNames = new HashSet<>();
    private final Set<Long> blockedStatements = new HashSet<>();
    private int statements;
    /** Where the first COPY stood, or null. */
    private Finding copybook;
    private boolean sections;
    private SeanceException stop;
    private Finding cutoff;

    public void unsupported(UnsupportedFeatureException e) {
        findings.add(new Finding(e.construct(), e.getMessage(), e.line(), e.column()));
        findingPositions.add(position(e.line(), e.column()));
    }

    /** An unsupported construct inside the statement whose verb is at the given position. */
    public void unsupported(UnsupportedFeatureException e, int statementLine, int statementColumn) {
        unsupported(e);
        blockedStatements.add(position(statementLine, statementColumn));
    }

    private static long position(int line, int column) {
        return (long) line << 32 | column;
    }

    public boolean hasFindingAt(int line, int column) {
        return findingPositions.contains(position(line, column));
    }

    public void statement() {
        statements++;
    }

    /** Records the first error that is not an unsupported construct; later ones may be its consequences. */
    public void stopped(SeanceException e) {
        if (stop == null) {
            stop = e;
        }
    }

    /** Replaces the recorded error by {@code e}; source after it was not read reliably. */
    public void cutOff(SeanceException e) {
        stop = e;
        dropFindingsAfter(e.line(), e.column());
    }

    public void dropFindingsAfter(int line, int column) {
        cutoff = new Finding("", "", line, column);
    }

    /** The error recorded by {@link #stopped} or {@link #cutOff}. */
    public Optional<SeanceException> stop() {
        return Optional.ofNullable(stop);
    }

    private static Finding finding(SeanceException e) {
        return new Finding("", String.valueOf(e.getMessage()), e.line(), e.column());
    }

    /** A name whose declaration was skipped, wholly or in part. */
    public void uncertain(String name) {
        uncertainNames.add(name);
    }

    /** Whether nothing reliable is known about this name; {@code declared} tells whether it was seen at all. */
    public boolean isUncertain(String name, boolean declared) {
        return uncertainNames.contains(name) || copybook != null && !declared;
    }

    /** A COPY statement was skipped, so any name may be declared elsewhere. */
    public void copybook(int line, int column) {
        if (copybook == null) {
            copybook = new Finding("", "", line, column);
        }
    }

    /** Whether a COPY was skipped in front of this position. A copybook explains nothing that stands before it. */
    public boolean hasCopybookBefore(int line, int column) {
        return copybook != null && copybook.before(new Finding("", "", line, column));
    }

    /** The program has PROCEDURE DIVISION sections, so a paragraph name may occur in several of them. */
    public void section() {
        sections = true;
    }

    public boolean hasSections() {
        return sections;
    }

    public CoverageReport report() {
        List<Finding> kept = findings.stream().filter(f -> cutoff == null || !cutoff.before(f))
                .sorted(Comparator.comparingInt(Finding::line).thenComparingInt(Finding::column)).toList();
        Map<String, Integer> counts = new LinkedHashMap<>();
        kept.forEach(f -> counts.merge(f.construct(), 1, Integer::sum));
        Map<String, Integer> ordered = new LinkedHashMap<>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> ordered.put(e.getKey(), e.getValue()));
        return new CoverageReport(kept.subList(0, Math.min(kept.size(), MAX_FINDINGS)), ordered, statements,
                Math.max(0, statements - blockedStatements.size()), stop().map(CoverageCollector::finding));
    }
}
