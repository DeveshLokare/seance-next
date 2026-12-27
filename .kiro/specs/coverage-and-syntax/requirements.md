# Requirements Document

## Introduction

Milestone 1 of `docs/ROADMAP.md`. It does two things:

1. **Coverage report.** Today Séance stops at the first unsupported construct. It will list all of them, so a user knows how far a program is from translating and the project can measure itself on real code.
2. **Everyday syntax.** Constructs that most programs use and that need neither a new memory model nor new control flow: `EVALUATE`, 88-levels, `ON SIZE ERROR`, `REMAINDER`, abbreviated conditions, `INITIALIZE`, scope terminators, continuation lines and free format.

The rules in `docs/ROADMAP.md` ("Rules for every milestone") and all steering documents are binding.

Out of scope: group items as operands other than of `INITIALIZE`, `OCCURS`, `REDEFINES`, other usages, edited PICs, `PERFORM THRU`, `GO TO`, `COPY`, files, `CALL`.

## Glossary

- **Verified_Table**, **Probe**, **Dev_Image**, **Front_End**, **Validator**, **Java_Emitter**, **Runtime**, **Input_Generator**: as in the existing specs.
- **Finding**: One unsupported construct in a program: its construct name, message, line and column.
- **Coverage_Report**: All Findings of a program, a count per construct name, the number of statements seen and the number supported, and whether the scan reached the end of the source.
- **Recovery_Point**: The place where parsing resumes after a Finding.
- **Condition_Name**: A level-88 entry.
- **Conditional_Variable**: The item that a Condition_Name belongs to.
- **Size_Error_Phrase**: `[ON] SIZE ERROR statements` and/or `NOT [ON] SIZE ERROR statements`.

## Requirements

### Requirement 1: Probes and steering

**User Story:** As a developer, I want the new rules confirmed by GnuCOBOL and loaded only when relevant, so that the code follows facts and Kiro's context stays small.

#### Acceptance Criteria

1. THE `verification/` folder SHALL contain Probes for every behaviour in the design's probe table, recorded in the Dev_Image before dependent code is written.
2. THE Verified_Table SHALL gain one row per new Probe; IF a result contradicts this spec, THEN THE developer SHALL correct the spec before writing the code.
3. THE developer SHALL split `cobol-semantics.md` into a short always-included core and topic files that Kiro includes by file match, without losing or changing any rule.
4. WHEN a Probe uses a construct that a later milestone adds, THE `ProbeTranslationTest` SHALL expect a SeanceException until then.

### Requirement 2: Coverage report

**User Story:** As a developer with a large COBOL program, I want to see everything Séance cannot translate in one go, so that I can judge the program without fixing errors one at a time.

#### Acceptance Criteria

1. THE core SHALL provide `Seance.coverage(String)`, which returns a Coverage_Report and never throws a SeanceException.
2. WHEN a program is fully supported, THE Coverage_Report SHALL have no Findings and SHALL be marked complete.
3. WHEN a program has several unsupported constructs, THE Coverage_Report SHALL contain one Finding per statement or data clause that has one (the first in it; an `EVALUATE` can have one for its subjects and one for each `WHEN`), in source order, at most 500; the count per construct name SHALL include those over 500.
4. WHEN `Seance.translate` throws an UnsupportedFeatureException, THE Findings SHALL contain one with the same message, line and column. It need not be the first, because translation checks syntax before meaning.
5. AFTER a Finding in the DATA DIVISION, THE scan SHALL resume at the next clause of the entry or after its period; AFTER a Finding in a statement, at the next verb, scope terminator, ELSE or period of the enclosing block.
6. IF a ParseException occurs, THEN THE Coverage_Report SHALL be marked incomplete, with the error's message and position, and SHALL keep the Findings before it.
7. THE scan SHALL NOT report a construct as unsupported only because an earlier unsupported entry was skipped; an unknown name declared in a skipped entry SHALL NOT be a Finding.
8. THE Coverage_Report SHALL be a pure function of the source, and `Seance.translate` and `Seance.verify` SHALL accept the same programs as before, except that words reserved by GnuCOBOL (`SORT`, `RETURN`, `NEXT`, `WHEN`, `AT`, `INVALID` and others) are no longer accepted as names.
9. THE repository SHALL provide `scripts/coverage.sh` and `scripts/coverage.ps1`, which take a folder and print, for every COBOL file in it, whether it translates, and a total per construct name sorted by the number of files it blocks.

### Requirement 3: Coverage in the API and the UI

**User Story:** As a user of the web app, I want the full list of unsupported constructs next to my code, so that I can click through them.

#### Acceptance Criteria

1. WHEN `/api/translate` answers 422 for an UnsupportedFeatureException, THE body SHALL keep `error`, `line` and `column` and SHALL add `coverage{ complete, statements, supported, counts{}, findings[{ construct, message, line, column }] }`.
2. THE `coverage` field SHALL be absent from every other error body.
3. WHEN `coverage` is present, THE UI SHALL show the counts per construct and the list of Findings; clicking a Finding SHALL select its line in the COBOL editor.
4. THE UI SHALL write all Finding text with `textContent`.

### Requirement 4: Source format

**User Story:** As a developer, I want continuation lines and free-format source accepted, so that I do not have to reformat real programs.

#### Acceptance Criteria

1. WHEN column 7 holds `-` and the previous code line ends inside an alphanumeric literal, THE Front_End SHALL continue the literal from the character after the opening quote of the continuation line, with the previous line padded with spaces to column 72.
2. WHEN column 7 holds `-` and the previous line does not end inside a literal, THE Front_End SHALL join the first non-space character of the line directly to the last non-space character of the previous line.
3. IF a continuation line continues an open literal without the same quote, THEN THE Front_End SHALL throw a ParseException at that line. A continuation line after a closed literal SHALL start a new literal; one with nothing before it SHALL be an ordinary line (S8e, S8f).
4. WHEN the source contains `>>SOURCE [FORMAT] [IS] FREE` or `FIXED`, THE Front_End SHALL read the following lines in that format.
5. WHEN `*>` occurs outside a literal in either format, THE Front_End SHALL ignore the rest of the line.
6. IF fixed-format source has an invalid character in column 7, THEN THE error message SHALL mention the free-format directive.
7. THE Front_End SHALL keep the original line and column of every token; a continued literal or word has the position of its first part.
8. WHEN a comma or semicolon stands outside a literal, a PIC string and parentheses, THE Front_End SHALL treat it as a space; inside parentheses it SHALL be a ParseException (S12, S12b).
9. WHEN a period is followed by a letter, a comma or a semicolon, THE Front_End SHALL end the sentence there.
10. IF another compiler directive or a free-format line over 512 characters is used, THEN THE Front_End SHALL report it as unsupported; `>>D` lines in free format SHALL be ignored.

### Requirement 5: 88-level condition names

**User Story:** As a developer, I want condition names translated into named Java checks, so that the Java keeps the intent of the COBOL.

#### Acceptance Criteria

1. THE Front_End SHALL accept level-88 entries with `VALUE`/`VALUES [IS|ARE]` followed by one or more literals, figurative constants or `THRU`/`THROUGH` ranges under any elementary item, including `FILLER`. A level 88 on a group item SHALL be reported as unsupported until `byte-storage`. A number given for a text item SHALL be taken as its digits (S13).
2. IF a Condition_Name has no Conditional_Variable or a literal of the wrong kind, THEN THE Validator SHALL reject it at the entry. A reversed range and a value that does not fit the item SHALL be accepted and never match, with a warning (S4b, S4d).
3. WHEN a Condition_Name is used as a condition, THE Java_Emitter SHALL call a method named after it (`AT-EOF`: `isAtEof()`) that compares the Conditional_Variable with each value or range.
4. WHEN `SET cond ... TO TRUE` runs, THE Generated_Program SHALL store the first value (the low end of a range) in each Conditional_Variable, in order.
5. IF `SET cond TO FALSE` is used, THEN THE Front_End SHALL report it as unsupported.
6. THE Input_Generator SHALL treat the values and range ends of a Condition_Name like literals compared with its Conditional_Variable.
7. IF an item is compared by order with a negative literal, or a constant expression with a negative value (S15b), that has more integer digits than the item, directly or through a Condition_Name range, THEN THE Validator SHALL report it as unsupported (S15).

### Requirement 6: EVALUATE

**User Story:** As a developer, I want `EVALUATE` translated to a readable if-chain, so that menus and case logic work.

#### Acceptance Criteria

1. THE Front_End SHALL accept `EVALUATE` with one or more subjects joined by `ALSO`, where a subject is an expression, an item, a literal, `TRUE` or `FALSE`, ended by `END-EVALUATE`, a period, or the end of the IF or PERFORM around it.
2. THE Front_End SHALL accept `WHEN` objects `ANY`, `[NOT] value`, `[NOT] value THRU value`, a condition, a partial condition (`> 10 AND < 20`, `POSITIVE`), `TRUE` and `FALSE`, and `WHEN OTHER` as the last branch, behind a `WHEN` that has statements (S5j, S5k). NOT applies to a whole range.
3. WHEN several `WHEN` phrases precede one statement list, THE Generated_Program SHALL run the list if any of them matches; a last `WHEN` without statements SHALL do nothing (S5e). It SHALL be followed by `END-EVALUATE` or a period (S5n). IF such an `EVALUATE` is the last statement of another `WHEN`, THEN THE Front_End SHALL report it as unsupported (S5m); with an empty `WHEN OTHER` only in front of the outer `END-EVALUATE` (S5p).
4. THE Generated_Program SHALL test the branches in source order and run at most one statement list.
5. IF the number of objects differs from the number of subjects, or the kinds do not match, THEN THE Front_End SHALL throw a ParseException: a value takes values and partial conditions, a condition takes `TRUE` and `FALSE`, and `TRUE` or `FALSE` takes conditions (S5g, S5h, S5i, S5l).
6. THE rules for comparisons in a condition (division, mixed kinds, constants, S15) SHALL apply to every subject and object.
7. THE Input_Generator SHALL treat `WHEN` literals and range ends like literals compared with the subject.

### Requirement 7: ON SIZE ERROR and REMAINDER

**User Story:** As a developer, I want overflow handling translated exactly, so that guarded arithmetic takes the same branch as in COBOL.

#### Acceptance Criteria

1. THE Front_End SHALL accept a Size_Error_Phrase on `ADD`, `SUBTRACT`, `MULTIPLY`, `DIVIDE` and `COMPUTE`, and their `END-` terminators, also without a phrase. The two parts may come in either order, each at most once and with at least one statement; a phrase and an `END-` word belong to the innermost open arithmetic statement that can take them (S1b to S1e).
2. WHEN a statement has a Size_Error_Phrase and a result does not fit the integer digits of a receiver after rounding, THE Generated_Program SHALL leave that receiver unchanged and still store the other receivers.
3. WHEN at least one receiver had a size error, THE Generated_Program SHALL run the `ON SIZE ERROR` statements once, after all receivers; otherwise it SHALL run the `NOT ON SIZE ERROR` statements.
4. WHEN a divisor is zero, THE Generated_Program SHALL treat it as a size error of every receiver of the statement.
5. WHEN a statement has only `NOT ON SIZE ERROR`, THE Generated_Program SHALL still leave an overflowing receiver unchanged (S2).
6. WHEN a statement has no Size_Error_Phrase, THE Generated_Program SHALL behave exactly as in v1.
7. THE Front_End SHALL accept `DIVIDE ... GIVING q [ROUNDED] REMAINDER r`, and THE Generated_Program SHALL compute the remainder from the exact quotient truncated to the decimal places of `q`, neither rounded nor cut to its integer digits, with operands read before any store and separate size errors for `q` and `r` (S3, S3b). IF `ROUNDED` follows `r`, THEN THE Front_End SHALL report it as unsupported, because GnuCOBOL ignores it (S3c).
8. IF an `EVALUATE` that ends with an empty `WHEN` closes a Size_Error_Phrase without its `END-` word directly before a `WHEN` or `END-EVALUATE`, THEN THE Front_End SHALL report it as unsupported (S1h). IF a `COMPUTE` with a Size_Error_Phrase has the exponent 0 and its base is not a literal, THEN THE Validator SHALL report it as unsupported (S1i).
9. A quotient SHALL have 38 decimals, plus those that the dividend has more than the divisor (S18). A product with the literal 0 SHALL be 0, whatever its first factor (S19). `ADD` with several addends SHALL sum them once for all receivers (S20). These three also apply without a Size_Error_Phrase, where v1 differed from GnuCOBOL.
10. WHERE a statement has a Size_Error_Phrase, THE Input_Generator SHALL produce inputs with zero divisors and with large and small operands. Inputs of programs without a Size_Error_Phrase SHALL not change.

### Requirement 8: Conditions

**User Story:** As a developer, I want abbreviated conditions accepted, so that `IF A = 1 OR 2` does not have to be rewritten.

#### Acceptance Criteria

1. THE Front_End SHALL accept abbreviated combined conditions with an omitted subject, or an omitted subject and operator, and SHALL expand them to full relations in the AST. A list of values in parentheses behind the operator (`A = (1 OR 2)`) SHALL be expanded too (S6g). IF an abbreviation refers across a parenthesis, or such a list contains anything but values joined by AND and OR (`A = (1 OR > 3)`) or follows `NOT <>`, THEN THE Front_End SHALL report it as unsupported (S6c, S6d, S6h).
2. THE Front_End SHALL treat `NOT` in an abbreviated condition as `cobc` does, as recorded in the Verified_Table.
3. THE Front_End SHALL accept `GREATER THAN OR EQUAL TO`, `LESS THAN OR EQUAL TO`, `<>` and `NEXT SENTENCE`.
4. IF a name in an abbreviated condition is a Condition_Name, THEN THE Front_End SHALL read it as a condition of its own. It and a sign condition SHALL NOT change what a later abbreviation refers to; with nothing else before it, the abbreviation SHALL be a ParseException (S6b, S6e, S6f).
5. IF `NOT` stands directly before a comparison that starts with `ZERO`, THEN THE Front_End SHALL report it as unsupported (S16).
6. IF two constants are compared and one of them has decimals, THEN THE Validator SHALL report it as unsupported (S22).

### Requirement 9: INITIALIZE and other statements

**User Story:** As a developer, I want small everyday statements supported, so that they do not block otherwise simple programs.

#### Acceptance Criteria

1. WHEN `INITIALIZE` names an elementary item, THE Generated_Program SHALL set it to zero or spaces; WHEN it names a group, THE Generated_Program SHALL do so for each elementary item in it that has a name, also inside a `FILLER` group; unnamed items and `FILLER` SHALL keep their value (S7b). Targets SHALL be initialized in order, also one that is named twice.
2. THE Front_End SHALL accept `INITIALIZE ... REPLACING NUMERIC|ALPHANUMERIC [DATA] BY value`, with one or both categories in any order and an optional `THEN` in front of `REPLACING` (S7h); only items of a named category SHALL change. The value SHALL be moved to each item by the rules of `MOVE`, and a value that is an item SHALL be read again for each of them (S7b). IF a `MOVE` of the value to one of the items is unsupported (S7c), a category is named twice (S7e), or `WITH FILLER`, `TO VALUE`, `TO DEFAULT` or another category is used (S7d), THEN it SHALL be reported as unsupported, and so SHALL `INITIALIZE` statements that set more than 20,000 items in one program.
3. THE Front_End SHALL accept `FILLER`, and entries without a name, any number of times; they cannot be referenced.
4. THE Front_End SHALL accept level numbers 02 to 49; items in one group SHALL have the same level number, otherwise THE Front_End SHALL throw a ParseException (S13c).
5. THE Front_End SHALL accept `EXIT` wherever a statement may stand and translate it to no code (S11f, S11j). `EXIT` directly in front of the next `WHEN`, where GnuCOBOL may run a wrong branch (S11i), and `EXIT PARAGRAPH`, `SECTION`, `PERFORM [CYCLE]` and `PROGRAM` SHALL be reported as unsupported, each by its own name.
6. THE Front_End SHALL accept `END PROGRAM name.` when the name matches `PROGRAM-ID`, with its upper and lower case (S11c), in quotes too, and without the period at the end of the source (S11b, S11h). It SHALL NOT end an open sentence (S11d). A second program, behind `END PROGRAM` or without it, SHALL be reported as unsupported, although GnuCOBOL runs the first one (S11e, S11g); anything else behind `END PROGRAM` SHALL be a ParseException.
7. THE Front_End SHALL accept the figurative constants `HIGH-VALUES`, `LOW-VALUES`, `QUOTES` and `ALL literal` in `MOVE`, `VALUE`, `DISPLAY` and alphanumeric conditions, with the behaviour in the Verified_Table, and `ALL` with a digit literal in `MOVE` to a numeric item and in `VALUE` of an unsigned integer item (S14). Comparing one of them with anything but a data item SHALL be reported as unsupported. IF `HIGH-VALUES`, `LOW-VALUES` or `QUOTES` is moved to a numeric item, THEN THE Validator SHALL report it as unsupported (S9b).

### Requirement 10: Verification still proves something

**User Story:** As a user, I want a passing verdict to mean that the new branches were really exercised.

#### Acceptance Criteria

1. THE program generator for tests SHALL produce every construct of Requirements 5 to 9.
2. THE differential property SHALL compare such programs with `cobc` and find no difference.
3. THE `JavaMutator` SHALL offer mutants of Condition_Name values, `WHEN` values and the choice of size-error branch. FOR programs with these constructs, the tests SHALL name every undetected mutant with the reason.
4. FOR the new bundled sample, every `WHEN` branch and both size-error branches SHALL be reached within 100 generated runs.
