---
inclusion: always
---

# COBOL semantics and translation rules

**GnuCOBOL (`cobc -x`, default dialect, fixed format unless the source switches) is the source of truth.** Where this document and GnuCOBOL disagree, GnuCOBOL wins: write a failing test that reproduces GnuCOBOL's behaviour, fix the code, and update the "Verified against GnuCOBOL" table in `semantics-verified.md`. Items marked **VERIFY** are expected behaviour that has not yet been confirmed with real `cobc`.

## Where the other rules are
These files load by themselves when Kiro works on matching files; open them by hand otherwise.

| File | Contents |
|---|---|
| `semantics-syntax.md` | source format, and the confirmed rules for the syntax of milestone 1 |
| `semantics-data.md` | data and store rules, arithmetic, control-flow translation, generated code style |
| `semantics-io-inputs.md` | ACCEPT, DISPLAY and input generation |
| `semantics-verified.md` | the "Verified against GnuCOBOL" table |

## Supported subset (v1)
**Divisions**
- `IDENTIFICATION`: `PROGRAM-ID` required; other paragraphs (AUTHOR, DATE-WRITTEN…) are ignored.
- `ENVIRONMENT`: may be present; `CONFIGURATION SECTION`: names of computers, devices, alphabets and classes and the currency sign are ignored (S24e); `DECIMAL-POINT IS COMMA`, `COLLATING SEQUENCE`, `WITH DEBUGGING MODE`, `CONSOLE IS CRT`, `NUMERIC SIGN`, `SYMBOLIC CHARACTERS` and `ON` / `OFF STATUS` of a switch → unsupported (S24 to S24d), and so is a condition with a class of `SPECIAL-NAMES`; `INPUT-OUTPUT SECTION` → unsupported.
- `DATA`: `WORKING-STORAGE SECTION` only.
- `PROCEDURE`: paragraphs only (no SECTIONs). Statements before the first paragraph name are allowed.

**Data items**
- Levels 01 to 49, 77 and 88; items in one group have the same level. FILLER and unnamed items. Group items (no PIC) are containers only: using a group in MOVE, arithmetic, DISPLAY, ACCEPT, or a condition → unsupported (only INITIALIZE takes one).
- PIC symbols: `9`, `S` (leading, at most once), `V` (at most once), `X`, plus repetition `9(n)` / `X(n)`. At most 18 digits per numeric item.
- USAGE DISPLAY only (the default).
- VALUE: numeric literal, alphanumeric literal (`'..'` or `".."`), figurative constant (`ZERO`, `SPACES`, `HIGH-VALUES`, `LOW-VALUES`, `QUOTES`, `ALL literal`; see `semantics-syntax.md` for numeric items). A VALUE that is too long is accepted by cobc with a warning and truncated like a store (`PIC X(3) VALUE 'ABCDE'` → `ABC`, `PIC 99 VALUE 123` → `23`, `PIC 9V9 VALUE 1.25` → `1.2`; N14–N16): the translator does the same and adds a warning. A negative VALUE for an unsigned item (`PIC 9 VALUE -1`) is a cobc error ("data item not signed", N17) and a `ParseException`.

**Statements**
- `MOVE src TO dst1 [dst2 ...]` · `SET condition-name ... TO TRUE`
- `ADD a [b ...] TO c [ROUNDED]` · `ADD a b ... GIVING c [ROUNDED]`
- `SUBTRACT a [b ...] FROM c [ROUNDED]` · `SUBTRACT a ... FROM b GIVING c [ROUNDED]`
- `MULTIPLY a BY b [ROUNDED]` · `MULTIPLY a BY b GIVING c [ROUNDED]`
- `DIVIDE a INTO b [ROUNDED]` · `DIVIDE a INTO b GIVING c [ROUNDED] [REMAINDER r]` · `DIVIDE a BY b GIVING c [ROUNDED] [REMAINDER r]`
- `COMPUTE x [ROUNDED] = expr`: `+ - * / **`, parentheses, unary minus. `**` exponents must be non-negative integer literals.
- Each of these five with `[ON] SIZE ERROR ...` and/or `NOT [ON] SIZE ERROR ...`, in either order, and with its `END-` word (also without a phrase)
- `IF cond [THEN] ... [ELSE ...] END-IF` (or ended by a period)
- `EVALUATE subject [ALSO ...] WHEN ... [WHEN OTHER ...] END-EVALUATE` (or ended by a period), with `ANY`, `[NOT] value [THRU value]`, conditions, partial conditions (`WHEN > 10`), `TRUE` and `FALSE`
- `PERFORM para` · `PERFORM para n TIMES` · `PERFORM para UNTIL cond` · `PERFORM para VARYING i FROM a BY b UNTIL cond`, and the inline forms of TIMES / UNTIL / VARYING ending in `END-PERFORM`
- `DISPLAY operand ... [WITH NO ADVANCING]`
- `ACCEPT identifier`
- `INITIALIZE target ... [REPLACING NUMERIC|ALPHANUMERIC [DATA] BY value ...]`, where a target is an elementary item or a group
- `STOP RUN` · `GOBACK` (same as STOP RUN) · `CONTINUE` · `NEXT SENTENCE` · `EXIT` (does nothing; not directly in front of a `WHEN`)
- `END PROGRAM name.` behind the last statement

**Conditions**: `=`, `>`, `<`, `>=`, `<=`, `<>`, `NOT =`, `EQUAL [TO]`, `GREATER [THAN] [OR EQUAL [TO]]`, `LESS [THAN] [OR EQUAL [TO]]` (each with optional `IS` / `NOT`); `AND`, `OR`, `NOT`, parentheses; condition names (level 88); sign conditions `IS [NOT] POSITIVE | NEGATIVE | ZERO`. Abbreviated combined conditions (`A = 1 OR 2`, `A > 1 AND NOT > 5`), also with a list of values in parentheses (`A = (1 OR 2)`), but not across parentheses (`(A = 1) OR 2`, `A = 1 OR (2 OR 3)`) → unsupported. `NOT` directly before `ZERO` → unsupported.

**Everything else → `UnsupportedFeatureException`** naming the construct and line, including: GO TO, ALTER, OCCURS, REDEFINES, edited PICs (`Z $ , . CR DB B 0 /`), COMP/COMP-3/BINARY, STRING/UNSTRING/INSPECT, FUNCTION, file I/O, COPY, REPLACE, DECLARATIVES and USE, PROGRAM-ID with INITIAL, COMMON or RECURSIVE, numeric paragraph names, STOP with a literal, ZERO as an operand of arithmetic verbs (S25d), two items or two paragraphs of the same name (S25, S25b), SECTIONs, `PERFORM ... THRU`, `WITH TEST AFTER`, recursive PERFORM, class conditions (`IS NUMERIC`, `IS ALPHABETIC[-LOWER|-UPPER]`), special registers (`RETURN-CODE`, `TALLY`, `SORT-RETURN` and others, also when the program declares an item of that name, S23), and a division inside a condition (IF, PERFORM UNTIL, PERFORM VARYING ... UNTIL) whose divisor is anything other than a single non-zero numeric literal (a variable, an expression, `ZERO`, `0`; checked syntactically, never folded). The error points at the divisor and suggests `COMPUTE WS-TEMP = A / B` first, then comparing the field. A division outside conditions is unaffected. The subjects and WHEN objects of EVALUATE count as conditions. Also unsupported: an EVALUATE that ends with an empty WHEN as the last statement of another WHEN (S5m, S5p), also through a size-error phrase without its `END-` word (S1h), a sum or product of literals that does not fit 64 bits (S17, S19b), `REMAINDER r ROUNDED` (S3c), and `x ** 0` in a COMPUTE with a size-error phrase unless `x` is a literal (S1i). Also: INITIALIZE with `WITH FILLER`, `TO VALUE`, `TO DEFAULT`, another category (S7d) or a category named twice (S7e); `EXIT PARAGRAPH`, `EXIT SECTION`, `EXIT PERFORM [CYCLE]`, `EXIT PROGRAM`, and EXIT directly in front of the next `WHEN` (S11i); a second program in the source (S11e, S11g).
