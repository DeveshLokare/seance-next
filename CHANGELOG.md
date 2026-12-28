# Changelog

All notable changes to Séance are recorded here. Format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/); the project is pre-release, so entries
accumulate under **Unreleased** until the first tagged version. Numbers in parentheses are
`cobol-parser` task IDs.

## [Unreleased]
### Added (documentation page)
- `/doc`: a page that shows with examples which COBOL is supported, which is not, and what to use instead. The start page and the list of unsupported places link to it. `DocPageTest` runs all its examples through the translator.
### Fixed (found with the NIST COBOL-85 suite)
- A comment entry may hold any text: `AUTHOR. JOHN'S CODE.` was rejected because of the apostrophe.
- Reported as unsupported by name, where they were syntax errors that ended the coverage report: `DECLARATIVES` and `USE`, two items or two paragraphs of the same name, numeric paragraph names, `REPLACE`, `STOP` with a literal, `ZERO` as an operand of `ADD`, `SUBTRACT`, `MULTIPLY` and `DIVIDE`, `IS EXTERNAL`, `LEADING` / `TRAILING` without `SIGN`, `PROGRAM-ID ... IS INITIAL`, `LINE-COUNTER` and `PAGE-COUNTER`, and the verbs of the Communication Section and of older compilers (`SEND`, `EXHIBIT`, `TRANSFORM` and others).
- The coverage report reads on when a skipped copybook holds the beginning of an entry, an `IF`, or the rest of the program.
### Added (NIST suite)
- `baseline/nist/`: a splitter for the suite, how to get it, and the coverage after milestone 1.
### Fixed (configuration section)
- Entries of the CONFIGURATION SECTION that change what a program does were skipped without a word, so the Java gave other output than GnuCOBOL. They are reported as unsupported now: `DECIMAL-POINT IS COMMA` (`007,00`), `COLLATING SEQUENCE`, `WITH DEBUGGING MODE`, `CONSOLE IS CRT`, `NUMERIC SIGN`, `SYMBOLIC CHARACTERS` and switches. Names of computers and devices, alphabets, the currency sign and unused classes are still skipped.
- A condition with a class of `SPECIAL-NAMES` (`IF X IS VOWEL`) is reported as unsupported, not as a syntax error.
- Haunt the Java said "Not caught" when verification could not run or finish. It now says that the result is open.
### Fixed (coverage report)
- Class conditions (`IS NUMERIC`, `NOT ALPHABETIC`), special registers (`RETURN-CODE`, `TALLY` and others) and subscripts with a space in front of the parenthesis (`WS-TOTAL (I)`) are reported as unsupported, by name. They were syntax errors before, and a syntax error ends the coverage report.
- The coverage report reads on behind `COPY ... REPLACING ==:TAG:== BY ==X==`, also when the replaced text contains a period.
- The coverage report finds a variable exponent next to an item that is unsupported itself (`COMP-3`).
- An error in front of a `COPY` is reported. The report took the copybook as its explanation, although a copybook can only explain what follows it.
- An item that is named like a special register and used (`01 TALLY PIC 9.`) is rejected; GnuCOBOL rejects it too.
### Fixed (web page)
- A long output line in the tables of failing runs scrolls inside its cell. It made the whole page wider before.
### Added (sample and wrap-up of milestone 1)
- Sample `ticket-pricing`, the seventh: a ticket counter with a menu in `EVALUATE` (`THRU`, `ALSO`, `ANY`, `TRUE`, `WHEN OTHER`), level-88 names and `ON SIZE ERROR`, with a stored explanation. A test checks that 100 generated runs reach every `WHEN` branch and both size-error branches. The other six samples, their Java and their inputs are unchanged.
### Changed (sample and wrap-up of milestone 1)
- README and `cobol-semantics.md`: the lists of supported and unsupported COBOL match what the parser and Validator do.
### Added (verification of the new syntax)
- Verify: up to 64 numeric constants per program and 64 text literals per item steer the generated inputs (16 before). With more than 6 numeric constants the first inputs go through them one by one, and later inputs combine them with random values of the other items, so a menu with 60 codes has every branch run in 100 runs; it was 11 before. Several long menus in one program each get their own values.
- Verify: for text compared by order (`WHEN 'B' THRU 'D'`, `X > 'M'`) the values just outside the range are tried too. The inputs of all other programs, and of the six samples, are unchanged for the same seed.
- Haunt the Java can also change a text value, a constant for zero or spaces, a size-error check, and each comparison inside a longer condition.
### Changed (verification of the new syntax)
- The order comparison of an item with a negative constant that has more integer digits is also reported as unsupported when the constant is written as a sum, product or quotient of literals (`IF A < -80 - 4`).
- Haunt the Java: a seed picks another line than before for `grade-calculator` (35 possible changes instead of 20), `payroll` (14, was 12), `savings-goal` (15, was 13) and `tax-calculator` (45, was 42). `compound-interest` and `simple-interest` are unchanged.
### Fixed (verification of the new syntax)
- `ACCEPT` into a numeric item: GnuCOBOL stops reading at the digit that fills the item, so `5-` or `4e` into `PIC 9(3)` is 5 or 4, and only `5-` into `PIC 9(3)V9` is zero. The Java gave zero for all of them. Tabs are skipped like spaces. The runtime jar changes, the generated Java does not.
- `PERFORM ... UNTIL A = 1 OR 2` directly in front of `NOT ON SIZE ERROR` was rejected as a syntax error.
- An `EVALUATE` that ends with an empty `WHEN OTHER`, directly in front of the `END-EVALUATE` of another one, is reported as unsupported. GnuCOBOL 3.2.0 skips the rest of the paragraph there, so verification failed; `CONTINUE` helps.
- A comparison of two constants of which one has decimals (`IF 1.5 > 1.25`) is reported as unsupported. GnuCOBOL 3.2.0 gets some of them wrong (`1.23 = 12.3` is true), so verification failed.
- Verify: a program that ends with 64 to 128 KB of output could be reported as different from its correct translation on a busy machine, because the COBOL side was judged before its output had been read to the end.
- `POST /api/haunt` built every possible changed program in memory to pick one, up to several GB for a 50 KB source. It now builds only that one.
### Added (INITIALIZE, EXIT and END PROGRAM)
- `INITIALIZE` of items and groups, with `REPLACING NUMERIC` and `ALPHANUMERIC`. The Java has one store per item, and a very large group is spread over several methods. `WITH FILLER`, `TO VALUE`, `TO DEFAULT` and other categories are reported as unsupported.
- `EXIT`, which does nothing wherever it stands. Directly in front of the next `WHEN` it is reported as unsupported, because GnuCOBOL may then run a wrong branch. `EXIT PARAGRAPH`, `EXIT PERFORM CYCLE` and the others are now reported by their full name.
- `END PROGRAM name.`; the name has to match PROGRAM-ID, including upper and lower case, as in GnuCOBOL. A second program in the same source is reported as unsupported.
### Changed (INITIALIZE, EXIT and END PROGRAM)
- `NUMERIC`, `ALPHANUMERIC`, `ALPHABETIC`, `NUMERIC-EDITED`, `ALPHANUMERIC-EDITED`, `NATIONAL-EDITED`, `REPLACING`, `DEFAULT` and `END` are reserved words, as in GnuCOBOL, and no longer accepted as names.
### Added (value lists and point literals)
- Conditions with a list of values in parentheses: `IF A = (1 OR 2)`, `IF CODE NOT = ("X" AND SPACES)`. An operator inside the list, or `NOT <>` in front of it, is still reported as unsupported, because GnuCOBOL gets it wrong.
- Numeric literals that start with a point: `VALUE .50`, `MOVE -.5 TO N`.
### Added (size errors and REMAINDER)
- `ON SIZE ERROR` and `NOT ON SIZE ERROR` on `ADD`, `SUBTRACT`, `MULTIPLY`, `DIVIDE` and `COMPUTE`, and the words `END-ADD` to `END-COMPUTE`. A result that does not fit leaves its item unchanged, and the Java reads `if (total.tryStore(...)) { ... } else { ... }`. `seance-runtime`: `CobolNumeric.tryStore` and `tryStoreRounded`.
- `DIVIDE ... GIVING q [ROUNDED] REMAINDER r`, with `INTO` and `BY`. `seance-runtime`: `CobolMath.remainder`.
- Verify: for programs with a size-error phrase, the generated inputs contain zero divisors and large and small operands, so that both branches run. The inputs of all other programs are unchanged.
### Fixed (arithmetic)
- `ADD A B TO A C` summed the addends again for every receiving item. GnuCOBOL does that only for a single addend, so `C` got a wrong value.
- A quotient kept 38 significant digits instead of 38 decimals, so the last decimals of a very large quotient were wrong.
- `COMPUTE X = 1 / Z * 0` with Z = 0 left X unchanged. GnuCOBOL stores 0.
- Powers of constant expressions follow GnuCOBOL's 64-bit arithmetic in more cases: `(6 / 3) ** 64` is 0, and `(- 2) ** 64` is exact. A constant quotient in a product of literals that does not fit 64 bits (`6 / 3 * 900000000000000000 * 10`) is reported as unsupported.
### Added (conditions and EVALUATE)
- `EVALUATE` with any number of subjects (`ALSO`), values, `THRU` ranges, `ANY`, conditions, partial conditions (`WHEN > 10`), `TRUE`/`FALSE`, stacked `WHEN`s and `WHEN OTHER`. It becomes an `if / else if / else` chain, and its values steer the generated inputs.
- Abbreviated conditions (`A = 1 OR 2`, `A > 1 AND NOT > 5`), `<>`, and `GREATER` / `LESS THAN OR EQUAL TO`.
- `NEXT SENTENCE`, as a jump out of a labelled block, or as nothing at the end of a sentence.
### Changed (conditions and EVALUATE)
- `ALSO` and `OTHER` are reserved words, as in GnuCOBOL, and no longer accepted as names.
### Fixed (conditions and EVALUATE)
- `NOT` directly before a comparison that starts with `ZERO` (`A = 1 OR NOT ZERO = A`) is reported as unsupported. GnuCOBOL 3.2.0 reads `NOT ZERO` as a sign test or crashes, so the Java did something else than the original. `NOT (ZERO = A)` works.
- A sum or product of literals beyond 64 bits (`COMPUTE N = 5000000 * 5000000 * 5000000`) is reported as unsupported. GnuCOBOL 3.2.0 lets it wrap around, so verification failed.
### Added (data entries)
- Level-88 condition names (lists, `THRU` ranges, every constant) and `SET name ... TO TRUE`. Each becomes a Java method such as `isAtEof()`, and its values steer the generated inputs.
- `FILLER` and unnamed items, and levels 02 to 04.
- `HIGH-VALUES`, `LOW-VALUES`, `QUOTES` and `ALL literal` in `VALUE`, `MOVE`, `DISPLAY` and comparisons with text items.
### Fixed
- Items of one group with different level numbers are rejected, as GnuCOBOL does. They were accepted before.
- An order comparison of an item with a negative literal that has more integer digits (`PIC S9` against `-84`) is reported as unsupported. GnuCOBOL 3.2.0 ignores the sign in that case, so verification failed.
### Added (source formats)
- Continuation lines (`-` in column 7) for literals, words and numbers; inline comments (`*>`); free format after `>>SOURCE FORMAT IS FREE`, and back with `FIXED`.
- Commas and semicolons as separators outside parentheses, and a period directly followed by the next statement.
- The error for an invalid character in column 7 now mentions the free-format directive.
### Added (coverage report)
- When a program uses something unsupported, Summon now lists every such place instead of only the first: counts per construct, how many statements can be translated, and a clickable list. `POST /api/translate` adds `coverage` to that 422 body; `error`, `line` and `column` are unchanged.
- `scripts/coverage.sh` and `.ps1` `<folder>`: the same for every COBOL file in a folder, with the constructs that block the most files first. They run nothing and need no GnuCOBOL.
- `seance-core`: `Seance.coverage(String)`, package `coverage`, and `UnsupportedFeatureException.construct()`.
### Changed (front end)
- `SORT`, `MERGE`, `RELEASE`, `RETURN`, `CANCEL`, `GENERATE`, `INITIATE`, `TERMINATE` and `EXEC SQL|CICS|DLI` are reported as unsupported instead of as unknown statements.
- Words that GnuCOBOL reserves (the verbs above, `NEXT`, `SENTENCE`, `WHEN`, `AT`, `INVALID`, some `END-` words) are no longer accepted as names. `MOVE 1 TO A NEXT SENTENCE` was read as a second target called `NEXT`.
- The lexer reads the whole source even after an error, so an unreadable character no longer causes a misleading parser error in front of it.
### Added (coverage-and-syntax, ground truth)
- `docs/ROADMAP.md` and six specs for batch COBOL-85. `verification/`: probes S1 to S11 for the syntax of milestone 1, recorded with GnuCOBOL 3.2.0 in Docker. No change to translation or verification yet.
- `.kiro/steering/cobol-semantics.md` is split: a short core that is always loaded, and four `semantics-*.md` files that load by topic.
- Tests: the golden files keep LF line endings on every checkout (`.gitattributes`), and `SampleCatalogTest` no longer depends on them, so the suites also pass from a Windows checkout with `core.autocrlf=true`.
### Changed (input generation)
- Verify: an alphanumeric ACCEPT target that a condition compares with literals (IF, PERFORM UNTIL, PERFORM VARYING ... UNTIL, any operand order, inside AND / OR / NOT) now gets one of those literals, cut to the field length, in half of its generated lines, and input `k` starts with literal `k`, so every literal is tried once the run count reaches the number of literals (at most 16 per item). A menu loop such as `PERFORM ... UNTIL WS-AGAIN = 'N' OR WS-AGAIN = 'n'` no longer runs out of input and ends INCONCLUSIVE. Targets without literals get exactly the same inputs as before for the same seed; the inputs of the six bundled samples are unchanged. Translation, comparison and verdicts are unchanged.
- `seance-core`: `InputSchema.literals()` and `literalsFor(name)`; the two existing `InputSchema` constructors still work.
### Added (open a file, download the Java)
- COBOL editor: **Open .cbl file** next to the sample picker, and drag and drop onto the editor (dashed highlight). Accepts `.cbl`, `.cob`, `.cobol` and `.txt` up to 50 KB (checked before reading), read as UTF-8; warns about invalid UTF-8 (other encodings such as EBCDIC are not supported) and about tab characters, without changing the text. Opening a file asks before replacing edited text, clears the previous Java, explanation and verification, and shows the file name in the editor header.
- Java panel: **Download .java** (`<className>.java`, UTF-8, LF, exactly the displayed text, through a Blob URL that is revoked afterwards), enabled only after a successful Summon and disabled again once the COBOL changes; **Download runtime jar** and a "How to run" section with the `javac` and `java` commands.
- `GET /download/seance-runtime.jar`: the jar at `SEANCE_RUNTIME_JAR` as an `application/java-archive` attachment, cacheable for an hour with `Last-Modified`; 404 with an error body when the file is missing; not rate limited. The smoke-test scripts check it.
- `docs/UI-CHECKLIST.md`: manual checks for opening files and downloading.
### Added (test cases view)
- `seance-core`: `VerificationReport.runRecords()`, one `RunRecord` per executed run in order (index, input lines, outcome MATCHED / MISMATCHED / TIMEOUT / CRASHED / INCONCLUSIVE, the comparison the counts are made of, and details: both run kinds, outputs, `truncated`, first differing line, per-run milliseconds). Each output is cut to 100 lines and 4 KB, a MATCHED run stores its output once, and after about 1 MB the remaining runs keep only index, input and outcome (`detailsOmitted`). Verification behaviour, verdicts, counts, failures and the minimal counterexample are unchanged; the old `VerificationReport` constructor still works and gives an empty list.
- `POST /api/verify` and `/api/haunt` return `runRecords`; the schema is in the README.
- Verification panel: a collapsed "Show test cases (N)" toggle under the verdict with All / Failed / Timeout filters, one row per run (number, status badge, input), rows that expand to the inputs and the outputs (one block when GnuCOBOL and Java agree, side by side with the first differing line highlighted otherwise), "Copy input", and notes for cut or omitted output. Row bodies are built only when opened.

### Changed (CI)
- Verification: a separate compile timeout for cobc and the Java compile (`SEANCE_COMPILE_TIMEOUT`, default 30 s, 1 to 600); runs keep 5 s each. The Java compile had no limit before. The properties that run real programs use a 20 s per-run timeout.
- GitHub Actions: CI (fast tests, the cobc suite in Docker, the production image), a weekly thorough tier, and a deploy workflow that deploys the exact commit CI tested.

### Added (web-app, Haunt the Java; live since commit 82db31e)
- `POST /api/haunt` `{ source, runs?, seed? }` and a "Haunt the Java" button: the server translates the COBOL, picks one single-site mutant of its own translation with the seed, verifies it against GnuCOBOL, and returns the verify shape plus `mutation{ operator, line, original, mutated }`. Any field other than `source`, `runs` and `seed` gives 400, so no Java is ever accepted from the client; a program with no mutation site gives 422; haunt requests share the verify rate limit.
- `seance-core`: `JavaMutator` moved from test code to `dev.seance.core.verify` (public `Operator`, `Mutant`, `mutants`, new `all`), and `Verifier.verifyMutant(cobol, options, mutant)`, which accepts only a mutant of the program's own translation. `Verifier.verify` now delegates to a shared private method; its behaviour is unchanged.

### Added (web-app)
- `seance-web`: JSON API (`/api/translate`, `/api/verify`, `/api/explain`, `/api/samples`, `/api/health`) where every error is `{ error, line, column }`; 50 KB source and 128 KB body limits; per-client rate limits on verify and explain; CSP, `nosniff` and `no-referrer` on every response.
- Explanations: `dev.seance.core.explain` (`ExplanationService`, `Explanation`, `ExplanationRequest`, `ExplanationResult`, `NoOpExplanationService`); an OpenRouter client that requests only `:free` models under a daily cap; a bounded parser for model output; an LRU cache with single-flight; stored explanations for the six samples (`samples/*.explain.json`) and `scripts/regenerate-explanations.*`.
- Static UI (no build step): Summon, Java view with syntax highlighting and COBOL-to-Java line linking, verification panel with the minimal counterexample, explanation panel labelled AI-generated, candle theme with reduced-motion support.
- Production `Dockerfile` (non-root, tini, health check), `deploy/` (Compose with sandbox limits, Caddy with automatic HTTPS), `scripts/smoke-test.*`, `docs/DEPLOY.md`, `README.md`.
- `seance-core` publishes its test classes as a test-jar for the `seance-web` tests.

### Added
- java-translator: `seance-runtime` (`CobolNumeric`, `CobolAlphanumeric`, `CobolIO`, `CobolMath`, `StopRun`, `SizeError`); `NameMapper`, `JavaEmitter`, `MethodSplitter`, `JavaCompilation`, `Seance.translate`; `Dockerfile.dev`, `scripts/`, and `verification/` probes with recorded GnuCOBOL 3.2.0 output.
- equivalence-checker: `Seance.verify` returns a `VerificationReport` (verdict PASSED, FAILED, INCONCLUSIVE, UNAVAILABLE or BUSY, per-run failures, a shrunk failing input, timings) after running the original through GnuCOBOL and the generated Java on the same seeded inputs; `-Pthorough` test tier; `scripts/test-in-docker.*`. Classes: `dev.seance.core.verify` (`CobcRunner`, `JavaRunner`, `InputGenerator`, `EquivalenceChecker`, `Shrinker`, `Verifier`), `Seance.verify`, `BatchHarness` in `seance-runtime`, test tiers (`-Pthorough`), `Dockerfile.test` and `scripts/test-in-docker.*`.
### Fixed (equivalence-checker)
- Parser: an `IF` without a statement, and an `ELSE` without a statement, are now `ParseException`s, as in GnuCOBOL (an empty THEN before a non-empty ELSE stays valid).
- Parser: `NOT` in front of a condition with its own `NOT` (`NOT A NOT = B`) is a `ParseException`; `CobolPrinter` writes `NOT (A NOT = B)`.
- Translator: `DISPLAY` of a zero-length literal (`''`) shows one space, as GnuCOBOL does (probe N26).
### Changed (equivalence-checker)
- `InputGenerator` adds the numeric constants of the program's conditions and their neighbours to the boundary values.
- A GnuCOBOL compiler crash gives the verdict INCONCLUSIVE, not FAILED.
### Changed (java-translator)
- `NumberLiteral` keeps its source spelling (`text`); the printer prints it.
- Unary minus now binds tighter than `**` (`- X ** 2` is `(- X) ** 2`), as GnuCOBOL does; the printer writes `- (X ** 2)` for the other shape. `ParserTest` and `CobolPrinterTest` updated.
- The Validator rejects `PERFORM item TIMES` with a decimal item, a negative VALUE on an unsigned item, and `MOVE +5 TO alphanumeric`.
- The Validator rejects a division inside a condition (IF, PERFORM UNTIL, PERFORM VARYING ... UNTIL) unless the divisor is a single non-zero numeric literal: `UnsupportedFeatureException` at the divisor, with the workaround in the message. GnuCOBOL's result for a zero divisor there is inconsistent (probes N20 to N20d). `ConditionDivisionTest` and `DivisionInConditionCobcTest` cover it; `ProgramArbitraries` divides in conditions only by non-zero literals.
- `FrontEndPerformanceTest.thousandLineProgram()` is public (reused by the translator performance test).
### Added (cobol-parser)
- Maven multi-module build: parent `pom.xml` (Java 21; JUnit 5, AssertJ, jqwik and the Spring Boot BOM
  under `dependencyManagement`) with modules `seance-runtime`, `seance-core`, `seance-web`. The runtime
  and web modules are empty placeholders. (1.1)
- `CobcAvailability` test helper that skips `@Tag("cobc")` tests when `cobc` is not on `PATH`. (1.1)
- `.gitignore` and `KIRO_NOTES.md` with the required headings; `BuildStructureTest`. (1.2, 1.3)
- Exception hierarchy `SeanceException`, `ParseException`, `UnsupportedFeatureException`. (2.1)
- `SourceNormalizer` for fixed-format source, with `SourceNormalizerTest`. (2.2, 2.3)
- `Lexer`, `Token`, `TokenType`, with `LexerTest`. (3.1, 3.2)
- `PicParser` and the `TypedPic` records, with `PicParserTest`. (4.1, 4.2)
- Immutable AST in `dev.seance.core.ast` and `AstEquality`, with `AstEqualityTest`. (5.1–5.3)
- Recursive-descent `Parser` and `FrontEnd`: IDENTIFICATION / ENVIRONMENT / DATA (WORKING-STORAGE)
  / PROCEDURE divisions, every statement of the subset, expressions with COBOL precedence,
  conditions, IF / inline PERFORM scope rules, and rejection of every unsupported construct with its
  position. `ParserTest` covers each form and error branch. (7.1–8.10)
- Six sample programs in `samples/` (simple interest, compound interest, payroll, grade calculator,
  savings goal, tax calculator) with descriptions; `SampleCoverageTest`, `SampleSuiteTest`, and the
  `cobc`-tagged `SampleCobcTest`. (10.1–10.3, 16.1)
- `SymbolTable` and `Validator` (unknown and duplicate names, group-item misuse, unknown paragraphs,
  recursive PERFORM cycles, `**` exponents, numeric/alphanumeric misuse, MOVE type rules, VALUE/PIC
  agreement), with `SymbolTableTest` and `ValidatorTest`. (11.1–11.6)
- Exception boundaries in `FrontEnd` and `Validator`, with unguarded entry points for tests. (11.7)
- `CobolPrinter`, printing an AST as fixed-format COBOL with minimal parentheses, with
  `CobolPrinterTest`. (13.1–13.3)
- jqwik generators (`ProgramArbitraries`, `PicArbitraries`, `TextArbitraries`) and the eight
  properties: round trip, idempotence, robustness, comment / sequence-area / case insensitivity,
  PIC fidelity, validator acceptance. (14.1–14.9)
- `FrontEndPerformanceTest`, `UnsupportedConstructsTest` (one case per unsupported construct, 67
  cases), `FrontEndTest` (error reporting). (16.2–16.4)
- `MEMORY.md` (working notes and decisions) and this changelog.

### Changed
- `.kiro/steering/cobol-semantics.md`: replaced every **VERIFY** item with behaviour observed in
  GnuCOBOL 3.2.0 and filled in the "Verified against GnuCOBOL" table. The DISPLAY form of numeric items
  was corrected (GnuCOBOL prints the decimal point: `012.50`, not `01250`).
- `FrontEnd` now reports the first error in source order across the normalizer, lexer and parser:
  normalizer and lexer errors are held back while the preceding tokens are parsed.
