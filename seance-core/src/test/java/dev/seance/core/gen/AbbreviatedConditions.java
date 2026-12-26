package dev.seance.core.gen;

import java.util.List;
import java.util.Random;

/**
 * Random conditions, each as abbreviated COBOL and written out in full by an expander of its own, over the items of
 * {@link #DATA}. The two mean the same by the rules of probes S6 and S6b.
 */
public final class AbbreviatedConditions {

    public static final List<String> DATA = List.of(
            "01 A PIC S9.",
            "   88 LOW-A VALUES 0 1.",
            "01 B PIC 9 VALUE 2.",
            "01 X PIC XX VALUE 'B'.");

    public record Pair(String abbreviated, String full) {
    }

    private static final List<List<String>> OPERATORS = List.of(
            List.of("=", "EQUAL", "EQUAL TO"),
            List.of("<>"),
            List.of(">", "GREATER", "GREATER THAN"),
            List.of("<", "LESS THAN"),
            List.of(">=", "GREATER THAN OR EQUAL TO", "GREATER OR EQUAL"),
            List.of("<=", "LESS THAN OR EQUAL TO", "LESS OR EQUAL TO"));
    /** The full form of each operator, and of its negation. */
    private static final List<String> PLAIN = List.of("=", "NOT =", ">", "<", ">=", "<=");
    private static final List<String> NEGATED = List.of("NOT =", "=", "<=", ">=", "<", ">");

    private final Random r;
    private String subject;
    /** The operator that an object without one takes, in full, and its negation. */
    private String carried;
    private String carriedNegated;

    private AbbreviatedConditions(Random r) {
        this.r = r;
    }

    public static Pair random(Random r) {
        return new AbbreviatedConditions(r).pair();
    }

    private Pair pair() {
        StringBuilder shortForm = new StringBuilder();
        StringBuilder full = new StringBuilder();
        term(shortForm, full, 0);
        for (int n = 1 + r.nextInt(5); n > 0; n--) {
            String connective = r.nextBoolean() ? " AND " : " OR ";
            shortForm.append(connective);
            full.append(connective);
            term(shortForm, full, 1 + r.nextInt(9));
        }
        return new Pair(shortForm.toString(), full.toString());
    }

    private void term(StringBuilder shortForm, StringBuilder full, int kind) {
        boolean not = r.nextInt(3) == 0;
        int op = r.nextInt(PLAIN.size());
        String written = pick(OPERATORS.get(op));
        String is = r.nextInt(4) == 0 ? "IS " : "";
        switch (kind) {
            case 0, 1 -> { // a full relation, whose NOT may stand in front of it or in front of the operator
                subject = pick(List.of("A", "B", "X", "A + 1", "B * 2"));
                String object = object();
                boolean inFront = r.nextInt(3) == 0;
                carry(op, not);
                String prefix = inFront ? "NOT " : "";
                boolean ownNot = not && !inFront;
                carry(op, ownNot);
                shortForm.append(prefix).append(subject).append(' ').append(is).append(ownNot ? "NOT " : "")
                        .append(written).append(' ').append(object);
                full.append(inFront ? "NOT (" : "").append(subject).append(' ').append(carried).append(' ')
                        .append(object).append(inFront ? ")" : "");
            }
            case 2, 3, 4 -> { // the subject is left out
                String object = object();
                carry(op, not);
                shortForm.append(is).append(not ? "NOT " : "").append(written).append(' ').append(object);
                full.append(subject).append(' ').append(carried).append(' ').append(object);
            }
            case 5 -> {
                shortForm.append(not ? "NOT " : "").append("LOW-A");
                full.append(not ? "NOT " : "").append("LOW-A");
            }
            case 6 -> {
                shortForm.append("B IS ").append(not ? "NOT " : "").append("POSITIVE");
                full.append("B IS ").append(not ? "NOT " : "").append("POSITIVE");
            }
            default -> { // only the object is left; NOT ZERO is not possible there
                String object = object();
                boolean negate = not && !object.equals("ZERO");
                shortForm.append(negate ? "NOT " : "").append(object);
                full.append(subject).append(' ').append(negate ? carriedNegated : carried).append(' ').append(object);
            }
        }
    }

    private void carry(int op, boolean not) {
        carried = not ? NEGATED.get(op) : PLAIN.get(op);
        carriedNegated = not ? PLAIN.get(op) : NEGATED.get(op);
    }

    private String object() {
        return subject.equals("X") ? pick(List.of("'A'", "'B'", "'C'", "SPACES", "ZERO", "ALL 'B'", "X"))
                : pick(List.of("0", "1", "2", "3", "-1", "- 1", "B", "A", "1 + 1", "(B - 1)", "ZERO", "B * 2 - 1"));
    }

    private <T> T pick(List<T> list) {
        return list.get(r.nextInt(list.size()));
    }
}
