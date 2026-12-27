---
inclusion: fileMatch
fileMatchPattern: ["**/verify/**", "**/CobolIO*"]
---

# COBOL semantics: I/O and generated inputs

Part of the rules in `cobol-semantics.md`, which is always loaded. GnuCOBOL wins over this file.

## I/O
- `ACCEPT x`: read the next line from stdin and strip the trailing `\n` **only**. On Linux (the Docker image, and so the verifier) GnuCOBOL keeps a `\r` before the `\n` as data: `ACCEPT X` of `AB\r\n` into `PIC X(10)` gives `AB\r` plus 7 spaces (T9). The MSYS2 build on Windows strips it; the Linux result is the one the runtime follows. `InputGenerator` only produces `\n` line endings. Into alphanumeric: alphanumeric store rules.
- ACCEPT into a numeric field (verified, T6, T9, N19, N19b, N19c): the line is first **cut to the length of the receiving field** (digits `i + d`; the sign and the decimal point are characters of the text but `V` is not a character of the field, so `S9(3)` keeps 3 characters of `-12345`, giving `-12`). Then every space, comma and `\r` is removed, and the rest must match `[+-]?(digits[.digits*] | .digits)`: then its value is stored with the numeric store rules, otherwise the field becomes **zero**. Examples: `+5`, ` 42 `, `.5`, `5.`, `007`, `+ 5`, `1 2` (→ 12), `1,234.5` (→ 1234.5), `5,` are valid; `5-`, `--5`, `+-5`, `1e3`, `0x10`, `1.2.3`, `.`, `+`, `-` give zero. `12.345` into `PIC 9(3)V99` → `012.34` (cut to `12.34`), `1234` → `234.00`, `-5` into an unsigned `PIC 9(3)` → `005`, `4.5x` into `PIC 9(3)` → `004` (cut to `4.5`).
- Verified edge cases: an empty line stores **zero**; at EOF a numeric target is set to **zero** and an alphanumeric target to **spaces**, overwriting any previous value. `InputGenerator` still only produces valid text that fits the target PIC.
- **Fraction-only numeric targets** (`PIC V9(d)`, `PIC SV9(d)`, no integer digits): `InputGenerator` sends the **empty line**, which GnuCOBOL and the runtime store as zero (T6). For `V9` and `SV9` no other text fits: `5` has an integer digit the field cannot hold, and `.5` is 2 characters where the field keeps 1. The rule covers every fraction-only target to keep it simple. Such a target therefore receives zero even when it is a divisor; the division-by-zero behaviour (T5) covers that. The program generators in tests rarely choose a fraction-only PIC for an ACCEPT target.
- `DISPLAY a b c`: concatenate each operand's display form with no separator, then a newline (unless `WITH NO ADVANCING`). Alphanumeric literals display without quotes. Numeric literals display exactly as written (verified: `12.50` → `12.50`, `-3` → `-3`, `007` → `007`, `+4.0` → `+4.0`). `ZERO` displays as `0` and `SPACES` as a single space.

## Input generation notes
These rules decide which inputs `InputGenerator` tries. They change no COBOL semantics, translation, comparison, or verdict.
- **Numeric condition constants**: every numeric literal in a condition (at most 16 per program) and its two neighbours at the target's unit are boundary values of every numeric ACCEPT target (`InputSchema.constants`).
- **Zero divisors**: an item that occurs in a divisor never gets zero, unless one of the statements that divide by it has a size-error phrase, which shows what the zero does.
- **Size-error phrases**: the items of statements with ON SIZE ERROR or NOT ON SIZE ERROR (`InputSchema.sizeErrorRoles`) get fixed values in the first schema cycle of three inputs, so that both branches run: input 1 has zero divisors, input 2 the largest operands and the smallest positive divisors, input 3 only ones. The random draw still happens, so every other line is unchanged, and programs without a phrase get the same inputs as before.
- **INITIALIZE** writes items, but changes nothing here: no rule asks which statements write an item, and a REPLACING value is not compared with anything.
- **Alphanumeric condition literals**: every alphanumeric literal that a condition (IF, PERFORM UNTIL, PERFORM VARYING ... UNTIL; inline or out-of-line; inside AND, OR, NOT; either operand order; any relational operator, including `NOT =`) compares with an alphanumeric item is recorded for that item, in source order, exact case, without duplicates, at most 16 per item (`InputSchema.literals`). Figuratives and item-to-item comparisons are not literals.
  - For an alphanumeric ACCEPT target with recorded literals, each line is one of those literals with probability 1/2, otherwise an ordinary generated value. A literal is cut to the field length first (as ACCEPT cuts the line); a literal with a character outside printable ASCII is not used.
  - Coverage: in the first schema cycle of input `k`, such a target gets its literal number `k`, so with runs at least the number of literals every literal appears in some run (both outcomes of `UNTIL WS-AGAIN = 'N'` are exercised).
  - The literal choices come from a second random stream per run, and the ordinary value is drawn even when a literal replaces it. Every target without literals therefore gets exactly the lines it had before this rule, and inputs stay a function of (program, seed, run index).
