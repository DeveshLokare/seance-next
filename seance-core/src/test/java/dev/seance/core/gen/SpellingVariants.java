package dev.seance.core.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Writes a program that {@code CobolPrinter} printed with other spellings of the same constructs. The printer knows one
 * spelling of each, so the forms that leave no trace in the AST (abbreviated conditions, lists of values, word
 * operators, END- words, the other order of the size-error phrases, optional words) never came from
 * {@link ProgramArbitraries} alone. The result parses to the same AST.
 */
public final class SpellingVariants {

    /** @param used the names of the forms that the source really contains */
    public record Varied(String source, Set<String> used) {
    }

    private static final int WIDTH = 65;
    private static final Pattern TOKEN = Pattern.compile("'(?:[^']|'')*'\\.?|[()]|(?:PIC )?[^\\s()']+(?:\\(\\d+\\)[^\\s()']*)*\\.?");
    private static final Pattern ENTRY = Pattern.compile("^\\d\\d (?:FILLER|[A-Z]+\\d+)\\b");
    private static final Set<String> COMPARISONS = Set.of("=", "NOT =", ">", "<", ">=", "<=");
    private static final Set<String> ARITHMETIC = Set.of("+", "-", "*", "/", "**");
    /** Behind one of these, a word that is followed by an operator is the whole left side of a relation. */
    private static final Set<String> BEFORE_CONDITION = Set.of("IF", "WHEN", "UNTIL", "ALSO", "EVALUATE", "AND", "OR",
            "NOT", "(");
    private static final Map<String, List<String>> WORDS = Map.of(
            "=", List.of("EQUAL", "EQUAL TO", "IS =", "IS EQUAL TO"),
            "NOT =", List.of("<>", "NOT EQUAL TO", "IS NOT ="),
            ">", List.of("GREATER THAN", "IS GREATER"),
            "<", List.of("LESS THAN", "IS LESS"),
            ">=", List.of("GREATER THAN OR EQUAL TO", "IS GREATER OR EQUAL"),
            "<=", List.of("LESS THAN OR EQUAL TO", "IS LESS OR EQUAL TO"),
            "THRU", List.of("THROUGH"));

    private final Random r;
    private final Set<String> used = new TreeSet<>();

    private SpellingVariants(Random r) {
        this.r = r;
    }

    public static Varied vary(String printed, Random r) {
        SpellingVariants v = new SpellingVariants(r);
        return new Varied(v.program(printed), Set.copyOf(v.used));
    }

    /** One entry, statement or phrase of the printed source, whose lines are put together again. */
    private record Line(int indent, List<String> tokens) {
        String first() {
            return tokens.get(0);
        }

        boolean is(String... words) {
            List<String> t = new ArrayList<>(tokens);
            t.set(t.size() - 1, t.get(t.size() - 1).replaceFirst("\\.$", ""));
            return t.equals(List.of(words));
        }
    }

    private boolean sometimes(String form) {
        boolean yes = r.nextInt(3) == 0;
        if (yes) {
            used.add(form);
        }
        return yes;
    }

    private String program(String printed) {
        List<Line> lines = new ArrayList<>();
        for (String text : printed.split("\n")) {
            String code = text.substring(7);
            int indent = code.length() - code.stripLeading().length();
            List<String> tokens = TOKEN.matcher(code).results().map(m -> m.group()).toList();
            // The printer indents only the rest of a line by four more, and a nested entry of the data division.
            Line last = lines.isEmpty() ? null : lines.get(lines.size() - 1);
            boolean goesOn = last != null && (last.first().matches("\\d\\d")
                    ? indent > 0 && !ENTRY.matcher(code.strip()).find() : last.indent() > 0 && indent == last.indent() + 4);
            if (goesOn) {
                last.tokens().addAll(tokens);
            } else {
                lines.add(new Line(indent, new ArrayList<>(tokens)));
            }
        }
        int procedure = 0;
        while (!lines.get(procedure).first().equals("PROCEDURE")) {
            procedure++;
        }
        List<Line> out = new ArrayList<>(lines.subList(0, procedure).stream().map(this::entry).toList());
        out.addAll(sizeErrorPhrases(lines.subList(procedure, lines.size()).stream().map(this::statement).toList()));
        StringBuilder sb = new StringBuilder();
        out.forEach(l -> write(l, sb));
        return sb.toString();
    }

    // ---- data division ----

    private Line entry(Line line) {
        List<String> t = new ArrayList<>(line.tokens());
        if (!line.first().matches("\\d\\d")) {
            return line;
        }
        if (line.first().equals("88")) {
            t.set(2, sometimes("VALUES ARE") ? "VALUES ARE" : sometimes("VALUE IS") ? "VALUE IS" : "VALUE");
            for (int i = 3; i < t.size(); i++) {
                if (t.get(i).matches("-?0\\.\\d+\\.?") && sometimes("88 .5")) {
                    t.set(i, t.get(i).replaceFirst("0", ""));
                } else if (t.get(i).matches("'[1-9]\\d*'\\.?") && sometimes("88 number for text")) {
                    t.set(i, t.get(i).replace("'", ""));
                } else {
                    word(t, i);
                }
            }
        } else if (t.size() > 2 && t.get(1).equals("FILLER") && sometimes("unnamed entry")) {
            t.remove(1);
        }
        return new Line(line.indent(), t);
    }

    // ---- statements ----

    private Line statement(Line line) {
        List<String> t = new ArrayList<>(line.tokens());
        for (int i = 0; i + 1 < t.size(); i++) {
            if (t.get(i).equals("NOT") && t.get(i + 1).equals("=")) {
                t.set(i, "NOT =");
                t.remove(i + 1);
            }
        }
        if (Set.of("IF", "PERFORM", "WHEN", "EVALUATE").contains(line.first())) {
            String last = t.get(t.size() - 1);
            if (last.length() > 1 && last.endsWith(".")) {
                t.set(t.size() - 1, last.substring(0, last.length() - 1));
                t.add(".");
            }
            for (int i = 1; i < t.size(); i++) {
                i = abbreviate(t, i);
            }
            for (int i = 1; i < t.size(); i++) {
                word(t, i);
            }
        }
        if (line.first().equals("INITIALIZE")) {
            for (int i = 1; i < t.size(); i++) {
                if (t.get(i).equals("DATA") && sometimes("REPLACING without DATA")) {
                    t.remove(i);
                } else if (t.get(i).equals("REPLACING") && sometimes("THEN REPLACING")) {
                    t.set(i, "THEN REPLACING");
                }
            }
        }
        return new Line(line.indent(), t);
    }

    private void word(List<String> t, int i) {
        List<String> words = WORDS.get(t.get(i));
        if (words != null && r.nextInt(3) == 0) {
            t.set(i, words.get(r.nextInt(words.size())));
            used.add(t.get(i));
        }
    }

    /**
     * {@code A = 1 OR A = 2} at {@code i} becomes {@code A = 1 OR 2}, {@code A = 1 OR = 2} or {@code A = (1 OR 2)}. The
     * list is one operand, so an OR in it may not stand next to an AND, and no NOT in front of it (probe S6g). The AST
     * also keeps from which side a row of ANDs or of ORs is grouped.
     *
     * @return where to go on: behind the relations with the same subject, because no list may stand in front of an
     *         abbreviation
     */
    private int abbreviate(List<String> t, int i) {
        if (!BEFORE_CONDITION.contains(t.get(i - 1)) || !relation(t, i)) {
            return i;
        }
        String subject = t.get(i);
        String operator = t.get(i + 1);
        List<Integer> connectives = new ArrayList<>();
        int end = i + 3;
        while (end + 3 < t.size() && Set.of("AND", "OR").contains(t.get(end)) && relation(t, end + 1)
                && t.get(end + 1).equals(subject) && t.get(end + 2).equals(operator)) {
            connectives.add(end);
            end += 4;
        }
        if (connectives.isEmpty()) {
            return i;
        }
        int behind = t.size() - end;
        boolean or = connectives.stream().anyMatch(c -> t.get(c).equals("OR"));
        boolean list = !t.get(i - 1).equals("NOT") && !t.get(i - 1).equals("AND") && !(or && t.get(i - 1).equals("OR"))
                && !(or && end < t.size() && t.get(end).equals("AND"));
        if (list && sometimes("list of values")) {
            t.add(end, ")");
            connectives.reversed().forEach(c -> t.subList(c + 1, c + 3).clear());
            t.add(i + 2, "(");
            return t.size() - behind;
        }
        for (int c : connectives.reversed()) {
            if (sometimes("abbreviation without operator")) {
                t.subList(c + 1, c + 3).clear();
            } else if (sometimes("abbreviation with operator")) {
                t.remove(c + 1);
            }
        }
        return t.size() - behind;
    }

    /** Whether {@code word operator word} at {@code i} is a whole relation. */
    private static boolean relation(List<String> t, int i) {
        return i + 2 < t.size() && COMPARISONS.contains(t.get(i + 1)) && operand(t.get(i)) && operand(t.get(i + 2))
                && !t.get(i + 2).equals("ALL")
                && (i + 3 == t.size() || !ARITHMETIC.contains(t.get(i + 3)) && !COMPARISONS.contains(t.get(i + 3)));
    }

    private static boolean operand(String token) {
        return !token.equals("(") && !token.equals(")") && !ARITHMETIC.contains(token);
    }

    /** Leaves out ON, puts NOT ON SIZE ERROR first, and closes arithmetic without a phrase with its END- word. */
    private List<Line> sizeErrorPhrases(List<Line> lines) {
        List<Line> out = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            Line next = i + 1 < lines.size() ? lines.get(i + 1) : null;
            if (line.is("ON", "SIZE", "ERROR")) {
                int not = next(lines, i, line.indent());
                if (lines.get(not).is("NOT", "ON", "SIZE", "ERROR") && lines.get(not).indent() == line.indent()
                        && sometimes("NOT ON SIZE ERROR first")) {
                    int end = next(lines, not, line.indent());
                    List<Line> swapped = new ArrayList<>(lines.subList(not, end));
                    // Its own words, so that the loop does not swap the two again.
                    swapped.add(new Line(line.indent(), List.of("SIZE", "ERROR")));
                    swapped.addAll(lines.subList(i + 1, not));
                    out.addAll(sizeErrorPhrases(swapped));
                    i = end - 1;
                    continue;
                }
            }
            if ((line.is("ON", "SIZE", "ERROR") || line.is("NOT", "ON", "SIZE", "ERROR")) && sometimes("without ON")) {
                List<String> t = new ArrayList<>(line.tokens());
                t.remove("ON");
                out.add(new Line(line.indent(), t));
                continue;
            }
            out.add(line);
            String verb = line.first();
            boolean closed = next != null && (next.is("ON", "SIZE", "ERROR") || next.is("NOT", "ON", "SIZE", "ERROR")
                    || next.first().startsWith("END-" + verb));
            if (Set.of("ADD", "SUBTRACT", "MULTIPLY", "DIVIDE", "COMPUTE").contains(verb) && !closed
                    && sometimes("END- word alone")) {
                List<String> t = new ArrayList<>(line.tokens());
                String last = t.get(t.size() - 1);
                boolean period = last.endsWith(".");
                t.set(t.size() - 1, period ? last.substring(0, last.length() - 1) : last);
                t.add("END-" + verb + (period ? "." : ""));
                out.set(out.size() - 1, new Line(line.indent(), t));
            }
        }
        return out;
    }

    /** The next line that is not indented further than {@code indent}. */
    private static int next(List<Line> lines, int i, int indent) {
        int k = i + 1;
        while (lines.get(k).indent() > indent) {
            k++;
        }
        return k;
    }

    // ---- layout ----

    /** The tokens in as many lines as they need; a line may end anywhere between two of them. */
    private static void write(Line line, StringBuilder out) {
        int indent = Math.min(line.indent(), 28);
        StringBuilder current = new StringBuilder(" ".repeat(indent));
        boolean empty = true;
        for (String token : line.tokens()) {
            for (String part : token.startsWith("'") ? List.of(token) : List.of(token.split(" "))) {
                if (!empty && current.length() + 1 + part.length() > WIDTH) {
                    out.append("       ").append(current).append('\n');
                    current = new StringBuilder(" ".repeat(Math.min(indent + 4, WIDTH - part.length())));
                    empty = true;
                }
                current.append(empty ? "" : " ").append(part);
                empty = false;
            }
        }
        out.append("       ").append(current).append('\n');
    }
}
