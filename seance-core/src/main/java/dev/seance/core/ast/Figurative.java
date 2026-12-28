package dev.seance.core.ast;

/** Figurative constants. The singular and plural spellings are the same constant. */
public enum Figurative {
    ZERO("ZERO", "0"),
    SPACE("SPACES", " "),
    HIGH_VALUE("HIGH-VALUES", "\u00ff"),
    LOW_VALUE("LOW-VALUES", "\0"),
    QUOTE("QUOTES", "\""),
    /** {@code ALL literal}; the literal is kept next to the constant. */
    ALL("ALL", "");

    private final String cobol;
    private final String text;

    Figurative(String cobol, String text) {
        this.cobol = cobol;
        this.text = text;
    }

    public String cobol() {
        return cobol;
    }

    /** The text that is repeated to fill the other operand, one character per byte. */
    String text() {
        return text;
    }
}
