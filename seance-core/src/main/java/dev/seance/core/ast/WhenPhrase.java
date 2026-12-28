package dev.seance.core.ast;

import java.util.List;
import java.util.Objects;

/** One {@code WHEN}: an object for each subject, all of which must match. */
public record WhenPhrase(List<WhenObject> objects, int line, int column, String text) {

    public WhenPhrase {
        objects = List.copyOf(objects);
        Objects.requireNonNull(text, "text");
    }
}
