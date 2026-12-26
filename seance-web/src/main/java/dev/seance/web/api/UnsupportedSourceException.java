package dev.seance.web.api;

import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.coverage.CoverageReport;

/** A program that {@code /api/translate} rejects, with everything in it that is not supported. */
public class UnsupportedSourceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient UnsupportedFeatureException first;
    private final transient CoverageReport coverage;

    public UnsupportedSourceException(UnsupportedFeatureException first, CoverageReport coverage) {
        super(first.getMessage(), first);
        this.first = first;
        this.coverage = coverage;
    }

    ErrorBody body() {
        return new ErrorBody(first.getMessage(), first.line(), first.column(),
                coverage == null ? null : ErrorBody.Coverage.of(coverage));
    }
}
