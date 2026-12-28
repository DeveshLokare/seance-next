# Roadmap: batch COBOL-85

Goal of this version: Séance translates and verifies ordinary **batch COBOL-85 programs as GnuCOBOL 3.2
accepts them** (`cobc -x`, default dialect), including copybooks, files and `CALL`.

The v1 principles do not change: correctness over coverage, deterministic translation, GnuCOBOL as the
ground truth, readable Java. A construct that is not supported yet still gives a clear error.

## Milestones

Each milestone is one Kiro spec in `.kiro/specs/` and ships on its own.

| # | Spec | Contents | Needs |
|---|---|---|---|
| 1 | [`coverage-and-syntax`](../.kiro/specs/coverage-and-syntax/requirements.md) | coverage report, `EVALUATE`, 88-levels, `ON SIZE ERROR`, `REMAINDER`, abbreviated conditions, `INITIALIZE`, continuation lines, free format | - |
| 2 | [`byte-storage`](../.kiro/specs/byte-storage/requirements.md) | groups as operands, `REDEFINES`, `COMP`/`COMP-3`/`COMP-5`, edited PICs, qualified names, class conditions, `**` with a variable whole exponent, `PIC A`, several receiving fields | 1 |
| 3 | [`tables-and-strings`](../.kiro/specs/tables-and-strings/requirements.md) | `OCCURS`, indexes, `SEARCH`, reference modification, `STRING`/`UNSTRING`/`INSPECT`, common functions | 2 |
| 4 | [`control-flow`](../.kiro/specs/control-flow/requirements.md) | SECTIONs, `PERFORM THRU`, `GO TO`, `EXIT`, `TEST AFTER` | 1 |
| 5 | [`files-and-copybooks`](../.kiro/specs/files-and-copybooks/requirements.md) | `COPY`, sequential files, `RETURN-CODE`, `SORT`/`MERGE`, relative and indexed files | 2, 3, 4 |
| 6 | [`multi-program`](../.kiro/specs/multi-program/requirements.md) | `CALL`, `LINKAGE SECTION`, `CANCEL`, `RETURN-CODE` of a subprogram | 2, 5 (multi-file upload) |

Milestone 1 is built (2026-12-28).

Milestone 4 does not depend on 2 or 3, so it can move earlier if the coverage report shows that real
programs need it more. The 20 generated programs in `baseline/` do not: moving 4
earlier makes none of them translate sooner.

Changed on 2026-12-27 after that baseline: `RETURN-CODE` moved from 6 to 5, because 9 of the 20 programs use it
and 7 of them need nothing else from 6, and variable exponents, which no milestone had, were added to 2.

Changed on 2026-12-28 after the NIST run: `PIC A` and arithmetic with several receiving fields, which no milestone
had, were added to 2. Without them milestones 2 to 6 would unlock 262 of the 458 programs instead of 296.
Declaratives stay out: they take much work, and none of the 20 generated programs uses them.

## Rules for every milestone

These apply to all six specs and are not repeated in them.

1. **Probes first.** The first task of each spec writes probes in `verification/`, records them in the
   Docker dev image, and adds the results to the Verified_Table. No runtime or translator code comes before
   that. Text marked **VERIFY** in a spec is an expectation, not a fact.
2. **Every layer moves together.** A new construct is finished only when the lexer/parser, AST and
   `AstEquality`, `CobolPrinter`, `Validator`, `JavaEmitter`, `InputGenerator` (when it affects inputs),
   `JavaMutator` (when it adds a mutation site) and `ProgramArbitraries` all know it.
3. **Existing output is stable.** The golden files of the six v1 samples do not change unless the spec
   says so.
4. **The validator is the security boundary.** A rejected program never reaches `cobc`.
5. **Definition of done.** `mvn -q clean verify` passes, the default tier in Docker stays near its
   5-minute budget, the thorough tier has run once at the end of the spec, and `README.md`,
   `CHANGELOG.md`, `MEMORY.md`, `KIRO_NOTES.md` and `structure.md` are up to date.
6. Each milestone adds at least one bundled sample that shows its features, with a stored explanation.

## Measuring progress

- **NIST COBOL-85 test suite**: run the coverage report over its programs after each milestone and record
  the share that translates and the share that verifies. Its licence and source are checked before any file
  is added to this repository; until then it stays outside.
  Its licence is not stated, so only a splitter and the numbers are here (`baseline/nist/`).
  After milestone 1: 0 of 458 programs translate, 65 % of the statements are supported. Every program writes its
  result to a print file, so none can translate before milestone 5. By the constructs found, milestones 2 to 6
  unlock at most 0, 0, 4, 258 and 296 programs (cumulative; the report names only the first construct of a statement).
  What no milestone has: declaratives (`USE`, with `DEBUGGING MODE`) hold back 78 more programs and a
  `COLLATING SEQUENCE` 12.
- **Real programs**: a small set chosen by the project owner. These decide the order of work when they
  disagree with the NIST numbers.

## Not in this version

CICS, embedded SQL (DB2), IMS, JCL, EBCDIC data, Report Writer, Screen Section, Communication Section,
`ALTER`, `RENAMES` (level 66), `COMP-1`/`COMP-2` floating point, object-oriented COBOL, nested programs with
`GLOBAL`, declaratives (`USE`), segmentation, `CORRESPONDING`, and GnuCOBOL's system routines (`SYSTEM`,
`CBL_*`, `C$*`). Each is reported by name.

`ALTER`, `RENAMES`, `CORRESPONDING`, declaratives, nested programs and Report Writer are part of COBOL-85.
They are left out because they are rare or costly; the coverage report will show if that is wrong.

## Preliminary probe results

Run on 2026-12-26 with the local Windows build of GnuCOBOL 3.2.0. They shaped the specs, but **they are not
in the Verified_Table**: each must be recorded again in Docker by the milestone that uses it.

| Topic | Observed | Milestone |
|---|---|---|
| Size error, several receivers | `ADD 10 TO A B ON SIZE ERROR` with A `99` = 95, B `999` = 95: A keeps 95, B becomes 105, the SIZE ERROR branch runs and the NOT branch does not | 1 |
| Size error and rounding | `COMPUTE V ROUNDED = 9.96` into `9V9`: size error, V unchanged. Truncating decimals (`1.999` → `1.9`) is not a size error | 1 |
| `REMAINDER` | 17 by 5: quotient 3, remainder 2. On a zero divisor both receivers are unchanged | 1 |
| `SET cond TO TRUE` | stores the first value, or the first value of the first range | 1 |
| `INITIALIZE` group | numeric items to zero, alphanumeric to spaces, `FILLER` untouched | 1 |
| Signed DISPLAY bytes | -123 in `S9(3)` is stored as `12s` (last digit + 0x40); +123 as `123` | 2 |
| `COMP-3`, `COMP` bytes | -12.50 in `S9(3)V99 COMP-3` is `01 25 0D`; 1234 in `S9(4) COMP` is `04 D2` (big-endian) | 2 |
| `COMP` sizes | `99`: 1 byte; `S9(4)`: 2; `S9(5)`: 4; `S9(10)`: 8 | 2 |
| `COMP` and `COMP-5` range | `COMP` drops high-order decimal digits (12345 into `9(4)` → `2345`); `COMP-5` keeps 12345 in `S9(4)` | 2 |
| Non-numeric data in arithmetic | computes garbage silently; with `cobc -debug` the program stops with status 1 | 2 |
| Subscript out of range | silently reads and **overwrites neighbouring memory**; with `cobc -debug` the program stops with status 1 | 3 |
| Fixed clock | `COB_CURRENT_DATE` fixes the date and time that `FUNCTION CURRENT-DATE` returns | 3 |
| Falling out of a performed range | a `GO TO` out of a performed paragraph keeps running until control reaches the end of that paragraph or the program stops | 4 |
| Long `LINE SEQUENTIAL` record | `ABCDEFGH` read into `X(5)` gives `ABCDE` with status 06, and the rest is returned as the next record | 5 |
| Missing file | with FILE STATUS: status 35 and the program continues; without: the program stops with status 1 | 5 |
| File names | an unquoted `ASSIGN TO OUTDD` writes `OUTDD`, and the environment variable `DD_OUTDD` redirects it | 5 |
| Missing subprogram | `ON EXCEPTION` runs; without it the program stops with status 1 | 6 |
| Subprogram state | WORKING-STORAGE survives between calls until `CANCEL` | 6 |
| `CALL 'SYSTEM'` | **runs a shell command**. The name in `CALL identifier` is also resolved at run time | 6 |
