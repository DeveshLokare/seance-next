package dev.seance.core;

/** The source uses a construct outside the Supported_Subset in cobol-semantics.md. */
public class UnsupportedFeatureException extends SeanceException {

    private static final long serialVersionUID = 1L;

    private final String construct;

    /** @param construct a short, stable name of the construct, the same for every occurrence */
    public UnsupportedFeatureException(String construct, String message, int line, int column) {
        super(message, line, column);
        this.construct = construct;
    }

    /** For example {@code EVALUATE} or {@code OCCURS}; the coverage report counts by it. */
    public String construct() {
        return construct;
    }
}
