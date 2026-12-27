---
inclusion: fileMatch
fileMatchPattern: ["**/seance-runtime/**", "**/translate/**", "**/semantic/**"]
---

# COBOL semantics: data, arithmetic and translation

Part of the rules in `cobol-semantics.md`, which is always loaded. GnuCOBOL wins over this file.

## Data semantics
### CobolNumeric: `PIC [S]9(i)[V9(d)]`
- Holds a `BigDecimal` with scale exactly `d` and at most `i` integer digits.
- **Storing** any value (MOVE, arithmetic result, ACCEPT, VARYING step):
  1. Fractional digits beyond `d` are truncated (`RoundingMode.DOWN`), or with `ROUNDED`, rounded with `RoundingMode.HALF_UP` (half away from zero, the COBOL default).
  2. High-order integer digits beyond `i` are dropped (keep the low-order `i` digits, preserving sign). Verified for MOVE and for ADD, SUBTRACT, MULTIPLY, DIVIDE and COMPUTE without ON SIZE ERROR (`ADD 10 TO X` with `PIC 99` = 95 gives 05).
  3. Unsigned field: store the absolute value.
  4. Negative zero becomes zero.
- **DISPLAY form** (verified): `i` integer digits zero-padded, then, when `d > 0`, a `.` and `d` decimal digits (`PIC 9(3)V99` = 12.5 → `012.50`; `PIC V99` = 0.5 → `.50`). Signed items get a leading `-` or `+`, including zero (`PIC S9(3)` = -5 → `-005`, +5 → `+005`, 0 → `+000`; `PIC S9(3)V99` = -1.25 → `-001.25`).
- Numeric comparisons compare by value. Exception, **unsupported** (S15; S15b for sums and products of literals): an order comparison (`<`, `>`, `<=`, `>=`, also inside an 88-level range) of an item with a negative literal that has more integer digits than the item. GnuCOBOL 3.2.0 ignores the sign there (`X < -84` is true for `S9` = 0). Equality is right, and so is a minus sign written apart (`- 84`).

### CobolAlphanumeric: `PIC X(n)`
- Fixed length `n`. Storing: left-justify, pad with spaces on the right, truncate on the right.
- MOVE numeric → alphanumeric: allowed only from an unsigned integer item or an unsigned integer literal; moves its digit string, then applies the alphanumeric rules. Other cases → unsupported.
- MOVE alphanumeric → numeric → unsupported (use ACCEPT for input).
- Alphanumeric comparisons: pad the shorter operand with spaces, then compare character by character (ASCII). Comparing alphanumeric with numeric → unsupported. ZERO against an alphanumeric item compares with a string of `'0'` characters ('000' = ZERO is true, spaces = ZERO is false); ZERO = SPACES is false (N11, N11b).
- Figuratives: `SPACES` fills with spaces; `ZEROS` into alphanumeric fills with `'0'`.

## Arithmetic
- `+ - *` are exact in BigDecimal. A quotient is truncated to 38 **decimals**, plus as many as the dividend has more than the divisor (S18; v1 kept 38 significant digits, which lost decimals of large quotients); the store rules above then apply. The number of decimals of an operand is that of its PIC, of a literal as written; a power and a folded constant drop trailing zeros.
  - Known limit: GnuCOBOL keeps fewer decimals for some values that end in zeros, for example after adding a zero or dividing by 1 (`(C + 0.00) / 7`); the Java keeps them, so a quotient of such a value has a few more decimals than GnuCOBOL's. That shows only when the quotient is multiplied by more than 10^20 later in the same expression.
- Intermediate precision (verified): `COMPUTE X = 1 / 3 * 3` into `PIC 9V99` gives `0.99` (`1.00` with ROUNDED), and `10 / 3 * 3` into `PIC S9V9` gives `9.9`. This matches a high-precision truncated intermediate followed by the store rules.
- Division by zero without ON SIZE ERROR (verified): the receiving field is left **unchanged**, execution continues, and the program still exits with status 0 (`DIVIDE Z INTO X` and `COMPUTE Y = 5 / Z`, Z = 0). Without a size-error phrase, `InputGenerator` avoids zero divisors (see `semantics-io-inputs.md`). The exception is a fraction-only ACCEPT target, which always receives zero (see I/O).
- Division by zero **inside a condition** (verified, N20 to N20d, **inconsistent, so rejected**): `IF 1 / Z > 0` is TRUE, `IF 1 / Z = 0` is FALSE, `IF -1 / Z < 0` is TRUE, `IF 0 / Z = 0` is TRUE, `IF 5 / Z = 5` is FALSE, yet `IF 1 / Z * -1 < 0` is FALSE and `IF 1 / Z - 1 / Z = 0` is FALSE. No simple rule describes this, so the Validator raises `UnsupportedFeatureException` for the cases above (see the Unsupported list). Only a division by a non-zero numeric literal is allowed in a condition.
- `**` (verified, N18): with an identifier or decimal base the result is exact (`1.5 ** 100` is exact; `3 ** 40` through an item gives the exact low-order digits). When the base **and** exponent are integer literals (or a constant integer expression such as `(1 + 1)`), GnuCOBOL folds the power at compile time in **signed 64-bit arithmetic that wraps around**: `COMPUTE R = 2 ** 64` gives 0, `3 ** 40` gives -289078614652622815. `0 ** 0` is 1.
- A sum or product of literals only (also inside a longer expression, and in conditions) is folded the same way: in signed 64 bits, on the digits without the decimal point, wrapping around (S17: `5000000 * 5000000 * 5000000` is negative). When such a value does not fit, the Validator reports it as **unsupported**. With an item in front (`T * 5000000 * 5000000 * 5000000`) the result is exact.
- What GnuCOBOL folds to a literal (S19, `ConstantFolding`): sums, differences, products and powers of literals, and quotients that come out even (`6 / 3`, `1.5 / 0.5`), without trailing zeros. A zero with two or more decimals (`5 * 0.00`) and `0 / 5.0` are not folded. A folded whole number is a literal for `**` too, so `(6 / 3) ** 64` and `(2 ** 32) ** 2` wrap around to 0. ZERO and a minus sign written apart are not folded: `(- 2) ** 64` is exact. `x * 0` (also `* (3 - 3)`, but not `* 0.0`, `* ZERO` or `0 * x`) is the literal 0, so a zero divisor in `x` is **no** size error.
- Unary minus binds **tighter** than `**` (verified, N18c): `- X ** 2` and `-X ** 2` are `(-X) ** 2` (4 for X = 2); `- (X ** 2)` is -4.
- `PERFORM n TIMES`: the count must be an integer item or literal; cobc rejects `PIC 9V9` items and `2.7` with "is not an integer" (N12b, N12c). A negative or zero count runs the body zero times. The count is read once, before the first pass (N12).
- Operand roles (a classic source of bugs, so test each one):
  - `ADD a b TO c` → `c = c + (a + b)`; `ADD a b GIVING c` → `c = a + b`. With several receiving fields a **single** addend is read again for each of them, in order (`ADD P TO P Q` with P = 3, Q = 5 gives P = 6, Q = 11, N6), but several addends are summed only once, before the first store (S20). Literal zeros behind an addend do not count (`ADD P 0 TO P Q` is like `ADD P TO P Q`). The addends are summed before they are added to a receiving field (`ADD A B TO C` with C = 5 unsigned, A = -10, B = 10 gives 05, not 15, N6b).
  - `SUBTRACT a b FROM c` → `c = c - (a + b)`; `SUBTRACT a FROM b GIVING c` → `c = b - a`
  - `MULTIPLY a BY b` → `b = a * b` (result goes into **b**); `MULTIPLY a BY b GIVING c` → `c = a * b`
  - `DIVIDE a INTO b` → `b = b / a`; `DIVIDE a INTO b GIVING c` → `c = b / a`; `DIVIDE a BY b GIVING c` → `c = a / b`
- `ROUNDED` applies only to the receiving field it follows.

## Control-flow translation
- Each paragraph → `private void <name>()`, named by `NameMapper` (`CALC-INTEREST` → `calcInterest`; prefix `p` if it starts with a digit). Statements before the first paragraph → `procedureStart()`.
- **Fall-through**: COBOL runs paragraphs in source order. Generate `run()` that calls every paragraph (and `procedureStart()` if present) in source order. `STOP RUN` / `GOBACK` throw `StopRun`; `main` catches it and exits normally. A PERFORMed paragraph runs only that paragraph and then returns.
- `PERFORM n TIMES` → `for` loop; the count is evaluated once at the start.
- `PERFORM UNTIL c` → `while (!c)` (test before).
- `PERFORM VARYING i FROM a BY b UNTIL c` → store `a` into `i`; `while (!c) { body; store i + b into i }`, using `CobolNumeric` store rules on every step (truncation can matter).
- A period closes all open IFs in the sentence.

## Generated code style
- One `public final class` per program in the default package; class name = PascalCase of PROGRAM-ID.
- One field per elementary data item, named by `NameMapper`, initialised from VALUE or the default (numeric 0, alphanumeric spaces).
- Before each translated statement, emit a comment with the COBOL line and the original statement, e.g. `// L42: ADD WS-RATE TO WS-TOTAL`.
- Generated code imports only `dev.seance.runtime.*` and must compile with only `seance-runtime` on the classpath.
