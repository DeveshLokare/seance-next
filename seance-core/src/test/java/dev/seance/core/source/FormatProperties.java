package dev.seance.core.source;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

import dev.seance.core.ast.AstEquality;
import dev.seance.core.ast.Program;
import dev.seance.core.gen.ProgramArbitraries;
import dev.seance.core.parser.FrontEnd;
import dev.seance.core.print.CobolPrinter;

class FormatProperties {

    private static final int WIDTH = 65;

    @Provide
    Arbitrary<Long> seeds() {
        return Arbitraries.longs();
    }

    // Feature: coverage-and-syntax, Property 3: Formats are equivalent
    @Property(tries = 1000)
    void continuationBreaksDoNotChangeTheProgram(@ForAll("seeds") long seed) {
        Program program = ProgramArbitraries.program(seed);
        assertSameProgram(program, withBreaks(new CobolPrinter().print(program), new Random(seed)));
    }

    // Feature: coverage-and-syntax, Property 3: Formats are equivalent
    @Property(tries = 1000)
    void freeFormatDoesNotChangeTheProgram(@ForAll("seeds") long seed) {
        Program program = ProgramArbitraries.program(seed);
        assertSameProgram(program, inFreeFormat(new CobolPrinter().print(program), new Random(seed)));
    }

    private static void assertSameProgram(Program program, String source) {
        assertThat(AstEquality.equal(program, new FrontEnd().parse(source))).as(source).isTrue();
    }

    /** Splits lines anywhere between two characters that are not spaces, or anywhere inside a literal. */
    static String withBreaks(String fixed, Random r) {
        List<String> out = new ArrayList<>();
        for (String line : fixed.split("\n")) {
            String code = line.length() > 7 ? line.substring(7).stripTrailing() : "";
            List<Integer> places = new ArrayList<>();
            char open = 0;
            for (int i = 0; i < code.length(); i++) {
                char c = code.charAt(i);
                boolean glued = i > 0 && c != ' ' && code.charAt(i - 1) != ' ';
                boolean closed = open == 0 && i > 0 && isQuote(code.charAt(i - 1));
                if (i > 0 && i <= WIDTH && (open != 0 || glued) && !(closed && isQuote(c))) {
                    places.add(i);
                }
                if (open == 0 && isQuote(c)) {
                    open = c;
                } else if (c == open) {
                    open = 0;
                }
            }
            if (places.isEmpty() || r.nextInt(3) != 0) {
                out.add(line);
                continue;
            }
            int at = places.get(r.nextInt(places.size()));
            char inside = openAt(code, at);
            // The part before the break must end in column 72 when it ends inside a literal.
            out.add("       " + (inside != 0 ? " ".repeat(WIDTH - at) : "") + code.substring(0, at));
            for (int i = r.nextInt(3); i > 0; i--) {
                out.add(List.of("", "      * comment", "      -", "      D 'debug").get(r.nextInt(4)));
            }
            String rest = (inside != 0 ? String.valueOf(inside) : "") + code.substring(at);
            out.add("      -" + " ".repeat(r.nextInt(Math.max(1, WIDTH - rest.length() + 1))) + rest);
        }
        return String.join("\n", out) + "\n";
    }

    private static char openAt(String code, int at) {
        char open = 0;
        for (int i = 0; i < at; i++) {
            char c = code.charAt(i);
            if (open == 0 && isQuote(c)) {
                open = c;
            } else if (c == open) {
                open = 0;
            }
        }
        return open;
    }

    private static boolean isQuote(char c) {
        return c == '\'' || c == '"';
    }

    static String inFreeFormat(String fixed, Random r) {
        StringBuilder sb = new StringBuilder("       >>SOURCE FORMAT IS FREE\n");
        for (String line : fixed.split("\n")) {
            String code = line.length() > 7 ? line.substring(7) : "";
            if (r.nextInt(8) == 0) {
                sb.append(r.nextBoolean() ? "*> a comment line 'x\n" : "\n");
            }
            if (r.nextInt(12) == 0) {
                sb.append(">>source fixed\n").append(line).append("\n000100 >>SOURCE FREE\n");
                continue;
            }
            sb.append(r.nextInt(4) == 0 ? "\t" : " ".repeat(r.nextInt(80))).append(code.strip())
                    .append(r.nextInt(6) == 0 ? "*> a comment's end" : "").append('\n');
        }
        return sb.toString();
    }
}
