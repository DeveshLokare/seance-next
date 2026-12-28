package dev.seance.core.verify;

import static org.assertj.core.api.Assertions.assertThat;

import dev.seance.core.RepoPaths;
import dev.seance.core.Seance;
import dev.seance.core.TranslationResult;
import dev.seance.core.ast.Arithmetic;
import dev.seance.core.ast.Evaluate;
import dev.seance.core.ast.Program;
import dev.seance.core.ast.Statement;
import dev.seance.core.parser.FrontEnd;
import dev.seance.core.samples.SampleFiles;
import dev.seance.core.semantic.Validator;
import dev.seance.core.translate.CompilationResult;
import dev.seance.core.translate.RunHarness;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Feature: coverage-and-syntax, Requirement 10.4: the inputs of one verification reach every WHEN branch and both
 * size-error branches of the sample ticket-pricing. The branches come from the generated Java, whose comments name
 * them, and their number from the AST, so that a changed sample needs no change here.
 */
class SampleBranchesTest {

    private static final String MARK = "@REACHED ";
    private static final Pattern BRANCH = Pattern.compile("\\s+// (L\\d+: WHEN .*|(?:NOT )?ON SIZE ERROR)");

    private static String sample() {
        return SampleFiles.read(RepoPaths.samples().resolve("ticket-pricing.cbl"));
    }

    @ParameterizedTest(name = "seed {0}")
    @ValueSource(longs = {1, 2, 3, 42, 2024, -7, 987654321, Long.MIN_VALUE})
    void everyBranchIsReachedWithinAHundredRuns(long seed) {
        assertThat(unreached(sample(), seed)).isEmpty();
    }

    @Test
    void aBranchThatCannotBeReachedIsReported() {
        String source = sample().replace("WHEN WS-TICKETS >= 10", "WHEN WS-TICKETS > 60");
        assertThat(unreached(source, 1)).containsExactly("WHEN WS-TICKETS > 60");
    }

    /** The branches that no run of a verification with 100 runs takes. */
    private static List<String> unreached(String source, long seed) {
        TranslationResult translated = Seance.translate(source);
        List<String> branches = new ArrayList<>();
        StringBuilder java = new StringBuilder();
        for (String line : translated.javaSource().split("\n")) {
            java.append(line).append('\n');
            Matcher m = BRANCH.matcher(line);
            if (m.matches()) {
                java.append("CobolIO.display(\"").append(MARK).append(branches.size()).append("\");\n");
                branches.add(m.group(1).replaceFirst("^L\\d+: ", ""));
            }
        }
        Program program = new Validator().validate(new FrontEnd().parse(source));
        List<String> expected = new ArrayList<>();
        program.paragraphs().forEach(p -> kinds(p.statements(), expected));
        assertThat(branches.stream().map(b -> b.startsWith("WHEN") && !b.equals("WHEN OTHER") ? "WHEN" : b).toList())
                .as("the branches in the Java and in the AST").containsExactlyInAnyOrderElementsOf(expected)
                .contains("WHEN", "WHEN OTHER", "ON SIZE ERROR", "NOT ON SIZE ERROR");

        Set<Integer> reached = new TreeSet<>();
        InputGenerator generator = new InputGenerator();
        TranslationResult marked = new TranslationResult(java.toString(), translated.className(),
                translated.nameMap(), translated.warnings());
        try (CompilationResult compiled = RunHarness.compile(marked)) {
            for (TestInput input : generator.generateAll(generator.schema(program), seed, 100)) {
                RunHarness.execute(marked.className(), compiled.outputDirectory(), input.stdinBytes()).lines()
                        .filter(l -> l.contains(MARK))
                        .forEach(l -> reached.add(Integer.valueOf(l.substring(l.indexOf(MARK) + MARK.length()))));
            }
        }
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < branches.size(); i++) {
            if (!reached.contains(i)) {
                missing.add(branches.get(i));
            }
        }
        return missing;
    }

    /** One entry for each WHEN (stacked ones too), WHEN OTHER and written size-error phrase, however deep it stands. */
    private static void kinds(List<Statement> statements, List<String> out) {
        for (Statement s : statements) {
            if (s instanceof Evaluate e) {
                e.branches().forEach(b -> {
                    b.phrases().forEach(p -> out.add("WHEN"));
                    if (b.isOther()) {
                        out.add("WHEN OTHER");
                    }
                });
            } else if (s instanceof Arithmetic a && a.sizeError().isPresent()) {
                if (!a.sizeError().get().onError().isEmpty()) {
                    out.add("ON SIZE ERROR");
                }
                if (!a.sizeError().get().notOnError().isEmpty()) {
                    out.add("NOT ON SIZE ERROR");
                }
            }
            s.blocks().forEach(b -> kinds(b, out));
        }
    }
}
