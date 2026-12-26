---
inclusion: fileMatch
fileMatchPattern: ["**/source/**", "**/lexer/**", "**/parser/**", "**/ast/**", "**/print/**", "**/semantic/**"]
---

# COBOL semantics: source format and syntax

Part of the rules in `cobol-semantics.md`, which is always loaded. GnuCOBOL wins over this file.

## Source format
Fixed format is the default. `>>SOURCE [FORMAT] [IS] FREE|FIXED` on a line of its own switches, any number of times; other `>>` directives are unsupported. The rules below are for fixed format.
- Columns 1–6: sequence area, ignored.
- Column 7: indicator. `*` or `/` = comment line. `D` = debug line, treat as comment. `-` = continuation, see below.
- Columns 8–72: code. Ignore anything after column 72. Lines shorter than 7 characters are blank.
- Keywords and identifiers are case-insensitive; normalize identifiers to upper case internally.
- A period ends a sentence. Scope terminators `END-IF`, `END-PERFORM` and `END-EVALUATE` are supported.

## Milestone 1 syntax (confirmed; supported once its task in `coverage-and-syntax` is done)
Done so far: continuation, free format, separators, 88-levels, figurative constants, levels and FILLER, EVALUATE, abbreviated conditions, NEXT SENTENCE.
- **Size errors** (S1, S2): with a Size_Error_Phrase, also when only `NOT ON SIZE ERROR` is written, a receiver whose rounded result does not fit stays unchanged and the other receivers are stored. The ON branch runs once if any receiver failed, otherwise the NOT branch. A zero divisor is a size error. Lost decimals and a negative result in an unsigned item are not. `END-ADD` alone, without a phrase, changes nothing: high-order digits are dropped as in v1.
- **REMAINDER** (S3): `r = dividend - q * divisor`, where `q` is the exact quotient truncated to the decimal places of the quotient item: not rounded, and **not cut to its integer digits**. The operands are read before anything is stored (`DIVIDE 17 BY Q GIVING Q REMAINDER R` uses the old Q). The sign follows the dividend. Quotient and remainder have separate size errors: `1000 BY 3` into `S99` leaves the quotient unchanged and still stores remainder 1. With a zero divisor both stay unchanged.
- **88-levels** (S4 to S4d): `SET` stores the first value or the low end of the first range. Alphanumeric values compare with space padding (`DA` is not in `'B' THRU 'D'`). A reversed range compiles and never matches. A value that does not fit the item compiles and never matches; `SET` stores it with the MOVE rules (15 into `9` gives 5). A value of the wrong kind is a compile error, except a number for a text item, which is taken as its digits: `VALUE 5` on `X(3)` is `'5  '`, not `'005'` (S13). The item may be a FILLER. A condition name cannot stand in a relation (S13d).
- **EVALUATE** (S5 to S5o): the first matching WHEN wins, and at most one branch runs, also when it changes the subject. Subjects and objects have to fit; everything else is a compile error:
  - A value (item, literal, expression) takes `[NOT] value [THRU value]`, where NOT negates the whole range, and partial conditions: `> 10`, `NOT = 1 AND 2`, `POSITIVE`, `> 1 OR LOW-A`. The subject is what later abbreviations refer to. A sign test with ZERO must stand alone (`IS ZERO AND ...` is an error).
  - A condition takes `TRUE` and `FALSE`. `TRUE` and `FALSE` take conditions, or `TRUE` and `FALSE`. `WHEN NOT A = 1 AND B = 2` is an ordinary condition: NOT belongs to the first relation.
  - `ANY` fits everything. `NOT ANY` and `NOT TRUE` do not exist (cobc crashes).
  - All comparisons follow the rules of conditions: padding, ZERO against text, S15 (also for `-15 THRU 0`).
  - Only the last WHEN (or WHEN OTHER) may have no statements; END-EVALUATE or a period must follow it (S5n). WHEN OTHER must be last and must follow a WHEN with statements (S5d, S5j, S5k).
  - **Unsupported** (S5m): an EVALUATE that ends with an empty WHEN, directly before the next WHEN or the END-EVALUATE of an EVALUATE around it. GnuCOBOL 3.2.0 then ends the program or rejects it. With a statement or END-IF in between, or before a period, it is right.
  - **Unsupported**: `WHEN A = 1 THRU 3` (cobc ignores the THRU).
  - The period, or the END-IF, ELSE or END-PERFORM of a block around it, ends an EVALUATE too.
- **Abbreviated conditions** (S6): an omitted subject or operator is taken from the last full relation, with its NOT (`A NOT = 1 AND 2` is `A NOT = 1 AND A NOT = 2`). NOT before an object without operator negates the carried relation as a whole (`A NOT = 1 AND NOT 2` is `A NOT = 1 AND A = 2`). NOT before the first subject negates only the first relation (`NOT A = 1 OR 2` is `(NOT A = 1) OR A = 2`).
  - Details (S6b): an object may be an expression, also `(B + 1) * 2`; the subject may be one too. AND binds before OR as always. `A > 2 OR EQUAL TO 0` is an abbreviation, `A GREATER OR EQUAL TO 0` is one operator. `A = 1 OR ZERO` compares with zero.
  - A level-88 name and a sign condition stand for themselves and change nothing for later abbreviations: `A = 1 OR B POSITIVE AND 3` is `A = 1 OR (B POSITIVE AND A = 3)`. With only them in front, an abbreviation is a compile error (S6e, S6f).
  - **Unsupported** (S6c, S6d): an abbreviation that refers across a parenthesis, and values in parentheses. `A = (1 OR 2)` and `A = 1 OR (2 OR 3)` work in GnuCOBOL, but `(A = 1) OR 2` is a compile error, and `A > (1 AND < 4)` and `A = 1 OR (2 AND B = 2)` give wrong results.
  - **Unsupported** (S16): NOT directly before ZERO. GnuCOBOL reads `NOT ZERO` as a sign test, so `A = 1 OR NOT ZERO = A` is always true, and at the start of a condition cobc crashes. `NOT (ZERO = A)` is right.
- **INITIALIZE** (S7): numeric items to zero and alphanumeric items to spaces, whatever their VALUE; FILLER is skipped. With REPLACING only the named categories change, by the MOVE rules.
- **Continuation** (S8 to S8c): an open literal is padded with spaces to column 72 and continues after the quote on the next line; comment lines may stand in between. A quote in column 72 followed by a line that starts with two quotes gives one quote character. A word or number continues without a gap. Continuing an open literal without the same quote is a compile error. Blank lines, comment lines, debug lines and a `-` line without code may also stand in between, and an inline comment on the continued line is dropped (S8e). After a **closed** literal, a continued literal is a second literal (S8f). A `-` line at the very start is an ordinary line.
- **Free format** (S8d): `>>SOURCE [FORMAT] [IS] FREE|FIXED` may switch several times. `*>` starts a comment in both formats, except inside a literal. In free format, tabs are spaces, code may start in column 1, only `*>` marks a comment (a `*` in column 1 or 7 does not), `>>D` lines are ignored, and cobc cuts lines after 512 characters (unsupported here).
- **Separators** (S12): a comma or semicolon outside literals, PIC strings and parentheses is a space, with or without a space next to it (`DISPLAY 1,5` shows `15`). Inside parentheses it is a compile error (S12b); subscripts and function arguments come with milestone 3. A period ends the sentence also when a letter or a separator follows directly (`DISPLAY A.DISPLAY B`).
- **Figurative constants** (S9): MOVE, VALUE and comparison repeat them to the length of the item (`ALL 'AB'` in `X(3)` is `ABA`); DISPLAY shows them once. HIGH-VALUES is byte FF, LOW-VALUES byte 00. In a numeric item, `MOVE ALL '123'` repeats the literal to 38 digits and stores that whole number (`2312` in `9(4)`, `12.0` in `9(2)V9` for `ALL '123456'`), but `VALUE ALL '123'` fills from the left (`1231`; unsigned integers only here) (S14). A comparison of one of these constants with a literal follows no clear rule and is unsupported. HIGH-VALUES, LOW-VALUES and QUOTES into a numeric item compile but leave non-numeric data, so they stay **unsupported** (S9b).
- **NEXT SENTENCE** (S10, S10b) jumps behind the next period, also out of inline PERFORMs and EVALUATE. In the last sentence of a paragraph it ends the paragraph. It may stand anywhere, also in front of statements, which then never run. CONTINUE does nothing.
- **Structure** (S11, S13c): levels 02 to 49, where a level that differs from the other items of the same group is a compile error, FILLER and unnamed items, a paragraph with only `EXIT.`, and `END PROGRAM`.
