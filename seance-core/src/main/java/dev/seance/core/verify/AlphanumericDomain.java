package dev.seance.core.verify;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/**
 * Lines for a {@code PIC X(n)} target: printable ASCII (0x20 to 0x7E), at most n characters. When conditions
 * compare the target with alphanumeric literals, a line is one of those literals (cut to n characters, as
 * ACCEPT cuts the line) with probability 1/2.
 */
final class AlphanumericDomain {

    private final int length;
    private final List<String> literals;

    AlphanumericDomain(int length) {
        this(length, List.of());
    }

    /** {@code literals}: the literals compared with the target; each is cut to the length, invalid ones are dropped. */
    AlphanumericDomain(int length, List<String> literals) {
        this(length, literals, List.of());
    }

    /** {@code outside}: text next to the ends of ranges; it follows the literals and is used like them. */
    AlphanumericDomain(int length, List<String> literals, List<String> outside) {
        this.length = length;
        Set<String> lines = new LinkedHashSet<>();
        for (String literal : literals) {
            String cut = literal.length() > length ? literal.substring(0, length) : literal;
            if (cut.chars().allMatch(c -> c >= 0x20 && c <= 0x7E)) {
                lines.add(cut);
            }
        }
        lines.addAll(outside);
        this.literals = List.copyOf(lines);
    }

    /**
     * The printable text of {@code length} characters directly above or below {@code end} in the order of characters.
     * Empty when there is none, or when {@code end} is not printable.
     */
    static Optional<String> next(String end, int length, boolean above) {
        if (!end.chars().allMatch(c -> c >= 0x20 && c <= 0x7E)) {
            return Optional.empty();
        }
        String text = end.stripTrailing();
        // An item is below a literal that starts with its text and goes on, so the first text inside is above.
        boolean up = above || text.length() > length;
        char last = up ? '~' : ' ';
        char[] chars = (text.length() > length ? text.substring(0, length) : text + " ".repeat(length - text.length()))
                .toCharArray();
        int k = length - 1;
        while (k >= 0 && chars[k] == last) {
            chars[k--] = up ? ' ' : '~';
        }
        if (k < 0) {
            return Optional.empty();
        }
        chars[k] = (char) (chars[k] + (up ? 1 : -1));
        return Optional.of(new String(chars));
    }

    /** The literal lines: cut to the field length, printable ASCII, no duplicates, in schema order. */
    List<String> literalLines() {
        return literals;
    }

    String line(Random random) {
        if (random.nextBoolean()) {
            return switch (random.nextInt(4)) {
                case 0 -> "";
                case 1 -> text(random, length);
                case 2 -> " ".repeat(length);
                default -> {
                    int k = random.nextInt(length);
                    int spaces = 1 + random.nextInt(length - k);
                    yield text(random, k) + " ".repeat(spaces);
                }
            };
        }
        return text(random, random.nextInt(length + 1));
    }

    /**
     * A line when the target has literals. The ordinary line is always drawn from {@code random}, so the lines of
     * every other target are the same as without literals; the literal choice uses {@code literalRandom} only.
     *
     * @param forced index of the literal that this line must be, or -1; ignored when out of range
     */
    String line(Random random, Random literalRandom, int forced) {
        String ordinary = line(random);
        if (literals.isEmpty()) {
            return ordinary;
        }
        if (forced >= 0 && forced < literals.size()) {
            return literals.get(forced);
        }
        return literalRandom.nextBoolean() ? literals.get(literalRandom.nextInt(literals.size())) : ordinary;
    }

    private static String text(Random random, int count) {
        StringBuilder sb = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            sb.append((char) (0x20 + random.nextInt(95)));
        }
        return sb.toString();
    }
}
