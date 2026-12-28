---
inclusion: fileMatch
fileMatchPattern: ["verification/**", "**/seance-runtime/**", "**/probe/**"]
---

# COBOL semantics: verified against GnuCOBOL

Part of the rules in `cobol-semantics.md`, which is always loaded. GnuCOBOL wins over this file.

## Verified against GnuCOBOL
Checked with **GnuCOBOL 3.2.0** in the Docker dev image (`Dockerfile.dev`: `eclipse-temurin:21-jdk`, apt package `gnucobol3`; `cobc -x`, default dialect, fixed format) on 2026-12-04, with the probes in `verification/` (`scripts/run-probes`). The spec assumed Ubuntu would give 3.1.2; the image actually gives 3.2.0. The local MSYS2 build is also 3.2.0 and differs only where noted. **The Docker result is the one the runtime follows.** Row ids are the probe names in `verification/`.
Rows S1 to S17 were recorded on 2026-12-26 and S1b to S1i, S3b to S3e, S7b to S7g, S10c, S11b to S11h, S18 to S21b, S5p, S15b, S22 and N19d on 2026-12-27 in the same image, for `coverage-and-syntax`; S23 to S25d on 2026-12-28.

| Row | Behaviour | Probe output (Docker, GnuCOBOL 3.2.0) | Status |
|---|---|---|---|
| T1 | DISPLAY unsigned: `9(3)V99` = 12.5, `V99` = 0.5, `9(3)` = 7 | `012.50`, `.50`, `007` | VERIFIED |
| T2 | DISPLAY signed: `S9(3)` = -5, 5, 0; `S9(3)V99` = -1.25; `SV99` = -0.5 | `-005`, `+005`, `+000`, `-001.25`, `-.50` | VERIFIED |
| T3 | Overflow without SIZE ERROR | ADD 95+10 `PIC 99` → `05`; SUBTRACT 150 FROM 10 `S99` → `-40`; MULTIPLY 20 BY 50 → `00`; DIVIDE 2 INTO 500 GIVING `PIC 99` → `50`; COMPUTE 60 * 2 → `20` | VERIFIED |
| T4 | Intermediate precision | `1 / 3 * 3` into `9V99` → `0.99`, ROUNDED `1.00`; `10 / 3 * 3` into `S9V9` → `+9.9`; `2 / 3` ROUNDED into `9V9` → `0.7` | VERIFIED |
| T5 | Division by zero (DIVIDE INTO, INTO GIVING, BY GIVING, COMPUTE) | all receiving fields stay `42`; the next statement runs; exit status 0 | VERIFIED |
| T6 | ACCEPT invalid text, empty line, EOF | `abc` → `000`; `4.5x` into `9(3)` → `004` (the line is cut to the field length first, see I/O); empty → `000`; EOF numeric → `000`; EOF alphanumeric → spaces | VERIFIED, **corrected**: `4.5x` is not zero in a 3-digit field |
| T7 | DISPLAY literals | `12.50`, `-3`, `007`, `+4.0`, `0.5`, `ZERO` → `0`, `SPACES` → one space | VERIFIED |
| T8 | ROUNDED and negatives, `PIC S9` | -2.5 ROUNDED → `-3`, truncated → `-2`; 2.5 ROUNDED → `+3`, truncated → `+2` | VERIFIED |
| T9 | ACCEPT CRLF | `AB\r` kept in `X(10)` (`AB<CR>` + 7 spaces); `12.345` into `9(3)V99` → `012.34`; `1234\r` → `234.00`; `-5\r` into unsigned `9(3)` → `005` | VERIFIED, **corrected**: Linux keeps the CR (3.2.0 on Windows strips it) |
| N1 | MOVE truncation | 12345 → `999`: `345`; 1.239 → `9V99`: `1.23`; -1.239 → `S9V99`: `-1.23`; -5 → `9`: `5`; -0.001 → `S9V99`: `+0.00` | VERIFIED |
| N2 | MOVE alnum | `'ABCDEFG'` → `X(3)`: `ABC`; `'AB'` → `X(5)`: `AB   `; `X(5)` to `X(3)`: `HEL`; `X(3)` to `X(8)`: `HEL     ` | VERIFIED |
| N3 | MOVE to alnum | `9(5)` = 42 → `X(8)`: `00042   `; → `X(3)`: `000`; literal `007` → `X(5)`: `007  `; `42` → `42   `; ZERO → `0000`; SPACES → spaces; ZERO → numeric `000` | VERIFIED |
| N4 | ROUNDED half | 2.5 → `S9`: `+3`; -2.5: `-3`; 0.125 → `V99`: `.13`; -0.125 → `SV99`: `-.13`; 9.995 → `9V99`: `0.00` (rounded, then high-order digit dropped); `ADD 1.5 TO E ROUNDED F` (both `9`): E `2`, F `1` | VERIFIED |
| N5 | Negative result into unsigned | ADD → `03`; SUBTRACT → `05`; MULTIPLY → `15`; DIVIDE → `02`; COMPUTE `2 - 9` → `07`; ROUNDED -2.5 → `3`; truncated → `2` (absolute value) | VERIFIED |
| N6 | ADD roles | `ADD A B TO C1` (A 3, B 5, C1 10) → `18`; `ADD A B TO D1 D2` (20, 30) → `28`, `38`; `ADD A B GIVING E` → `08`; `ADD P TO P Q` (P 3, Q 5) → P `06`, Q `11` | VERIFIED, **corrected**: the design expected Q = 8 |
| N6b | ADD sums addends first | `ADD A B TO C`, C = 5 unsigned, A = -10, B = 10 → `05` | VERIFIED |
| N7 | SUBTRACT roles | `SUBTRACT A B FROM C` (3, 5, 20) → `+12`; `... FROM C2 GIVING D` → D `+12`, C2 stays `+20`; `SUBTRACT A FROM B GIVING E` → `+02` | VERIFIED |
| N8 | MULTIPLY roles | `MULTIPLY A BY B` (3, 5) → B `15`, A `03`; `MULTIPLY A BY D GIVING C` (D 2.5) → C `007`; `MULTIPLY D BY E` → E `10.0` | VERIFIED |
| N9 | DIVIDE roles | A 8, B 20: `A INTO B` → `02.5`; `A INTO B2 GIVING C` → C `02.5`, B2 `20.0`; `B2 BY A GIVING D` → `02.5`; `A BY B2 GIVING E` → `00.4`; `7 BY 8` GIVING `9V9` ROUNDED `0.9`, truncated `0.8` | VERIFIED |
| N10 | DISPLAY several operands | `DISPLAY 'LIT' A N 12.5 ZERO SPACES '|'` → `LITAB   00712.50 |`; NO ADVANCING then DISPLAY joins the lines (`NANEXTAB   |`) | VERIFIED |
| N11 | Alnum comparison | `'AB' = 'AB  '` true; `A = 'AB'` (`X(4)`) true; `'a' > 'B'` true; `'000' = ZERO` true; spaces `= SPACES` true; `'ABC' > 'AB  '` true; `'AB  ' = 'ABC'` false; spaces `= ZERO` false | VERIFIED |
| N11b | ZERO vs SPACES | `ZERO = SPACES` false | VERIFIED |
| N12 | PERFORM TIMES count | count item changed in the body: 3 passes; `S9` = -3: 0 passes; 0: 0 passes | VERIFIED |
| N12b, N12c | TIMES with a decimal count | `PIC 9V9` item and literal `2.7` are cobc errors ("is not an integer") | VERIFIED: COMPILE ERROR |
| N13 | VARYING | `PIC 9`, FROM 1 BY 4 UNTIL I = 3: `1`, `5`, `9`, then 13 stored as `3` ends the loop; FROM 2.7 into `PIC 9`: `2`, `3`, `4`; BY item changed in the body is read at each step | VERIFIED |
| N14 | `PIC X(3) VALUE 'ABCDE'` | accepted with a warning; holds `ABC` | VERIFIED |
| N15 | `PIC 99 VALUE 123` | accepted with a warning; holds `23` | VERIFIED |
| N16 | `PIC 9V9 VALUE 1.25` | accepted with a warning; holds `1.2` | VERIFIED |
| N17 | `PIC 9 VALUE -1` | error "data item not signed" | VERIFIED: COMPILE ERROR |
| N18 | Powers | `2 ** 10` → `01024`; `1.5 ** 2` → `2.25`; `- 2 ** 2` into `S9` → `+4`; `2 ** 100` into `9(18)` → 0; `10 ** 40` into `9(5)` → `78464` (see N18d) | VERIFIED |
| N18b | `0 ** 0` | `1` | VERIFIED |
| N18c | Unary minus with `**`, X = 2 | `- X ** 2` → `+04`; `-X ** 2` → `+04`; `- (X ** 2)` → `-04`; `(- X) ** 2` → `+04` | VERIFIED |
| N18d | Large powers of literals into `9(18)` | the result of an integer literal to an integer literal power is the signed 64-bit wrap-around value: `2**62` `611686018427387904`; `2**64` 0; `3**40` `289078614652622815` (wrapped value is negative; magnitude shown); `3**41` `420491770248316829`; `10**19` `446744073709551616`; `10**20` `766279631452241920`; `7**22` `909821048582988049`; `7**23` `922003266371364727`; decimal base `1.5 ** 40` and `1.5 ** 100` are exact | VERIFIED |
| N18e | Powers through items | `B3 ** 40` → exact `+157665459056928801`; `B3 ** 41` exact; `T ** 19` exact; `T2 ** 64` exact `+446744073709551616`; `(1 + 1) ** 64` → 0 (folded, wraps); `2.0 ** 64` exact; `3 ** 40` into `S9(18)` → `-289078614652622815` | VERIFIED |
| N19 | ACCEPT numeric text, `S9(5)V99` | `+5` → `+00005.00`; ` 42 ` → 42; `.5`; `5.` → 5; `007` → 7; `1,5` → 15; `--5` → 0; `1e3` → 0; 20 digits → `+34567.00` (line cut to 7 characters first); `-0` → `+00000.00` | VERIFIED |
| N19b | ACCEPT numeric text, `S9(9)V99` | spaces, commas and CR are dropped; see I/O section for the grammar | VERIFIED |
| N19c | ACCEPT cut to field length | `X(3)` ← `ABCDEF` → `ABC`; `9(3)` ← `123456` → `123`; `9(5)` ← `42\r` → `00042`; `S9(3)` ← `-12345` → `-012` | VERIFIED |
| N19d | ACCEPT numeric text, a full field ends the reading | into `9(3)`: `5-` → `005`, `4e` → `004`, `2.+` → `002`, `x4` → `000`; into `9(5)`: `8cx!E` → `00008`, `1..5` → `00001`; into `S9(3)V9`: `3.5-` → `+003.5`, `1.2.` → `+001.2`, but `5-` → `+000.0` | VERIFIED |
| N20 | `IF 1 / Z > 0`, `= 0`, `NOT > 0` with Z = 0 | `GT TRUE`, `EQ FALSE`, `NOT-GT FALSE` | VERIFIED: inconsistent -> rejected |
| N20b | `PERFORM UNTIL 1 / Z = 0 OR C >= 3` | stops only through `C >= 3` (`C [03]`) | VERIFIED: inconsistent -> rejected |
| N20c | more cases with Z = 0 | `COMPUTE Y = 5 / Z + 1` leaves Y at 42; `-1 / Z < 0` TRUE; `0 / Z = 0` TRUE; `5 / Z = 5` FALSE; `5 / Z > 100000` TRUE; `1 / Z IS POSITIVE` TRUE; `IS ZERO` FALSE; `1 / Z < 0` FALSE | VERIFIED: inconsistent -> rejected |
| N20d | arithmetic on a zero-divisor quotient | `1 / Z > -5` TRUE; `3 / Z > 1 / Z` TRUE; `1 / Z - 1 / Z = 0` FALSE; `1 / Z * 0 = 0` TRUE; `1 / Z * -1 < 0` FALSE; `X = 1 / Z` FALSE; `X < 1 / Z` TRUE | VERIFIED: inconsistent -> rejected |
| N21 | Sign conditions | A = 0: ZERO, NOT POSITIVE, NOT NEGATIVE; B = -1: NEGATIVE, NOT POSITIVE, NOT ZERO; C = 1: POSITIVE, NOT NEGATIVE, NOT ZERO; `C - 1 IS ZERO`, `A - 1 IS NEGATIVE`, `A = ZERO` true | VERIFIED |
| N22 | Control flow | fall-through in source order; PERFORM returns; GOBACK in a PERFORMed paragraph ends the program | VERIFIED |
| N23 | IF without statements | `IF c END-IF`, `IF c stmt ELSE END-IF`, `IF c ELSE END-IF` and `IF c.` are compile errors; `IF c ELSE stmt END-IF` compiles (warning with -Wdialect). The parser rejects the erroneous forms | VERIFIED (3.2.0, both builds) |
| N24 | cobc crash | `IF NOT ZERO >= S ** 0` makes cobc segfault (`unknown (signal)`, `Please report this!`); `IF ZERO >= S ** 0` and `COMPUTE R = S ** 0` compile. The parser rejects NOT before ZERO (S16) | VERIFIED (3.2.0, both builds) |
| N25 | NOT before a negated condition | `NOT A NOT = B`, `NOT A NOT > B`, `NOT A IS NOT NEGATIVE` are compile errors (invalid expression); `NOT (A NOT = B)`, `NOT A <= B` and `NOT NOT A = B` compile. The parser rejects the first group | VERIFIED (3.2.0, both builds) |
| N26 | Zero-length literal | `DISPLAY 'A' '' 'B'` shows `A B`; `DISPLAY '[' '' ']'` shows `[ ]`; `MOVE '' TO X` fills with spaces; `X = ''` compares with spaces. cobc warns and assumes one space | VERIFIED (3.2.0, Docker) |
| S1 | size error, `ADD 10 TO A B`, A `99` = 95, B `999` = 95 | `ADD SE`, A `95`, B `105`; same with the receivers swapped. `9.96` ROUNDED into `9V9`: size error, unchanged; `9.99` truncated: `9.9`, no size error; 5 - 9 into unsigned: `04`, no size error; zero divisor: size error | VERIFIED |
| S1b | which statement a phrase and an END- word belong to, for three sets of values | see the probe; NOT before ON, no ON, and a comment between the words are accepted | VERIFIED |
| S1c, S1d, S1e | the same phrase twice; a phrase without a statement; `ADD ... END-SUBTRACT` | syntax errors | VERIFIED: COMPILE ERROR |
| S1f | 47 statements at the limits of their receivers | -10 into unsigned `99`: stored as 10; -190: size error; `X ** 50 / X ** 49` with 18-digit X: right; every zero divisor, also deep in an expression: size error | VERIFIED |
| S1g | empty WHEN at the end of a phrase that ends with END-ADD | right | VERIFIED |
| S1h | the same without END-ADD, in front of a WHEN | WHEN OTHER runs too, and the program ends at the wrong place | VERIFIED: GnuCOBOL bug -> rejected |
| S1i | `Z ** 0` with Z = 0 and a phrase | the ON branch runs, and 1 is stored; `0 ** 0` in literals: the NOT branch | VERIFIED: GnuCOBOL bug -> rejected |
| S2 | only `NOT ON SIZE ERROR` | overflow and zero divisor: receiver unchanged, no branch runs; `ADD 90 TO F END-ADD` (43) without a phrase: `33` | VERIFIED |
| S3 | REMAINDER | 17 / 5: `+03`, `+02`; -17 / 5: `-03`, `-02`; 17 / -5: `-03`, `+02`; 17 / 7 into `9V9`: `2.4`, `+0.200`; 8 / 3 ROUNDED into `9`: `3`, `+02`; 1000 / 3 into `S99`: `+33`, `+01`, with ON SIZE ERROR: unchanged, `+01`; remainder 29 into `S9`: size error, unchanged, quotient stored; receiver Q also the divisor: `+03`, `+02` | VERIFIED, **corrected**: the spec expected the quotient cut to its full PIC |
| S3b | 22 REMAINDER statements, with and without a phrase | the same item as quotient and remainder keeps the remainder; `7 / 4` into `V9`: `.7` (size error with a phrase), remainder 0.20 | VERIFIED |
| S3c | `REMAINDER R ROUNDED`, remainder 0.049 | `0.04`: ROUNDED is ignored | VERIFIED: GnuCOBOL bug -> rejected |
| S3d, S3e | REMAINDER without GIVING; with two quotients | "unexpected REMAINDER" | VERIFIED: COMPILE ERROR |
| S4 | 88-level lists, ranges, `SET` | see the probe; `SET` of a range stores its low end | VERIFIED |
| S4b | `VALUE 20 THRU 10` | compiles; never true | VERIFIED, **corrected**: the spec expected an error |
| S4c | `VALUE 'AB'` under `PIC 99` | "literal type does not match numeric data type" | VERIFIED: COMPILE ERROR |
| S4d | values that do not fit the item | never true; `SET` stores `ABC` in `XX` as `AB`, 15 in `9` as `5` | VERIFIED |
| S5 | EVALUATE forms | see the probe | VERIFIED |
| S5b | `WHEN > 10` | accepted | VERIFIED |
| S5c, S5d | wrong number of objects; `WHEN OTHER` not last | "wrong number of WHEN parameters"; syntax error | VERIFIED: COMPILE ERROR |
| S5e | last WHEN without statements | accepted with a warning; does nothing | VERIFIED |
| S5f | 30 EVALUATE forms for A = -2 to 5: partial conditions, signs, ranges, expressions, ALSO, nesting, implicit ends | see the probe | VERIFIED |
| S5g | value subject, `WHEN A > 1` | "condition expression found where decimal expression was expected" | VERIFIED: COMPILE ERROR |
| S5h, S5i | value subject, `WHEN TRUE`; subject TRUE, `WHEN 5` | "incomplete expression" | VERIFIED: COMPILE ERROR |
| S5j, S5k | WHEN OTHER alone, or behind a WHEN without statements | "unexpected OTHER" | VERIFIED: COMPILE ERROR, **corrected**: the spec allowed it |
| S5l | value subject, `WHEN level-88-name` | "invalid use of 88 level in WHEN expression" | VERIFIED: COMPILE ERROR |
| S5m | EVALUATE that ends with an empty WHEN, last in a WHEN | the program ends at the wrong place (`2`, then nothing); with CONTINUE behind it, or before a period, right | VERIFIED: GnuCOBOL bug -> rejected |
| S5n | empty WHEN, then END-IF | "unexpected END-IF" | VERIFIED: COMPILE ERROR |
| S5o | `WHEN IS ZERO AND B = 2` | "invalid conditional expression"; POSITIVE and NEGATIVE can be combined | VERIFIED: COMPILE ERROR |
| S5p | EVALUATE that ends with an empty WHEN OTHER, last in a WHEN | right in front of the next WHEN and with CONTINUE behind it; in front of END-EVALUATE the rest of the paragraph is skipped (`X E3` instead of `XX E3`) | VERIFIED: GnuCOBOL bug -> rejected |
| S6 | 19 abbreviated conditions for A = 0 to 4 | see the probe | VERIFIED |
| S6b | 47 abbreviated conditions for A = -2 to 5 | see the probe | VERIFIED |
| S6c | abbreviations and parentheses | `A > (1 AND < 4)` is true for A < 1; `A = 1 OR (2 AND B = 2)` is always true | VERIFIED: inconsistent -> rejected |
| S6d | `(A = 1) OR 2` | "boolean expected with logical operator" | VERIFIED: COMPILE ERROR |
| S6e, S6f | `A POSITIVE AND < 3`; `LOW-A OR 3` | "boolean expected with logical operator" | VERIFIED: COMPILE ERROR |
| S6g | 32 conditions with a list of values, `A = (1 OR 2)`, for B = 1 to 3 and A = -2 to 5 | see the probe; every one is the plain expansion | VERIFIED |
| S6h | `B = 2 OR A NOT <> (1 AND 2)` | true for B = 3 whatever A is; without `B = 2 OR` a compile error | VERIFIED: GnuCOBOL bug -> rejected |
| S7 | INITIALIZE, REPLACING | see the probe; FILLER is not shown there | VERIFIED |
| S7b | 33 INITIALIZE statements: FILLER (seen through level-88 names), repeated targets, every kind of value | see the probe; FILLER keeps its value; a value that is an item is read again for each receiver: NUMERIC BY 34, ALPHANUMERIC BY F-N gives `66`, then `34` | VERIFIED |
| S7c | text into numbers, and -1.5 into text, by REPLACING | `00AB`, `0000`, `15  ` | VERIFIED: rejected by Séance, like the same MOVE |
| S7d | ALPHABETIC, NUMERIC-EDITED, THEN TO DEFAULT, TO VALUE, TO DEFAULT, THEN REPLACING, WITH FILLER | accepted by cobc, see the probe | VERIFIED: rejected by Séance |
| S7e | `REPLACING NUMERIC BY 1 NUMERIC BY 2` | `0001`: the second value is ignored | VERIFIED: rejected by Séance |
| S7f | INITIALIZE of a condition name | "condition-name not allowed here" | VERIFIED: COMPILE ERROR |
| S7g | `REPLACING NUMERIC BY SPACES` | "MOVE of figurative constant SPACE to numeric item used" | VERIFIED: COMPILE ERROR |
| S7h | `INITIALIZE ... THEN REPLACING` | the same as without THEN | VERIFIED |
| S8 | continuation of literals, words and numbers | literal padded to column 72; `12` / `34` gives `1234` | VERIFIED |
| S8b | quote in column 72, then two quotes | one quote character | VERIFIED |
| S8c | literal continued without a quote | "invalid line continuation" | VERIFIED: COMPILE ERROR |
| S8d | free format, switching, `*>`, tab, long line | all lines displayed; column 73 ignored in the fixed part | VERIFIED |
| S8e | continuation: lines in between, open and closed literals, inline comment, operator and period | see the probe; `A *> COMMENT` continued by `B` is the word `AB`; leading spaces after the continuing quote are kept | VERIFIED |
| S8f | closed literal, then a continued literal, in MOVE | two literals: "unexpected Literal, expecting TO" | VERIFIED: COMPILE ERROR |
| S8g | `'` literal continued with `"` | "invalid line continuation" | VERIFIED: COMPILE ERROR |
| S9 | HIGH-VALUES, LOW-VALUES, QUOTES, ALL | bytes FF, 00, `"`; `ALL 'AB'` in `X(3)`: `ABA`; DISPLAY of a constant shows it once | VERIFIED |
| S9b | `MOVE HIGH-VALUES` to `9(4)` | accepted by cobc, content not numeric | VERIFIED: rejected by Séance |
| S10 | NEXT SENTENCE and CONTINUE | NEXT SENTENCE also leaves an inline PERFORM (`LOOP 1`, then `S6 2`) | VERIFIED |
| S10b | NEXT SENTENCE in EVALUATE, ELSE, nested loops, at the end, in front of statements | see the probe | VERIFIED |
| S10c | NEXT SENTENCE in one or both size-error branches, in a loop, in front of a period | see the probe | VERIFIED |
| S12 | commas and semicolons | spaces, also without a space next to them and after a PIC string; `DISPLAY 1,5`: `15`; `A., DISPLAY B.DISPLAY X.` is three sentences | VERIFIED |
| S12b | `(1 +, 2)` | "unexpected comma delimiter" | VERIFIED: COMPILE ERROR |
| S13 | FILLER with level 88, unnamed items, every kind of 88 value | see the probe | VERIFIED |
| S13b | numeric item, 88 `VALUE SPACES` | "literal type does not match numeric data type" | VERIFIED: COMPILE ERROR |
| S13c | level 10, then 05, under 01 | "no previous data item of level 05" | VERIFIED: COMPILE ERROR, **corrected**: v1 accepted it |
| S13d | `IF cond-name = 'A'` | "invalid expression" | VERIFIED: COMPILE ERROR |
| S13e | `SET data-item TO TRUE` | "invalid SET statement" | VERIFIED: COMPILE ERROR |
| S14 | `ALL literal` | MOVE `ALL '123'` to `S9(4)`: `+2312`; `ALL '123456'` to `S9(4)`, `9(2)V9`, `V99`: `+5612`, `12.0`, `.00`; VALUE `ALL '123'` in `9(4)`: `1231`; `ALL ''` is a space | VERIFIED |
| S15 | `S9` item 0 against negative literals | `< -9` false, `< -10` **true**, `< - 10` false, `= -10` false; 88 range `-84 THRU 5` does not match | VERIFIED: GnuCOBOL bug -> rejected |
| S15b | the same with constant expressions, `S9` item 0 | `< -80 - 4`, `< -84 / 1`, `< 2 - 86`, `< (-84)` **true**; `< - 84` and `< -84 * T` false; `EVALUATE -84 / 1 WHEN > A` matches | VERIFIED: GnuCOBOL bug -> rejected |
| S16 | `NOT ZERO` before an operator | `B = 2 AND NOT ZERO < A` is true for A > 0; `A = 1 OR NOT ZERO = A` is always true; `IF NOT ZERO = A` crashes cobc (N24 has the same cause) | VERIFIED: GnuCOBOL bug -> rejected |
| S17 | sums and products of literals beyond 64 bits | `5000000 * 5000000 * 5000000 * T` into `S9(18)` → `-127208515966861312`; `99999.99999 * 99999.99999` → `776627961`; the unscaled digits wrap around in signed 64 bits. `T * 5000000 * ...` and `3037000499 * 3037000499` are right | VERIFIED: GnuCOBOL bug -> rejected |
| S18 | large and small quotients, and quotients in expressions | a quotient keeps 38 decimals, or more when the dividend has more decimals than the divisor | VERIFIED, **corrected**: v1 kept 38 significant digits |
| S19 | constant folding, zero divisors times 0, powers of folded constants | `1 / Z * 0` is 0 and no size error, `0 * (1 / Z)` and `1 / Z * 0.0` are size errors; `(6 / 3) ** 64` and `(2 ** 32) ** 2` are 0, `(- 2) ** 64` is exact | VERIFIED, **corrected**: v1 differed in all of these |
| S19b | `6 / 3 * 900000000000000000 * 10` | `-446744073709551616` (like S17) | VERIFIED: GnuCOBOL bug -> rejected |
| S20 | `ADD ... TO A B C` where A is an addend | one addend is read again for each receiver, several are summed once; literal zeros behind an addend do not count | VERIFIED, **corrected**: v1 always read them again |
| S21, S21b | literals that start with a point; `1 +.5` | `DISPLAY .5 .50 -.5` as written; "unexpected Literal" | VERIFIED; S21b COMPILE ERROR |
| S22 | comparison of two constants, also sums and products of literals | right for integers, for `- 1.5` and for items; with decimals `-60.8 >= -25.0` and `1.23 = 12.3` are true, `131.47 >= 99.199` and `11 >= -5.1 + 13.5` false. Of 7,500 random pairs 279 were wrong, always with decimals | VERIFIED: GnuCOBOL bug -> rejected |
| S23 | `DISPLAY TALLY` with an own item TALLY | "'TALLY' is ambiguous; needs qualification" | VERIFIED: COMPILE ERROR |
| S24 | `DECIMAL-POINT IS COMMA` | `9(3)V99` shows `007,00`; `1,5` is one number, also in parentheses | VERIFIED: rejected by Séance, **corrected**: v1 ignored the clause |
| S24b | `PROGRAM COLLATING SEQUENCE IS` an EBCDIC alphabet | `'a' < '1'` is true | VERIFIED: rejected by Séance, **corrected**: v1 ignored it |
| S24c | `WITH DEBUGGING MODE` | lines with `D` in column 7 run | VERIFIED: rejected by Séance, **corrected**: v1 ignored it |
| S24d | switch status, symbolic character and class of SPECIAL-NAMES in use | `[OFF]`, `[*]`, `[VOWEL]` | VERIFIED: rejected by Séance |
| S24e | names of computers and devices, currency sign, unused alphabet and class | no effect | VERIFIED |
| S25 | two items and two paragraphs of the same name, not used | accepted; both paragraphs run by falling through | VERIFIED: rejected by Séance as unsupported |
| S25b | `DISPLAY` of such an item without qualification | "'A' is ambiguous; needs qualification" | VERIFIED: COMPILE ERROR |
| S25c | AUTHOR, REMARKS and SECURITY with an apostrophe, `(`, `@`, `#`, 22 digits | any text is accepted | VERIFIED, **corrected**: v1 rejected such text |
| S25d | paragraphs `10` and `010`; `ADD N ZERO 1`, `SUBTRACT N FROM ZERO` | two different paragraphs; `[+006]`, `[-006]` | VERIFIED: rejected by Séance as unsupported |
| S11 | levels 02 and 03, FILLER, unnamed item, EXIT paragraph, END PROGRAM | `[A][D]` | VERIFIED |
| S11b | EXIT paragraphs as targets of every PERFORM and of fall-through, with extra periods; END PROGRAM over two lines, in quotes, then comments | `I 4`, `NEXT`, `LAST` | VERIFIED |
| S11c | `END PROGRAM p-s11c.` for `P-S11C` | "END PROGRAM 'p-s11c' is different from PROGRAM-ID 'P-S11C'" | VERIFIED: COMPILE ERROR |
| S11d | END PROGRAM behind an IF without a period | "unexpected END PROGRAM" | VERIFIED: COMPILE ERROR |
| S11e, S11g | a second program behind END PROGRAM; a program nested in the first | only `FIRST` is shown | VERIFIED: rejected by Séance |
| S11f | EXIT between statements, in an IF, in a loop, without a paragraph | ignored: `1` to `6` are all shown | VERIFIED |
| S11h | END PROGRAM without a period at the end of the source | accepted with a warning | VERIFIED |
| S11i | EXIT directly in front of the next WHEN | the WHEN is forgotten and WHEN OTHER runs (`WRONG` twice) | VERIFIED: GnuCOBOL bug -> rejected |
| S11j | EXIT in IF, ELSE, WHEN, loops, size-error branches and between sentences | does nothing | VERIFIED |
