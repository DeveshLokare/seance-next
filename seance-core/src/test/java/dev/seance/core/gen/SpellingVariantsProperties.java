package dev.seance.core.gen;

import static org.assertj.core.api.Assertions.assertThat;

import dev.seance.core.ast.AstEquality;
import dev.seance.core.ast.Program;
import dev.seance.core.parser.FrontEnd;
import dev.seance.core.print.CobolPrinter;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import net.jqwik.api.Example;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;

class SpellingVariantsProperties {

    /** Feature: coverage-and-syntax, Property 6: the other spellings of a generated program mean the same. */
    @Property(tries = 1000)
    void otherSpellingsParseToTheSameProgram(@ForAll long seed) {
        Program program = ProgramArbitraries.program(seed);
        String source = SpellingVariants.vary(new CobolPrinter().print(program), new Random(seed)).source();
        assertThat(source.lines()).allMatch(l -> l.length() <= 72);
        assertThat(AstEquality.equal(program, new FrontEnd().parse(source))).as(source).isTrue();
    }

    @Example
    void everySpellingAppears() {
        Set<String> used = new TreeSet<>();
        for (long seed = 0; seed < 1500; seed++) {
            used.addAll(SpellingVariants.vary(new CobolPrinter().print(ProgramArbitraries.program(seed)),
                    new Random(seed)).used());
        }
        assertThat(used).containsExactlyInAnyOrder(
                "list of values", "abbreviation without operator", "abbreviation with operator",
                "EQUAL", "EQUAL TO", "IS =", "IS EQUAL TO", "<>", "NOT EQUAL TO", "IS NOT =", "GREATER THAN",
                "IS GREATER", "LESS THAN", "IS LESS", "GREATER THAN OR EQUAL TO", "IS GREATER OR EQUAL",
                "LESS THAN OR EQUAL TO", "IS LESS OR EQUAL TO", "THROUGH",
                "NOT ON SIZE ERROR first", "without ON", "END- word alone",
                "THEN REPLACING", "REPLACING without DATA",
                "VALUES ARE", "VALUE IS", "88 .5", "88 number for text", "unnamed entry");
    }
}
