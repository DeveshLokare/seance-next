package dev.seance.core.ast;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** {@code EVALUATE}: the first branch with a matching WHEN runs, and no other. */
public record Evaluate(List<EvaluateSubject> subjects, List<WhenBranch> branches, int line, int column,
                       String statementText) implements Statement {

    public Evaluate {
        subjects = List.copyOf(subjects);
        branches = List.copyOf(branches);
        Objects.requireNonNull(statementText, "statementText");
        if (subjects.isEmpty() || branches.isEmpty() || branches.get(0).isOther()) {
            throw new IllegalArgumentException("EVALUATE needs a subject and a WHEN");
        }
        for (WhenBranch b : branches) {
            if (b.isOther() && b != branches.get(branches.size() - 1)) {
                throw new IllegalArgumentException("WHEN OTHER must be last");
            }
            for (WhenPhrase p : b.phrases()) {
                if (p.objects().size() != subjects.size()) {
                    throw new IllegalArgumentException("a WHEN needs one object for each subject");
                }
            }
        }
    }

    @Override
    public List<List<Statement>> blocks() {
        return branches.stream().map(WhenBranch::statements).toList();
    }

    /**
     * What a WHEN phrase stands for, as ordinary conditions that must all hold: none when it always matches.
     *
     * @return empty when it never matches (TRUE against FALSE)
     */
    public Optional<List<Condition>> tests(WhenPhrase phrase) {
        List<Condition> out = new ArrayList<>();
        for (int i = 0; i < subjects.size(); i++) {
            EvaluateSubject subject = subjects.get(i);
            switch (phrase.objects().get(i)) {
                case WhenObject.Any any -> {
                }
                case WhenObject.Partial p -> out.add(p.condition());
                case WhenObject.Range r when subject instanceof EvaluateSubject.Of s -> out.add(range(s.value(), r));
                case WhenObject.Test t when subject instanceof EvaluateSubject.Truth s ->
                        out.add(s.value() ? t.condition() : new Not(t.condition()));
                case WhenObject.Truth t when subject instanceof EvaluateSubject.Test s ->
                        out.add(t.value() ? s.condition() : new Not(s.condition()));
                case WhenObject.Truth t when subject instanceof EvaluateSubject.Truth s -> {
                    if (t.value() != s.value()) {
                        return Optional.empty();
                    }
                }
                default -> throw new IllegalStateException("a WHEN object does not fit its subject");
            }
        }
        return Optional.of(out);
    }

    private static Condition range(Expression subject, WhenObject.Range r) {
        if (r.high().isEmpty()) {
            return new Relational(subject, r.negated() ? RelOp.NE : RelOp.EQ, r.low());
        }
        Condition within = new And(new Relational(subject, RelOp.GE, r.low()),
                new Relational(subject, RelOp.LE, r.high().get()));
        return r.negated() ? new Not(within) : within;
    }
}
