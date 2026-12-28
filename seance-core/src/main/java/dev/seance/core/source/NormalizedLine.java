package dev.seance.core.source;

import java.util.List;
import java.util.Objects;

/**
 * The code of one non-comment source line, joined with the continuation lines that follow it.
 *
 * @param segments where each part of {@code code} comes from, in order; the first starts at offset 0
 */
public record NormalizedLine(String code, List<Segment> segments) {

    /** Original column of the first Code_Area character of a fixed-format line. */
    public static final int FIRST_CODE_COLUMN = 8;

    /** The code from {@code offset} up to the next segment starts at this original line and column. */
    public record Segment(int offset, int line, int column) {
        public Segment {
            if (offset < 0 || line < 1 || column < 1) {
                throw new IllegalArgumentException("invalid segment " + offset + "/" + line + "/" + column);
            }
        }
    }

    public NormalizedLine {
        Objects.requireNonNull(code, "code");
        segments = List.copyOf(segments);
        if (segments.isEmpty() || segments.get(0).offset() != 0) {
            throw new IllegalArgumentException("the first segment must start at offset 0");
        }
    }

    /** One fixed-format line: offset {@code k} is original column {@code 8 + k}. */
    public NormalizedLine(String code, int originalLineNumber) {
        this(code, List.of(new Segment(0, originalLineNumber, FIRST_CODE_COLUMN)));
    }

    /** The line that the code starts on. */
    public int originalLineNumber() {
        return segments.get(0).line();
    }

    /** Maps a 0-based offset in {@link #code()} to its original line number. */
    public int lineOf(int offset) {
        return segmentOf(offset).line();
    }

    /** Maps a 0-based offset in {@link #code()} to its 1-based original column. */
    public int columnOf(int offset) {
        Segment s = segmentOf(offset);
        return s.column() + offset - s.offset();
    }

    private Segment segmentOf(int offset) {
        int low = 0;
        int high = segments.size() - 1;
        while (low < high) {
            int middle = (low + high + 1) >>> 1;
            if (segments.get(middle).offset() <= offset) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        return segments.get(low);
    }
}
