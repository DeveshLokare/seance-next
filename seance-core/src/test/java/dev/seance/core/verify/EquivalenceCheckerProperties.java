package dev.seance.core.verify;

import static org.assertj.core.api.Assertions.assertThat;

import dev.seance.core.CobcAvailability;
import dev.seance.core.RepoPaths;
import dev.seance.core.Seance;
import dev.seance.core.TieredTries;
import dev.seance.core.TranslationResult;
import dev.seance.core.ast.Accept;
import dev.seance.core.ast.Display;
import dev.seance.core.ast.Program;
import dev.seance.core.gen.ProgramArbitraries;
import dev.seance.core.gen.SpellingVariants;
import dev.seance.core.print.CobolPrinter;
import dev.seance.core.samples.SampleFiles;
import dev.seance.core.verify.JavaMutator.Mutant;
import dev.seance.core.verify.JavaMutator.Operator;
import java.nio.file.Path;
import net.jqwik.api.GenerationMode;
import net.jqwik.api.Tag;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tuple;

/** Feature: equivalence-checker. Verdicts, counters and the early stop, with scripted fake sessions. */
class EquivalenceCheckerProperties {

    private static final String COBOL = String.join("\n",
            "       IDENTIFICATION DIVISION.",
            "       PROGRAM-ID. ECHO.",
            "       DATA DIVISION.",
            "       WORKING-STORAGE SECTION.",
            "       77 N PIC 9(3).",
            "       PROCEDURE DIVISION.",
            "           ACCEPT N.",
            "           DISPLAY N.",
            "           STOP RUN.") + "\n";

    /** What the two fake sessions answer for one input. */
    private record Step(OutcomeKind cobolKind, OutcomeKind javaKind, boolean sameOutput) {
        RunOutcome cobol() {
            return new RunOutcome(cobolKind, "A\r\n");
        }

        RunOutcome java() {
            return new RunOutcome(javaKind, sameOutput ? "A\n" : "B\n");
        }
    }

    @Provide
    Arbitrary<List<Step>> scripts() {
        // COMPLETED dominates, so scripts mix matches with the rarer kinds.
        Arbitrary<OutcomeKind> kind = Arbitraries.frequency(Tuple.of(12, OutcomeKind.COMPLETED),
                Tuple.of(2, OutcomeKind.CRASHED), Tuple.of(1, OutcomeKind.TIMEOUT),
                Tuple.of(1, OutcomeKind.OUTPUT_LIMIT));
        Arbitrary<Boolean> same = Arbitraries.frequency(Tuple.of(9, true), Tuple.of(1, false));
        Arbitrary<Step> step = Combinators.combine(kind, kind, same).as(Step::new);
        // Half of the scripts use the same kind on both sides, so passes and early stops are common.
        Arbitrary<Step> aligned = Combinators.combine(kind, same).as((k, s) -> new Step(k, k, s));
        return Arbitraries.oneOf(step, aligned).list().ofSize(200);
    }

    private static RunSession session(List<Step> script, boolean cobolSide, AtomicInteger calls) {
        return new RunSession() {
            @Override
            public RunOutcome run(TestInput input, Duration timeout) {
                Step step = script.get(calls.getAndIncrement());
                return cobolSide ? step.cobol() : step.java();
            }

            @Override
            public void close() {
            }
        };
    }

    /** Feature: equivalence-checker, Property 17: Verdicts and early stop follow the rules. */
    @Property(tries = 100)
    void verdictsAndEarlyStopFollowTheRules(@ForAll("scripts") List<Step> script,
                                            @ForAll @net.jqwik.api.constraints.IntRange(min = 1, max = 200) int runs,
                                            @ForAll long seed) {
        AtomicInteger cobolCalls = new AtomicInteger();
        AtomicInteger javaCalls = new AtomicInteger();
        RunSession cobol = session(script, true, cobolCalls);
        RunSession java = session(script, false, javaCalls);
        EquivalenceChecker checker = new EquivalenceChecker((src, ctx, t) -> new Preparation.Ready(cobol),
                (cls, src, ctx, t) -> new Preparation.Ready(java), new InputGenerator(), new ProcessLauncher(),
                Optional::empty, Duration.ZERO);

        VerificationReport report = checker.check(COBOL, "Echo", "ignored",
                VerifyOptions.defaults().withRuns(runs).withSeed(seed), seed);

        // The reference: walk the script with the comparison table.
        int executed = 0;
        int matched = 0;
        int mismatched = 0;
        int inconclusive = 0;
        int timedOutInputs = 0;
        boolean stoppedEarly = false;
        List<Integer> mismatchRuns = new ArrayList<>();
        for (int k = 0; k < runs && !stoppedEarly; k++) {
            Step step = script.get(k);
            executed++;
            switch (RunComparator.compare(step.cobol(), step.java()).kind()) {
                case MATCH -> matched++;
                case INCONCLUSIVE -> inconclusive++;
                case MISMATCH -> {
                    mismatched++;
                    mismatchRuns.add(k + 1);
                }
            }
            if (step.cobolKind() == OutcomeKind.TIMEOUT || step.javaKind() == OutcomeKind.TIMEOUT) {
                timedOutInputs++;
                stoppedEarly = timedOutInputs == 3;
            }
        }

        assertThat(report.runsRequested()).isEqualTo(runs);
        assertThat(report.runsExecuted()).isEqualTo(executed);
        assertThat(report.runsMatched()).isEqualTo(matched);
        assertThat(report.runsMismatched()).isEqualTo(mismatched);
        assertThat(report.runsInconclusive()).isEqualTo(inconclusive);
        assertThat(report.runsMatched() + report.runsMismatched() + report.runsInconclusive())
                .isEqualTo(report.runsExecuted());
        // No fake run happens after the third TIMEOUT input, and none is skipped before it.
        assertThat(cobolCalls).hasValue(executed);
        assertThat(javaCalls).hasValue(executed);
        assertThat(report.verdict()).isEqualTo(Verdicts.of(runs, executed, mismatched, inconclusive));
        assertThat(report.verdict()).isEqualTo(mismatched > 0 ? Verdict.FAILED
                : inconclusive > 0 || executed < runs ? Verdict.INCONCLUSIVE : Verdict.PASSED);
        assertThat(report.failures().stream().map(FailureDetail::run).toList())
                .isEqualTo(mismatchRuns.subList(0, Math.min(5, mismatchRuns.size())));
        assertThat(report.message().contains("Verification stopped after 3 timed-out runs;")).isEqualTo(stoppedEarly);
        if (stoppedEarly) {
            assertThat(report.message()).contains(executed + " of " + runs + " runs executed.");
        }
        assertThat(report.seed()).isEqualTo(seed);
    }

    // ---- Property 2: generated programs match GnuCOBOL ----

    @Provide
    Arbitrary<Program> programsWithAcceptAndDisplay() {
        return ProgramArbitraries.arbitraryProgram().filter(p -> VerifySupport.hasStatement(p, Accept.class)
                && VerifySupport.hasStatement(p, Display.class));
    }

    /**
     * Feature: equivalence-checker, Property 2: Generated programs match GnuCOBOL.
     * Feature: coverage-and-syntax, Property 6: Differential.
     */
    @Property
    @TieredTries(10)
    @Tag("cobc")
    @Tag("slow")
    void generatedProgramsMatchGnuCobol(@ForAll("programsWithAcceptAndDisplay") Program program, @ForAll long seed) {
        CobcAvailability.assumeCobc();
        String printed = new CobolPrinter().print(program);
        // Half of the programs use the spellings that the printer does not know, such as A = (1 OR 2).
        String source = ((seed & 2) == 0 ? printed : SpellingVariants.vary(printed, new Random(seed)).source())
                + (seed % 2 == 0 ? "       END PROGRAM " + program.programId() + ".\n" : "");
        VerificationReport report = new Verifier(VerifySupport.runtimeEntry(), Verifier.defaultCobc())
                .verify(source, VerifySupport.propertyOptions().withSeed(seed));
        assertThat(report.verdict()).as(describe(source, report)).isNotIn(Verdict.FAILED, Verdict.UNAVAILABLE);
    }

    private static String describe(String source, VerificationReport report) {
        StringBuilder sb = new StringBuilder(report.message()).append("\nseed ").append(report.seed());
        report.shrunk().ifPresent(s -> sb.append("\nshrunk input ").append(s.detail().input())
                .append("\nexpected (GnuCOBOL) ").append(s.detail().expected())
                .append("\nactual (Java) ").append(s.detail().actual()));
        report.diagnostics().ifPresent(d -> sb.append("\ndiagnostics ").append(d));
        return sb.append("\n--- COBOL ---\n").append(source).toString();
    }

    // ---- Property 3: the checker detects mutants ----

    private record MutationPair(Path sample, Operator operator) {
        @Override
        public String toString() {
            return sample.getFileName() + " / " + operator;
        }

        long seed() {
            return 1000L + sample.getFileName().toString().hashCode() * 3L + operator.ordinal();
        }
    }

    /** What the checker made of the mutants of one pair. */
    private record MutationResult(List<Mutant> mutants, int detected, List<Mutant> survivors, int invalid) {
    }

    /** Checks the mutants of a pair: all of them, or in the default tier only up to the first that is detected. */
    private static MutationResult check(MutationPair pair) {
        String source = SampleFiles.read(pair.sample());
        TranslationResult translation = Seance.translate(source);
        List<Mutant> mutants = JavaMutator.mutants(translation.javaSource(), pair.operator());
        if (mutants.isEmpty()) {
            System.out.println("MUTATION " + pair + ": no mutants");
            return new MutationResult(mutants, 0, List.of(), 0);
        }
        boolean thorough = dev.seance.core.Tier.current().isThorough();
        VerifyOptions options = VerifySupport.propertyOptions().withSeed(pair.seed());
        int detected = 0;
        int invalid = 0;
        List<Mutant> survivors = new ArrayList<>();
        try (VerifySupport.CompiledCobol cobol = new VerifySupport.CompiledCobol(source)) {
            EquivalenceChecker checker = VerifySupport.checker(cobol, Duration.ZERO);
            for (Mutant mutant : mutants) {
                VerificationReport report = checker.check(source, translation.className(), mutant.source(), options,
                        pair.seed());
                if (report.verdict() == Verdict.FAILED && !report.failures().isEmpty()) {
                    detected++;
                    if (!thorough) {
                        break;
                    }
                } else if (report.verdict() == Verdict.PASSED) {
                    survivors.add(mutant);
                } else {
                    invalid++;
                }
            }
        }
        survivors.forEach(m -> System.out.println("MUTATION " + pair + ": PASSED mutant, line " + m.line() + ": "
                + m.description()));
        System.out.println("MUTATION " + pair + ": " + detected + " detected, " + survivors.size() + " passed, "
                + invalid + " other of " + mutants.size() + " mutants");
        return new MutationResult(mutants, detected, survivors, invalid);
    }

    @Provide
    Arbitrary<MutationPair> mutationPairs() {
        List<MutationPair> pairs = new ArrayList<>();
        for (Path sample : VerifySupport.samples()) {
            for (Operator operator : Operator.values()) {
                pairs.add(new MutationPair(sample, operator));
            }
        }
        return Arbitraries.of(pairs);
    }

    /** Feature: equivalence-checker, Property 3: The checker detects mutants. */
    @Property(generation = GenerationMode.EXHAUSTIVE)
    @Tag("cobc")
    @Tag("slow")
    void theCheckerDetectsMutants(@ForAll("mutationPairs") MutationPair pair) {
        CobcAvailability.assumeCobc();
        MutationResult result = check(pair);
        if (!result.mutants().isEmpty()) {
            assertThat(result.detected()).as("%s: no mutant was detected; PASSED mutants: %s", pair, result.survivors())
                    .isPositive();
        }
    }

    // ---- the same for programs with level-88 names, EVALUATE and size errors ----

    private static final String NEVER_TESTED = "no statement tests this condition name, so its method is never called";

    /**
     * The mutants of the fixtures that do the same as the translation, each with the reason. The key is the program and
     * the description of the mutant. All others must be detected, if not by the first 100 inputs then by more of them.
     */
    private static final Map<String, String> EQUIVALENT = Map.of(
            "menu.cbl: if (wsWeight.value().compareTo(CobolMath.decimal(\"-20.5\")) < 0) {  =>  -20.6",
            "they differ only for -20.6, and a line for S9(3)V9 is cut to four characters",
            "names.cbl: return wsLevel.value().compareTo(CobolMath.decimal(\"7\")) == 0;  =>  8", NEVER_TESTED,
            "names.cbl: return wsLevel.value().compareTo(CobolMath.decimal(\"7\")) == 0;  =>  !=", NEVER_TESTED,
            "names.cbl: return CobolAlphanumeric.compare(wsFlag.value(), \"Y\") == 0;  =>  !=", NEVER_TESTED,
            "names.cbl: return CobolAlphanumeric.compare(wsFlag.value(), \"Y\") == 0;  =>  Z", NEVER_TESTED);

    private static final int MORE_SEEDS = 12;

    @Provide
    Arbitrary<MutationPair> newSyntaxPairs() {
        List<MutationPair> pairs = new ArrayList<>();
        for (String name : List.of("menu", "names", "size-errors")) {
            Path file = RepoPaths.root().resolve("seance-core/src/test/resources/fixtures/mutants/" + name + ".cbl");
            for (Operator operator : Operator.values()) {
                pairs.add(new MutationPair(file, operator));
            }
        }
        for (Operator operator : Operator.values()) {
            pairs.add(new MutationPair(RepoPaths.samples().resolve("ticket-pricing.cbl"), operator));
        }
        return Arbitraries.of(pairs);
    }

    /** Feature: coverage-and-syntax, Requirement 10.3: mutants of the new syntax are detected. */
    @Property(generation = GenerationMode.EXHAUSTIVE)
    @Tag("cobc")
    @Tag("slow")
    void mutantsOfTheNewSyntaxAreDetected(@ForAll("newSyntaxPairs") MutationPair pair) {
        CobcAvailability.assumeCobc();
        MutationResult result = check(pair);
        assertThat(result.invalid()).as("%s: mutants that do not compile or run", pair).isZero();
        if (!dev.seance.core.Tier.current().isThorough()) {
            assertThat(result.detected() > 0 || result.mutants().isEmpty()).as(pair.toString()).isTrue();
            return;
        }
        // A mutant that the first inputs miss is either equivalent, and then listed, or found by other inputs.
        List<String> undetected = result.survivors().stream().filter(m -> !detectedByMoreInputs(pair, m))
                .map(m -> name(pair, m)).toList();
        List<String> equivalent = result.mutants().stream().map(m -> name(pair, m)).filter(EQUIVALENT::containsKey)
                .toList();
        assertThat(undetected).as(pair.toString()).containsExactlyElementsOf(equivalent);
    }

    private static String name(MutationPair pair, Mutant mutant) {
        return pair.sample().getFileName() + ": " + mutant.description();
    }

    private static boolean detectedByMoreInputs(MutationPair pair, Mutant mutant) {
        String source = SampleFiles.read(pair.sample());
        String className = Seance.translate(source).className();
        try (VerifySupport.CompiledCobol cobol = new VerifySupport.CompiledCobol(source)) {
            EquivalenceChecker checker = VerifySupport.checker(cobol, Duration.ZERO);
            for (int k = 1; k <= MORE_SEEDS; k++) {
                long seed = pair.seed() + k;
                if (checker.check(source, className, mutant.source(),
                        VerifySupport.propertyOptions().withRuns(200).withSeed(seed), seed).verdict() == Verdict.FAILED) {
                    System.out.println("MUTATION " + pair + ": detected with seed " + k + " of more inputs, line "
                            + mutant.line() + ": " + mutant.description());
                    return true;
                }
            }
        }
        return false;
    }
}
