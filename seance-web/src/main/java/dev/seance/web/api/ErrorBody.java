package dev.seance.web.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import dev.seance.core.coverage.CoverageReport;
import dev.seance.core.coverage.Finding;
import java.util.List;
import java.util.Map;

/**
 * The body of every API response with status 400 or above. {@code line} and {@code column} are 1-based
 * COBOL source positions for a SeanceException and 0 otherwise. {@code coverage} is present only when
 * {@code /api/translate} rejects an unsupported construct.
 */
public record ErrorBody(String error, int line, int column,
                        @JsonInclude(JsonInclude.Include.NON_NULL) Coverage coverage) {

    /** Everything in the program that is not supported. {@code statements} and {@code supported} are numbers. */
    public record Coverage(boolean complete, int statements, int supported, Map<String, Integer> counts,
                           List<Finding> findings) {
        static Coverage of(CoverageReport r) {
            return new Coverage(r.complete(), r.statements(), r.supported(), r.counts(), r.findings());
        }
    }

    public ErrorBody(String error, int line, int column) {
        this(error, line, column, null);
    }

    public static ErrorBody of(String error) {
        return new ErrorBody(error, 0, 0);
    }
}
