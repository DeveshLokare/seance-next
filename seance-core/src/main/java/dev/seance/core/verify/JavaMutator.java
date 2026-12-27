package dev.seance.core.verify;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Single-site mutation of generated Java: every mutant changes exactly one site, inside one line, and compiles.
 * Comment lines and text inside string literals are never mutated, except by {@link Operator#TEXT_LITERAL}, which
 * changes the text values that the program compares with or stores. Used by the mutation properties and by "Haunt the
 * Java", which verifies one mutant of the server's own translation ({@link Verifier#verifyMutant}); it never handles
 * Java from a client.
 */
public final class JavaMutator {

    /** The kinds of mutation. */
    public enum Operator {
        /** {@code .add(} to {@code .subtract(}, {@code .subtract(} to {@code .add(}, {@code .multiply(} to {@code .add(}. */
        ARITHMETIC,
        /** The last digit of a {@code CobolMath.decimal("...")} literal: also level-88 values and WHEN values. */
        DECIMAL_LITERAL,
        /** A comparison with zero ({@code > < >= <= == !=}), alone or in a longer condition, replaced by its negation. */
        COMPARISON,
        /** The last character of a text value that is compared or stored: a condition, a level 88, a WHEN, MOVE or SET. */
        TEXT_LITERAL,
        /** {@code CobolMath.ZERO} to 1, and {@code fill} with zeros or spaces to another character. */
        FIGURATIVE,
        /**
         * Which branch of a size-error phrase runs: the test turned round, a failed store taken for a good one, a zero
         * divisor not noticed, or the failure of an earlier receiver forgotten ({@code |=} to {@code =}).
         */
        SIZE_ERROR
    }

    /** One mutant: the operator, its 0-based site number, the 1-based source line, and the mutated source. */
    public record Mutant(Operator operator, int site, int line, String description, String source) {
    }

    /** A place in the source, and what the mutant has there instead. */
    private record Site(int from, int to, String replacement) {
    }

    private static final Pattern ARITHMETIC = Pattern.compile("\\.(add|subtract|multiply)\\(");
    private static final Pattern DECIMAL = Pattern.compile("CobolMath\\.decimal\\(\"([0-9.+-]*)\"\\)");
    private static final Pattern COMPARISON =
            Pattern.compile("\\) (>=|<=|==|!=|>|<) 0(?=\\)|;| && | \\|\\| |$)");
    private static final Pattern FIGURATIVE = Pattern.compile("(CobolMath\\.ZERO\\b|(?<=\\.fill\\()'[0 ]'(?=\\)))");
    /** The emitter names its flag sizeError, or sizeError2 and so on; no COBOL item is used in these four forms. */
    private static final Pattern SIZE_ERROR = Pattern.compile("(?<=^if \\()(!?)(?=sizeError\\d*\\) \\{$|\\w+\\.tryStore)"
            + "|(?<=^sizeError\\d{0,9} )(\\|=)(?= !)"
            + "|(?<=\\bsizeError\\d{0,9} = )(!)(?=\\w+\\.tryStore)"
            + "|(?<=^sizeError\\d{0,9} = )(true)(?=;$)");
    /** The calls whose text arguments are values of the program; the text of a DISPLAY or a VALUE clause is not. */
    private static final Pattern TEXT_CALL = Pattern.compile("(?:CobolAlphanumeric\\.compare|\\.store)$");

    private JavaMutator() {
    }

    /**
     * Every mutant of {@code javaSource}, operator by operator in the order of {@link Operator}. Each one holds a whole
     * source, so for a large program use {@link #count}, {@link #mutant} and {@link #isMutant}, which build only one.
     */
    public static List<Mutant> all(String javaSource) {
        List<Mutant> all = new ArrayList<>();
        for (Operator operator : Operator.values()) {
            all.addAll(mutants(javaSource, operator));
        }
        return List.copyOf(all);
    }

    /** The size of {@link #all}. */
    public static int count(String javaSource) {
        int count = 0;
        for (Operator operator : Operator.values()) {
            count += sites(javaSource, operator).size();
        }
        return count;
    }

    /** The mutant at {@code index} of {@link #all}. */
    public static Mutant mutant(String javaSource, int index) {
        int rest = index;
        for (Operator operator : Operator.values()) {
            List<Site> sites = sites(javaSource, operator);
            if (rest < sites.size()) {
                return mutant(javaSource, operator, sites, rest);
            }
            rest -= sites.size();
        }
        throw new IndexOutOfBoundsException("no mutant " + index);
    }

    /** Whether {@link #all} contains {@code mutant}: its operator and site name the only one that can be equal to it. */
    public static boolean isMutant(String javaSource, Mutant mutant) {
        List<Site> sites = sites(javaSource, mutant.operator());
        return mutant.site() >= 0 && mutant.site() < sites.size()
                && mutant(javaSource, mutant.operator(), sites, mutant.site()).equals(mutant);
    }

    /** The mutants of one operator, in source order; {@code site} counts from 0 within the operator. */
    public static List<Mutant> mutants(String javaSource, Operator operator) {
        List<Site> sites = sites(javaSource, operator);
        List<Mutant> mutants = new ArrayList<>();
        for (int k = 0; k < sites.size(); k++) {
            mutants.add(mutant(javaSource, operator, sites, k));
        }
        return mutants;
    }

    private static List<Site> sites(String javaSource, Operator operator) {
        return operator == Operator.TEXT_LITERAL ? textSites(javaSource) : lineSites(javaSource, operator);
    }

    private static Mutant mutant(String java, Operator operator, List<Site> sites, int k) {
        Site site = sites.get(k);
        int line = 1 + (int) java.substring(0, site.from()).chars().filter(c -> c == '\n').count();
        String text = java.substring(java.lastIndexOf('\n', site.from() - 1) + 1, endOr(java, java.indexOf('\n', site.from())));
        String change = site.replacement().isEmpty() ? "without " + java.substring(site.from(), site.to())
                : site.replacement();
        return new Mutant(operator, k, line, text.trim() + "  =>  " + change,
                java.substring(0, site.from()) + site.replacement() + java.substring(site.to()));
    }

    // ---- sites that a pattern finds in one line ----

    private static List<Site> lineSites(String javaSource, Operator operator) {
        List<Site> sites = new ArrayList<>();
        int offset = 0;
        for (String line : javaSource.split("\n", -1)) {
            String code = line.stripLeading();
            if (!code.startsWith("//")) {
                int start = offset + line.length() - code.length();
                Matcher m = pattern(operator).matcher(code);
                while (m.find()) {
                    String replacement = insideString(code, m.start()) ? null : replacement(operator, m);
                    if (replacement != null) {
                        int group = group(m);
                        sites.add(new Site(start + m.start(group), start + m.end(group), replacement));
                    }
                }
            }
            offset += line.length() + 1;
        }
        return sites;
    }

    private static Pattern pattern(Operator operator) {
        return switch (operator) {
            case ARITHMETIC -> ARITHMETIC;
            case DECIMAL_LITERAL -> DECIMAL;
            case COMPARISON -> COMPARISON;
            case FIGURATIVE -> FIGURATIVE;
            case SIZE_ERROR -> SIZE_ERROR;
            case TEXT_LITERAL -> throw new IllegalArgumentException("text values can be on any line of a call");
        };
    }

    /** The regex group that holds the text to replace: the one that took part in the match. */
    private static int group(Matcher m) {
        int group = 1;
        while (m.start(group) < 0) {
            group++;
        }
        return group;
    }

    private static String replacement(Operator operator, Matcher m) {
        String found = m.group(group(m));
        return switch (operator) {
            case ARITHMETIC -> found.equals("add") ? "subtract" : "add";
            case DECIMAL_LITERAL -> {
                if (found.isEmpty() || !Character.isDigit(found.charAt(found.length() - 1))) {
                    yield null;
                }
                char last = found.charAt(found.length() - 1);
                yield found.substring(0, found.length() - 1) + (char) ('0' + (last - '0' + 1) % 10);
            }
            case COMPARISON -> switch (found) {
                case ">" -> "<=";
                case "<" -> ">=";
                case ">=" -> "<";
                case "<=" -> ">";
                case "==" -> "!=";
                default -> "==";
            };
            case FIGURATIVE -> switch (found) {
                case "'0'" -> "'1'";
                case "' '" -> "'X'";
                default -> "CobolMath.decimal(\"1\")";
            };
            case SIZE_ERROR -> switch (found) {
                case "" -> "!";
                case "!" -> "";
                case "|=" -> "=";
                default -> "false";
            };
            case TEXT_LITERAL -> throw new IllegalArgumentException("text values have no pattern");
        };
    }

    /** True when {@code position} lies inside a string literal of the line (an odd number of unescaped quotes). */
    private static boolean insideString(String line, int position) {
        boolean inside = false;
        for (int i = 0; i < position; i++) {
            char c = line.charAt(i);
            if (c == '\\' && inside) {
                i++;
            } else if (c == '"') {
                inside = !inside;
            }
        }
        return inside;
    }

    // ---- text values, which may stand on a later line than their call ----

    private static List<Site> textSites(String java) {
        List<Site> sites = new ArrayList<>();
        Deque<Boolean> calls = new ArrayDeque<>(); // for each open parenthesis, whether it belongs to a TEXT_CALL
        for (int i = 0; i < java.length(); i++) {
            char c = java.charAt(i);
            if (java.startsWith("//", i)) {
                i = Math.max(i, endOr(java, java.indexOf('\n', i)) - 1);
            } else if (java.startsWith("/*", i)) {
                i = endOr(java, java.indexOf("*/", i + 2)) + 1;
            } else if (c == '"' || c == '\'') {
                int last = i + 1; // where the last character of the text starts, which may be an escape
                int end = i + 1;
                while (end < java.length() && java.charAt(end) != c) {
                    last = end;
                    end += java.charAt(end) == '\\' ? escapeLength(java, end) : 1;
                }
                if (c == '"' && !calls.isEmpty() && calls.peek()) {
                    sites.add(new Site(last, end, otherCharacter(java.substring(last, end))));
                }
                i = end;
            } else if (c == '(') {
                int name = i;
                while (name > 0 && (Character.isJavaIdentifierPart(java.charAt(name - 1)) || java.charAt(name - 1) == '.')) {
                    name--;
                }
                calls.push(TEXT_CALL.matcher(java.substring(name, i)).find());
            } else if (c == ')' && !calls.isEmpty()) {
                calls.pop();
            }
        }
        return sites;
    }

    private static int endOr(String java, int index) {
        return index < 0 ? java.length() : index;
    }

    /** The length of an escape as {@code SourceWriter.javaString} writes it: \\uXXXX, three octal digits, or one letter. */
    private static int escapeLength(String java, int at) {
        char kind = at + 1 < java.length() ? java.charAt(at + 1) : ' ';
        return kind == 'u' ? 6 : Character.isDigit(kind) ? 4 : 2;
    }

    /**
     * The next printable character, so that the changed end of a range differs by one step. An empty text gets a
     * character, because spaces would compare equal to it.
     */
    private static String otherCharacter(String character) {
        if (character.isEmpty()) {
            return "!";
        }
        char c = character.charAt(0);
        if (c == '\\' || c > '~') {
            return "~";
        }
        char next = c == '~' ? '!' : (char) (c + 1);
        return String.valueOf(next == '"' || next == '\\' ? (char) (next + 1) : next);
    }
}
