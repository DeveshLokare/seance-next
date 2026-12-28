# Design Document

## Overview

Two storage forms share one interface, so statement translation does not care which one it uses:

```java
public interface NumericItem { BigDecimal value(); void store(BigDecimal x); boolean tryStore(BigDecimal x); String display(); /* ... */ }
public interface TextItem    { String value(); void store(String s); /* ... */ }
```

`CobolNumeric` and `CobolAlphanumeric` implement them unchanged. New view classes implement them on a slice of a `CobolRecord`.

| Runtime class | Role |
|---|---|
| `CobolRecord` | a `byte[]` with a length; creates views |
| `ZonedField`, `PackedField`, `BinaryField` | numeric views |
| `TextField` | alphanumeric and group views |
| `EditedField` | view or plain object with an edit mask |
| `EditMask` | a compiled edited PIC: `format(BigDecimal)`, `parse(String)` |
| `DataAbort` | unchecked; ends the program with status 1 |

Bytes map to characters one to one through ISO-8859-1, as in `CobolIO`.

## Probe table

| Probe | Checks |
|---|---|
| B1 | bytes of DISPLAY, `COMP-3` (even and odd digits, unsigned), `COMP`, `COMP-5` for positive, negative and zero, shown with `FUNCTION HEX-OF` |
| B2 | sizes for 1 to 18 digits |
| B3 | overflow: `COMP`, `COMP-5` and `COMP-3`, with and without a Size_Error_Phrase |
| B4 | group MOVE, comparison, DISPLAY and VALUE; group to numeric item and back |
| B5 | `REDEFINES`: elementary, group, chained, larger and smaller than the original |
| B6 | every editing symbol, floating strings, zero, negative, overflow, `BLANK WHEN ZERO` |
| B7 | the MOVE matrix: every source category to every target category |
| B8 | invalid data in arithmetic, MOVE, comparison and `IS NUMERIC`, with `-debug` |
| B9 | `SIGN` clauses, `JUSTIFIED`, `SYNC` padding |
| B10 | `ACCEPT` into each category |
| B11 | stdout written before a Data_Abort, and the exit status |
| B12 | `**` with a variable exponent: zero, one, negative, large; base zero, one, negative, many decimals; each with and without a Size_Error_Phrase, in conditions, and inside a longer expression |
| B13 | digits of long powers (`1.000416667 ** 360`, `1.1 ** 9999`) before and after a further `*` or `/`; run time and result near GnuCOBOL's limits |
| B14 | `PIC A`: VALUE, MOVE from and to every category, DISPLAY, comparison, ACCEPT and arithmetic with characters that are not letters, with `-debug`; `INITIALIZE` with each category; mixed pictures such as `AA99` and `A9X` |
| B15 | several receivers for every verb and form: receivers that are operands, repeated receivers, `ROUNDED` on some, a size error in the first, middle, last and in all, division by zero, in both size-error branches |

Preliminary results for B12 (Dev_Image, 2026-12-27): `2 ** -3` is 0.125, `0 ** -1` is 0 without a size error, `0 ** 0` stores 1 and runs the ON SIZE ERROR branch, `-2 ** 3` is -8 and `1.005 ** 480` is 10.957453671 in `V9(9)`. `2 ** 0.5` gives 1.414213562 and `-4 ** 0.5` a size error; fractional exponents stay out of scope.

Preliminary results for B14 (test image, 2026-12-28, without `-debug`): `MOVE '1-c'` and `ACCEPT` of `1$ x` store the characters as they are. Moves between `PIC A` and numeric items, numeric literals or `ZERO` are "invalid MOVE statement". `INITIALIZE` gives spaces; `REPLACING ALPHANUMERIC` leaves the item alone and `REPLACING ALPHABETIC` sets it. `MOVE 7` to `PIC AA99` gives `7` and three spaces. `cobc` also compiles a comparison of `PIC A` with a number (Requirement 7.6).

Preliminary results for B15, with A `PIC 99` = 95, B `PIC 999` = 95, N `PIC 9` = 2:

| Statement | Result |
|---|---|
| `SUBTRACT A FROM A B` | A 0, B 95: A is read again |
| `SUBTRACT A 1 FROM A B` | A 1, B 1: the sum 96 is computed once (unsigned items drop the sign) |
| `MULTIPLY N BY N A B` | N 4, A 80, B 380: N is read again |
| `DIVIDE N INTO N A B` | N 1, A 95, B 95: N is read again |
| `MULTIPLY N BY 3 GIVING N A B` | 6 in all three: computed once |
| `COMPUTE N A B = N + 1` | 3 in all three: computed once |
| `ADD 99 N GIVING A B` with a Size_Error_Phrase | A stays 95, B 101, only the ON SIZE ERROR branch |
| `COMPUTE A B = 60 / Z`, Z zero | both unchanged, with and without the phrase |
| `DIVIDE ... GIVING A B REMAINDER N` | "unexpected REMAINDER" |

## Why the reference is built with `-debug`

Without it, `COMPUTE N = X + 1` with `A1 ` in X gives an arbitrary number, and later milestones would have to reproduce writes past the end of a table. That is undefined behaviour, not program meaning. With `-debug` GnuCOBOL stops with a message on stderr and status 1. Séance's runtime does the same with `DataAbort`, and the existing comparison rule (both CRASHED, equal output) already covers it.

The report states this limit openly: *"The original is run with GnuCOBOL's run-time checks on. A program that relies on invalid data stops instead."*

**Alternative considered:** compile without `-debug` and call such runs inconclusive. Rejected, because Séance would first have to detect them, and the detection is exactly what `-debug` provides.

## Storage_Planner

Pure function `Program → StoragePlan`, run after validation:

1. Collect reasons per Record: group operand, `REDEFINES`, and hooks for later milestones (table, reference modification, file record, `CALL` argument).
2. No reason: Plain_Record. Otherwise compute offsets for the whole Record, including `SYNC` slack.
3. A level 01 `REDEFINES` joins both Records into one Byte_Record of the larger size.

`StoragePlan` is also what the comments in the generated Java use (`// bytes 0-19 of WS-EMPLOYEE`).

```java
// L9: 01 WS-EMPLOYEE (group, 26 bytes)
private final CobolRecord wsEmployee = new CobolRecord(26);
// L10: 05 WS-NAME PIC X(20)
private final TextField wsName = wsEmployee.text(0, 20);
// L11: 05 WS-PAY PIC S9(9)V99 COMP-3
private final PackedField wsPay = wsEmployee.packed(20, 9, 2, true);
```

A plain `COMP` or `COMP-3` item uses `CobolNumeric`, because without a byte view only its digits are visible. A plain `COMP-5` item uses `BinaryField` on its own record, because its range is not decimal.

## Edited pictures

`PicParser` returns a new `EditedPic(category, symbols, digits, scale)`. `EditMask` formats in the order of the standard: align digits, simple insertion, floating insertion, zero suppression, sign. It is tested on its own against `cobc` with many masks compiled into one program, which is far faster than one program per mask.

## Powers

`CobolMath.power(BigDecimal, BigDecimal)` stands next to the v1 method, which stays for literal exponents so that existing Java does not change. A positive whole exponent multiplies exactly as far as GnuCOBOL does; a negative one divides 1 by the positive power with the digits of `CobolMath.divide`, if B12 confirms it. The size-error flag for `0 ** 0` cannot be a thrown `SizeError`, because the value is stored as well. The Validator today rejects `X ** 0` together with a Size_Error_Phrase for this reason; that rule goes away when the flag exists, or is widened to every exponent that can be zero.

## Alphabetic pictures

`AlphanumericPic` gains the category (alphanumeric or alphabetic) and, for mixed pictures, only the length, because `cobc` treats `AA99` like `X(4)`. The Java uses `CobolAlphanumeric` or `TextField` as for `PIC X`; only the Validator (moves) and `INITIALIZE` look at the category. `PicParser` keeps rejecting `A`, `X` or `9` mixed with editing symbols other than `B 0 /`.

## Several receivers

Every arithmetic AST record holds a `List<RoundTarget>`, as `AddTo` does today, and `ADD ... TO ... GIVING` becomes an `AddGiving` with one more addend. The emitter reuses the code of `AddTo`: a temporary for a result that is computed once, one store per receiver, and one flag for the size error. With a single receiver it writes the same Java as before. The quotient of `DIVIDE` and the value of `COMPUTE` must be computed before the first store, so a division by zero leaves every receiver alone.

`MOVE` and `ADD ... TO` already take several receivers and do not change.

## Names

`Identifier` gains `List<String> qualifiers`. After resolution every reference carries the identity of its `DataItem`, and the emitter, schema and name map use that identity instead of the bare name. This replaces every `Map<String, DataItem>` in `JavaEmitter`, `SchemaBuilder` and `Validator`. In API maps the key stays the bare name when it is unique and becomes `NAME OF GROUP` when it is not.

## Correctness properties

1. **Storage forms agree.** Any program valid as Plain gives the same output when forced to bytes. *Requirement 2.4*
2. **Encode and decode are inverse** for every usage and PIC, for every value that fits. *3.1 to 3.5*
3. **Layouts tile.** Sibling items do not overlap, and a group's length is the sum of its parts plus slack. *3.3, 3.5*
4. **Edit masks match `cobc`** for random masks and values. *6.1, 6.2*
5. **Aliasing.** After a store through one view, every overlapping view decodes the same bytes. *5.2*
6. **Differential** with `cobc -debug`. *8.2*
7. **Powers match `cobc`** for random bases and whole exponents, also inside longer expressions. *9.3, 9.4*
8. **Receivers match `cobc`** for every verb, with receivers that are operands and sizes that overflow in some of them. *11.2 to 11.5*

## Risks

- **Long powers.** The exact value of `1.000416667 ** 360` has more than 3,000 decimals. If GnuCOBOL shortens it in a way that cannot be reproduced, the exponent or the number of decimals gets a limit, and the user is asked first.

- **`-debug` may change more than checks.** Task 1 compares every existing probe before anything depends on it.
- **Identity-based names touch many classes.** Done as a separate task with no new syntax.
- **`COMP-5` is little-endian here.** A program that looks at those bytes would behave differently on a mainframe; Séance follows GnuCOBOL on x86, and the README says so.
