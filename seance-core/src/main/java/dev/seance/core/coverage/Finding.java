package dev.seance.core.coverage;

import java.util.Objects;

/**
 * One place in a program that Séance cannot translate.
 *
 * @param construct short, stable name of the construct ({@code EVALUATE}, {@code OCCURS}); empty for the error
 *                  that stopped a scan
 */
public record Finding(String construct, String message, int line, int column) {

    public Finding {
        Objects.requireNonNull(construct, "construct");
        Objects.requireNonNull(message, "message");
    }

    boolean before(Finding other) {
        return line < other.line || line == other.line && column < other.column;
    }
}
