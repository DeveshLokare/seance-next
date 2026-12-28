# Design Document

## Overview

The new syntax fits the v1 architecture: each construct becomes a new AST record (or is expanded to existing ones while parsing), and the emitter maps it to plain Java. The coverage report reuses the real parser in a recovering mode, so it can never disagree with what `translate` accepts.

## Probe table

| Probe | Checks |
|---|---|
| S1 | size error per verb; several receivers; ROUNDED; signed and unsigned; negative into unsigned with a Size_Error_Phrase |
| S1b to S1e | order and nesting of the phrases, `END-` words; malformed forms |
| S1f, S1i | limits, signs, large intermediate results, zero divisors in expressions; `0 ** 0` |
| S1g, S1h, S10c | an empty WHEN and NEXT SENTENCE in a phrase |
| S2 | only `NOT ON SIZE ERROR` present, on overflow and on zero divisor |
| S3 | `REMAINDER` with truncated, rounded and decimal quotients; negative operands; size error of the quotient only and of the remainder only |
| S3b to S3e | `REMAINDER` with shared items, 18 digits, `ROUNDED`; malformed forms |
| S18, S19, S20 | decimals of a quotient; constant folding; `ADD` with several addends and receivers |
| S4 | 88-level lookup: lists, ranges, alphanumeric padding, figurative values; reversed range; `SET` with several names |
| S5 | `EVALUATE`: `ALSO`, `ANY`, `NOT`, `THRU`, `TRUE`/`FALSE`, stacked `WHEN`, partial conditions; a branch that changes the subject |
| S5f to S5o | more EVALUATE forms, compared for eight values; malformed WHENs; an empty WHEN at the end of another WHEN |
| S6 | abbreviated conditions, with `NOT` in each position |
| S6b to S6f | abbreviations with arithmetic, sign conditions, level-88 names and parentheses |
| S7 | `INITIALIZE` elementary, group, `REPLACING`, items with VALUE |
| S7b to S7g | `INITIALIZE` with `FILLER`, repeated targets and every kind of value; values that no `MOVE` allows; other phrases; a category named twice |
| S8 | continuation of literals (short previous line, doubled quote at the break) and words; `*>`; format directives switched mid-file; tabs and long lines in free format |
| S9 | `HIGH-VALUES`, `LOW-VALUES`, `QUOTES`, `ALL 'AB'` in MOVE, DISPLAY and comparisons |
| S10, S10b | `NEXT SENTENCE` versus `CONTINUE` inside nested IFs, inline PERFORMs and EVALUATE; statements that it always skips |
| S16 | `NOT` before a comparison that starts with `ZERO` |
| S13 | `FILLER`, unnamed items, levels, level 88 with every kind of value; malformed forms |
| S14 | `ALL literal` in VALUE, MOVE, DISPLAY and comparisons, text and numeric |
| S12 | commas and semicolons as separators; a period that touches the next word |
| S11 | levels 02 to 49, `FILLER`, unnamed items, an `EXIT` paragraph, `END PROGRAM` |
| S11b to S11h | `EXIT` paragraphs as targets of `PERFORM`, `EXIT` elsewhere; the name, case and period of `END PROGRAM`; a second program |

Recorded on 2026-12-26 in the Dev_Image. The results are in `semantics-verified.md` and the rules in `semantics-syntax.md`. They corrected three expectations: the quotient used for `REMAINDER`, reversed 88-level ranges (accepted) and an empty last `WHEN` (accepted).

## Steering split

`cobol-semantics.md` stays `inclusion: always` but shrinks to: source of truth, supported subset, and links. The rest moves unchanged into files with `inclusion: fileMatch`:

| File | Matches |
|---|---|
| `semantics-data.md` (with control flow and code style) | `**/seance-runtime/**`, `**/translate/**`, `**/semantic/**` |
| `semantics-syntax.md` | `**/source/**`, `**/lexer/**`, `**/parser/**`, `**/ast/**`, `**/print/**`, `**/semantic/**` |
| `semantics-io-inputs.md` | `**/verify/**`, `**/CobolIO*` |
| `semantics-verified.md` (the table) | `verification/**`, `**/seance-runtime/**`, `**/probe/**` |

Later milestones add their own topic file. References to `cobol-semantics.md` in code comments, README and specs keep working because the file still exists.

## Coverage report

```java
public record Finding(String construct, String message, int line, int column) { }
public record CoverageReport(List<Finding> findings, Map<String, Integer> counts,
        int statements, int supported, Optional<Finding> stoppedAt) {
    public boolean complete() { return stoppedAt.isEmpty(); }
}
```

The implementation differs from the first draft of this section, which had a `Diagnostics` object and an `Unparsed` node:

- `UnsupportedFeatureException` gains `construct()`, a short stable name (`EVALUATE`, `OCCURS`, `COMP-3`). Existing constructors derive it from the call sites; the messages do not change.
- The parser and the Validator take an optional `CoverageCollector`. `translate` passes none, and the first error is thrown. With a collector they record the Finding, move the `TokenCursor` to the Recovery_Point, and put a `CONTINUE` in place of the statement. That program is never emitted.
- A statement is skipped only to the next verb, so the statements inside `READ ... AT END` or `EVALUATE` are still scanned. Until the sentence ends, words that start no statement (`WHEN`, `NOT AT END`, `END-READ`) are taken as the rest of the skipped one.
- The lexer always reads the whole source and returns its errors. An unreadable character inside a skipped statement (`EXEC SQL ... :NAME`) is ignored; anywhere else it ends the scan.
- Names declared in skipped data entries are "uncertain", and so is every undeclared name once a `COPY` was skipped. The Validator checks only the parts of a statement that do not use them (a variable exponent, for example). A skipped `COPY` explains only errors behind it, and its `REPLACING` text is not read as COBOL. After `DECIMAL-POINT IS COMMA` a scan reads `1,5` as one number.
- The Validator also runs with the collector, so its unsupported cases (division in a condition, for example) are listed too. Findings of all stages are merged by position.
- `CoverageMain` in `seance-core` backs the two scripts. It reads files as ISO-8859-1 and never runs `cobc`.

## Source format

`SourceNormalizer` keeps returning lines, with two changes:

- A new `LineAssembler` drops inline comments and joins continuation lines before the `Lexer` runs. It follows literals across lines, because both depend on whether one is open. The lexer still sees only complete lines.
- `NormalizedLine` maps each part of its text to the original line and column.

`>>SOURCE` lines are consumed by the normalizer. No format is guessed: free-format text without a directive fails with a message that names the directive, and `cobc` receives the user's text unchanged, so both sides read the same format.

## AST

| Construct | AST |
|---|---|
| 88-level | `ConditionName(name, List<ValueRange>)` in `DataItem.conditionNames()` |
| condition-name use | `ConditionNameTest(Identifier)`, a `Condition` |
| `SET ... TO TRUE` | `SetTrue(List<Identifier>)` |
| `EVALUATE` | `Evaluate(subjects, List<WhenBranch>)`; a `WhenBranch` has its `WhenPhrase`s and statements, and none of the former for `WHEN OTHER`; sealed `EvaluateSubject` and `WhenObject` |
| Size_Error_Phrase | `Optional<SizeErrorPhrase>` on the ten arithmetic records, which share the sealed interface `Arithmetic`; `blocks()` gives both branches. An `END-` word alone leaves no trace |
| `REMAINDER` | `Optional<Identifier> remainder` on the two `DIVIDE ... GIVING` records |
| `INITIALIZE` | `Initialize(targets, replacing)`, where `replacing` is a list of `Replacement(category, value)`; `valueFor(item)` gives what an item gets, or null |
| `EXIT` | `Exit()`; the parser rejects it directly in front of another `WHEN` (S11i) |
| `END PROGRAM` | leaves no trace |
| `NEXT SENTENCE` | `NextSentence()`, always inside a `Sentence(statements)`; other sentences leave no trace in the AST |
| abbreviated condition | expanded to `And`/`Or`/`Relational`; no node |

A `FILLER` gets the name `FILLER n`, which no program can write, so every map keyed by name keeps working. It has a Java field only when it has level-88 entries.

## Emission

```java
// 88 MID-GRADE VALUES 11 THRU 20 30
private boolean isMidGrade() {
    return wsGrade.value().compareTo(CobolMath.decimal("11")) >= 0
            && wsGrade.value().compareTo(CobolMath.decimal("20")) <= 0
            || wsGrade.value().compareTo(CobolMath.decimal("30")) == 0;
}
```

A Condition_Name expands to ordinary relations (`ConditionName.test`), so the emitter, the comparison rules and the `SchemaBuilder` need nothing of their own for it.

- **EVALUATE** becomes `if / else if / else`. A subject that is an arithmetic expression or a condition is computed once into a local. A Java `switch` is not used: ranges, `ALSO` and padding rules do not fit it. `Evaluate.tests` turns a WHEN phrase into ordinary conditions, and the Validator, the emitter and the `SchemaBuilder` work on those. The chain itself cannot be split over methods: large branches move to helpers, and a chain of more than 60,000 characters is a TranslationException.
- **Size errors** use a new runtime method. A single receiver that cannot divide by zero is tried in the `if` itself (`if (wsA.tryStore(...)) { ... } else { ... }`); otherwise there is a flag:

```java
boolean sizeError = !wsA.tryStore(wsA.value().add(CobolMath.decimal("10")));
sizeError |= !wsB.tryStore(wsB.value().add(CobolMath.decimal("10")));
if (sizeError) { ... } else { ... }
```

  `tryStore` and `tryStoreRounded` return false and leave the field unchanged when the rounded value needs more than `i` integer digits. A zero divisor still raises `SizeError`; the statement catches it and sets the flag. Statements without the phrase keep using `store`.
- **REMAINDER** is computed first, by `CobolMath.remainder(dividend, divisor, wsQ.decimalDigits())`, into a local, because storing the quotient may change the operands. **ADD** needs a local for the sum when a receiver that is also one of several addends is followed by another receiver (S20).
- **INITIALIZE** becomes one store per item (`DataItem.initializedItems`), with the code of a MOVE of that value. A group too large for one method is cut into parts, which `MethodSplitter` treats like statements.
- **Constant folding** (`ConstantFolding`, S19) decides which products are the literal 0 and which powers wrap around.
- **NEXT SENTENCE** needs sentence boundaries. The parser keeps a sentence together as a `Sentence` only when it contains NEXT SENTENCE, and the printer gives it its own period. The emitter wraps it in a labelled block and emits `break sentence;`. At the end of a sentence (`ELSE NEXT SENTENCE.`) no jump is needed. Java rejects unreachable statements, so what a NEXT SENTENCE always skips is left out, with a comment (`SentenceFlow`). A helper method that contains a jump returns `true`, and its caller jumps on.
- **Figurative constants** other than zero and spaces are filled to the length of the other operand.

## Input generation

`SchemaBuilder` collects constants from three more places: Condition_Name values, `WHEN` values and range ends. For ranges it also adds the values just outside: numbers had them already as the neighbours of every constant, but the line of an item with decimals can be too short for a neighbour (`500.01` in `9(3)V99`), so a `THRU` also adds the closest number that fits. The caps of 16 per program (numeric) and per item (alphanumeric) rise to 64, because one `EVALUATE` can use up 16.

A higher cap alone dilutes the random choice: a menu of 60 codes reached 16 branches in 100 runs instead of 11, and a program that adds two inputs reached fewer than before. With more than 6 constants each numeric target therefore gets its own share (`ItemConstants`), and the first inputs go through it in order, as they do for text literals. All 60 codes are reached. Behind that the constants come twice more, in every second input and with the targets taking turns, because `A = 5 AND B > 9` needs a constant of A together with another B. The limit is 6 because that is the most any v1 sample has.

For items in a statement with a Size_Error_Phrase it records whether they are part of a divisor (`SizeErrorRole`). Inputs 1 to 3 then use zero divisors, large operands and ones; a zero is also allowed at random.

**Consequence:** inputs for a given seed change for programs with more than 6 constants, with text compared by order, or with a `THRU` whose neighbour does not fit. All others, and with them the six v1 samples, keep their inputs.

## Mutants

`JavaMutator` changes one site inside one line. `COMPARISON` also finds comparisons inside longer conditions, and `DECIMAL_LITERAL` already covered numeric values of level-88 names, `WHEN` and `SET`. New operators:

| Operator | Site | Mutant |
|---|---|---|
| `TEXT_LITERAL` | text in `CobolAlphanumeric.compare` and `store` | last character replaced by the next one |
| `FIGURATIVE` | `CobolMath.ZERO`, `fill('0')`, `fill(' ')` | 1, `'1'`, `'X'` |
| `SIZE_ERROR` | `if (sizeError)`, `if (a.tryStore(...))`, both also negated; `= !a.tryStore`; `= true` in the catch; `\|=` | test turned round; `false`; `=`, which forgets an earlier failure |

The text of `DISPLAY` and `VALUE`, and the `!` in front of a level-88 method or a parenthesis, are no sites. A mutant holds a whole source, so Haunt the Java builds only the one it needs (`count`, `mutant`, `isMutant`).

## Correctness properties

1. **Coverage agrees with translate.** For any source, `coverage` has no Findings and is complete if and only if the Front_End and Validator accept it; otherwise it contains the thrown error. *Requirements 2.1, 2.2, 2.4*
2. **Coverage finds every insertion.** Inserting k unsupported statements at random statement positions of a generated program yields exactly k Findings at those lines. *2.3, 2.5, 2.7*
3. **Formats are equivalent.** A program printed in fixed format, with random continuation breaks, and in free format parses to equal ASTs. *4.1 to 4.5*
4. **Abbreviations expand correctly.** An abbreviated condition and its written-out form evaluate alike in `cobc` and in Java. *8.1, 8.2*
5. **Size errors match an oracle.** For random operands and PICs, `tryStore` refuses exactly the values whose rounded integer part exceeds the PIC. *7.2, 7.4*
6. **Differential.** Random programs with the new constructs match `cobc`. The AST generator covers the constructs, and `SpellingVariants` writes half of the programs with the forms that leave no trace in the AST: abbreviations, lists of values, word operators, `END-` words, the other order of the phrases. *10.2*

Mutants of the new syntax are checked on three fixtures (`fixtures/mutants`): the thorough tier verifies every mutant, and the test names each undetected one with its reason. *10.3*

## Error handling

| Case | Result |
|---|---|
| unsupported construct | as before, plus `coverage` in the 422 body |
| malformed new syntax | ParseException at the offending token |
| internal error during a scan | incomplete report; `translate`'s own error is still returned |

## Risks

- **Recovery can cascade.** Property 2 guards against it. When recovery cannot be made reliable for a construct, stopping there with an incomplete report is better than false Findings.
- **The change touches every parser class.** It is done first, with no new syntax, while the existing 1,000+ tests still describe the behaviour exactly.
