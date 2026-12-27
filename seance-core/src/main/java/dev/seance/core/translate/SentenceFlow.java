package dev.seance.core.translate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import dev.seance.core.ast.Arithmetic;
import dev.seance.core.ast.Condition;
import dev.seance.core.ast.Evaluate;
import dev.seance.core.ast.If;
import dev.seance.core.ast.NextSentence;
import dev.seance.core.ast.Sentence;
import dev.seance.core.ast.Statement;
import dev.seance.core.ast.WhenBranch;

/**
 * Where the NEXT SENTENCE statements of a program lead. Java rejects a statement that can never be reached, so the emitter has
 * to know what lies behind a jump; and a jump from the last place of a sentence needs no code at all.
 */
final class SentenceFlow {

    /** The NEXT SENTENCE statements with nothing left to skip, by identity. */
    private final Set<Statement> atEnd = Collections.newSetFromMap(new IdentityHashMap<>());

    /** Must be called before anything is asked about the statements of {@code sentence}. */
    void enter(Sentence sentence) {
        markEnd(sentence.statements());
    }

    private void markEnd(List<Statement> statements) {
        List<Statement> live = reachable(statements);
        if (live.isEmpty()) {
            return;
        }
        switch (live.get(live.size() - 1)) {
            case NextSentence n -> atEnd.add(n);
            case If i -> i.blocks().forEach(this::markEnd);
            case Evaluate e -> e.blocks().forEach(this::markEnd);
            case Arithmetic a -> a.blocks().forEach(this::markEnd);
            default -> {
                // A PERFORM would run its body again.
            }
        }
    }

    /** Whether the sentence simply goes on (and ends) behind this NEXT SENTENCE. */
    boolean isAtEnd(NextSentence n) {
        return atEnd.contains(n);
    }

    /** The statements up to the first one that always jumps; the others can never run. */
    static List<Statement> reachable(List<Statement> statements) {
        for (int k = 0; k < statements.size(); k++) {
            if (jumps(statements.get(k))) {
                return statements.subList(0, k + 1);
            }
        }
        return statements;
    }

    /** Whether the statement always ends in a NEXT SENTENCE. */
    private static boolean jumps(Statement s) {
        return switch (s) {
            case NextSentence n -> true;
            case If i -> alwaysJumps(i.thenBranch()) && alwaysJumps(i.elseBranch());
            case Evaluate e -> {
                List<Arm> arms = arms(e);
                yield arms.get(arms.size() - 1).always() && arms.stream().allMatch(a -> alwaysJumps(a.branch().statements()));
            }
            // One of the two branches always runs; without a phrase, or with an empty branch, it goes on.
            case Arithmetic a -> a.sizeError()
                    .map(p -> alwaysJumps(p.onError()) && alwaysJumps(p.notOnError())).orElse(false);
            default -> false;
        };
    }

    static boolean alwaysJumps(List<Statement> statements) {
        return statements.stream().anyMatch(SentenceFlow::jumps);
    }

    /** Whether the Java code of these statements always ends in a jump, so that nothing may follow it. */
    boolean neverCompletes(List<Statement> statements) {
        return alwaysJumps(statements) && !endsAtEnd(statements);
    }

    private boolean endsAtEnd(List<Statement> statements) {
        List<Statement> live = reachable(statements);
        Statement last = live.get(live.size() - 1);
        return last instanceof NextSentence n ? isAtEnd(n) : endsAtEnd(last.blocks().get(0));
    }

    /** Whether some NEXT SENTENCE that can be reached here needs a jump in Java that leaves these statements. */
    boolean needsJump(List<Statement> statements) {
        return reachable(statements).stream().anyMatch(s -> switch (s) {
            case NextSentence n -> !isAtEnd(n);
            case Evaluate e -> arms(e).stream().anyMatch(a -> needsJump(a.branch().statements()));
            case Sentence inner -> false; // its jumps end inside it
            default -> s.blocks().stream().anyMatch(this::needsJump);
        });
    }

    // ------------------------------------------------------------------ EVALUATE

    /**
     * A branch of an EVALUATE that can be reached.
     *
     * @param tests one list per WHEN phrase that can match; empty for a branch that never runs
     */
    record Arm(WhenBranch branch, boolean always, List<List<Condition>> tests) {
    }

    /** The branches up to the first one that always matches (WHEN OTHER, or a WHEN with only ANY). */
    static List<Arm> arms(Evaluate e) {
        List<Arm> arms = new ArrayList<>();
        for (WhenBranch b : e.branches()) {
            List<List<Condition>> tests = b.phrases().stream().map(e::tests).flatMap(Optional::stream).toList();
            boolean always = b.isOther() || tests.stream().anyMatch(List::isEmpty);
            arms.add(new Arm(b, always, tests));
            if (always) {
                break;
            }
        }
        return arms;
    }
}
