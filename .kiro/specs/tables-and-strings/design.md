# Design Document

## Overview

A table becomes either a Java array of v1 fields or a set of computed views on a `CobolRecord`. String statements become small builder-style runtime calls. Functions become static methods.

## Probe table

| Probe | Checks |
|---|---|
| A1 | subscript 0, n, n + 1 and negative, for reading and storing, with `-debug` |
| A2 | when the check happens: `MOVE X TO E(I) E(J)` with a bad J; subscripts changed by the same statement |
| A3 | `DEPENDING ON`: group length in MOVE, DISPLAY and comparison; value out of range |
| A4 | VALUE in tables; `INITIALIZE` of a table; nested tables |
| A5 | `SEARCH` with `VARYING`, start index out of range; index value after a failed search |
| A6 | `SEARCH ALL`: probe order on duplicates and on unsorted data |
| A7 | `PERFORM VARYING ... AFTER`: order of setting and testing |
| R1 | reference modification: length 0, past the end, on numeric items, as a target |
| R2 | `STRING`: pointer 0 or too large, overflow, overlapping operands |
| R3 | `UNSTRING`: adjacent delimiters, `ALL`, numeric targets, more or fewer targets than fields |
| R4 | `INSPECT`: every phrase, overlapping matches, several phrases in one statement |
| F1 | each function: value and DISPLAY form, invalid arguments |
| F2 | `COB_CURRENT_DATE`: effect on `CURRENT-DATE` and on every `ACCEPT ... FROM` form; fractions of a second and the time-zone part |

A preliminary run showed that a function result can be displayed with extra leading and trailing zeros: `FUNCTION NUMVAL('-1.5')` starts with `-00000001.5000`. F1 therefore displays each function on a line of its own, between brackets.

## Tables

- **Array form** (no byte view needed):

```java
// L12: 05 WS-SCORE PIC 9(3) OCCURS 10
private final CobolTable<CobolNumeric> wsScore = CobolTable.of(10, () -> new CobolNumeric(3, 0, false));
...
wsScore.at(wsI).store(...);
```

  `at` checks the range and throws `DataAbort`. A group with several elementary items gives one `CobolTable` per item, so `NAME(I)` and `AGE(I)` stay readable.
- **Byte form**: `CobolRecord` provides `TextField at(...)`, and so on, from a base offset and one stride per level.
- Subscripts of all operands are evaluated before the statement stores anything, unless A2 shows otherwise.
- `DEPENDING ON` always uses the byte form; the group's length is computed at each use.
- An Index_Name is an occurrence number in a small `CobolIndex` class. Its byte offset is never visible in the supported subset.

`Identifier` becomes `DataRef(name, qualifiers, subscripts, refMod)`. Statements that name targets take `DataRef`.

`SEARCH` becomes a labelled `for` loop with `break`; `SEARCH ALL` calls `CobolTable.binarySearch`, with the probe order from A6.

## Strings

```java
CobolString.into(wsLine, wsPtr)
        .bySize(wsFirst.value())
        .until(wsLast.value(), " ")
        .onOverflow(() -> { ... });
```

The branches of the overflow phrases are emitted as `if` statements on the returned flag, not lambdas, so that later `GO TO` and `EXIT PERFORM` inside them work. The same holds for `CobolUnstring` and `CobolInspect`.

## Functions

`FunctionCall(name, args)` is an `Expression` (numeric) or a text operand. A table in the core gives each function's argument rule, result category and result size; the Validator and the emitter both read it. `CobolFunctions` in the runtime holds the implementations. Results with fractions use `BigDecimal`, and never `double`.

## Fixed clock

- `InputGenerator` adds a clock value to `TestInput` only if the program reads the date, so inputs of other programs do not change.
- COBOL side: `COB_CURRENT_DATE` in the child's environment. Java side: a field in the harness Input_Frame that sets `CobolClock` before `main`. The frame version number goes up.
- `CobolClock` uses the system clock by default, which is what a downloaded program gets.
- If F2 shows that some `ACCEPT ... FROM` form ignores the variable, that form stays unsupported.

## Child environment

The COBOL child now depends on `COB_*` variables, so its environment becomes an allowlist: what the libcob runtime needs to start, plus what the Verifier sets. Nothing else from the server's environment is passed on, in particular no API key.

## Correctness properties

1. **Array and byte forms agree** for every program that allows both. *Requirement 2.7*
2. **Bounds.** For a random table and subscript, the Java aborts if and only if the subscript is outside 1 to n. *2.5*
3. **STRING, UNSTRING and INSPECT match `cobc`** on random text over a three-letter alphabet, which makes matches and overlaps common. *5.1 to 5.5*
4. **SEARCH agrees with a linear reference** on sorted tables with unique keys. *3.3, 3.4*
5. **Repeatable dates.** Two verifications with the same seed give equal reports at different times. *7.2*
6. **Differential.** *8.3*

## Risks

- **`INSPECT` and `UNSTRING` have many phrase combinations.** Property 3 puts many cases in one compiled program to keep the test time low.
- **Function result formats** are the least documented part. A function whose DISPLAY form has no simple rule is dropped from the list instead of approximated.
