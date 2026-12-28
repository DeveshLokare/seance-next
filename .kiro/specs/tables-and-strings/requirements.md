# Requirements Document

## Introduction

Milestone 3 of `docs/ROADMAP.md`: tables (`OCCURS`), reference modification, the string statements, and the intrinsic functions that batch programs use most.

Out of scope: `CORRESPONDING`, floating-point functions, national data, functions not listed here.

## Glossary

- **Byte_Record**, **Checked_Build**, **Data_Abort**, **Storage_Planner**: as in `byte-storage`.
- **Table**: An item with an `OCCURS` clause.
- **Occurrence**: One element of a Table.
- **Index_Name**: A name from `INDEXED BY`.
- **Reference_Modification**: `item(start:length)` or `item(start:)`.
- **Fixed_Clock**: The date and time that a verification run gives to both programs.

## Requirements

### Requirement 1: Ground truth

**User Story:** As a developer, I want table and string rules confirmed by GnuCOBOL before I write code.

#### Acceptance Criteria

1. THE Probes listed in the design SHALL be recorded in the Dev_Image before dependent code is written.

### Requirement 2: Tables

**User Story:** As a developer, I want tables translated, so that programs that hold lists of data work.

#### Acceptance Criteria

1. THE Front_End SHALL accept `OCCURS n [TIMES]` on elementary items and groups at levels 02 to 49, nested up to 7 levels.
2. THE Front_End SHALL accept `OCCURS m TO n DEPENDING ON item`; the size of the containing group SHALL follow the item's current value wherever GnuCOBOL's does.
3. THE Front_End SHALL accept subscripts that are integer literals, items, `item + n`, `item - n` and Index_Names, one per `OCCURS` level.
4. IF the number of subscripts is wrong, or a literal subscript is out of range, THEN THE Validator SHALL throw a ParseException, unless `cobc` accepts the program.
5. WHEN a subscript is out of range at run time, THE Generated_Program SHALL end with a Data_Abort before the statement has any effect, as the Checked_Build does.
6. WHEN an item in a Table has a VALUE, every Occurrence SHALL start with it.
7. THE Storage_Planner SHALL use Byte_Records for Records with a Table only when `byte-storage` rules, a group Occurrence used as an operand, or `DEPENDING ON` require it.

### Requirement 3: Indexes and SEARCH

**User Story:** As a developer, I want indexes and table searches translated, so that lookups work.

#### Acceptance Criteria

1. THE Front_End SHALL accept `INDEXED BY`, `USAGE INDEX`, and `SET index TO value`, `UP BY` and `DOWN BY`.
2. THE Front_End SHALL accept `PERFORM VARYING` over an Index_Name and the `AFTER` phrase of `PERFORM VARYING`.
3. WHEN `SEARCH` runs, THE Generated_Program SHALL start at the current index, test the `WHEN` conditions in order for each Occurrence, and run `AT END` when the table is exhausted.
4. WHEN `SEARCH ALL` runs on a table sorted by its key, THE Generated_Program SHALL find a matching Occurrence.
5. IF the table is not sorted, or several Occurrences match, the result of `SEARCH ALL` is undefined in COBOL; THE Generated_Program SHALL use the same binary search as GnuCOBOL where the Probes show a simple rule, and otherwise THE README SHALL name the limit.

### Requirement 4: Reference modification

**User Story:** As a developer, I want substrings supported wherever COBOL allows them.

#### Acceptance Criteria

1. THE Front_End SHALL accept Reference_Modification on alphanumeric, group and numeric DISPLAY items, on subscripted items and on function results, with arithmetic expressions as start and length.
2. THE Generated_Program SHALL support it for reading and for storing.
3. WHEN start or length is out of range, THE Generated_Program SHALL do what the Checked_Build does, including for length zero.

### Requirement 5: STRING, UNSTRING and INSPECT

**User Story:** As a developer, I want the string statements translated, so that text handling works.

#### Acceptance Criteria

1. THE Front_End SHALL accept `STRING` with `DELIMITED BY SIZE|value`, `INTO`, `WITH POINTER`, `ON OVERFLOW` and `NOT ON OVERFLOW`.
2. WHEN `STRING` stores less than the target's length, THE rest of the target SHALL keep its content.
3. THE Front_End SHALL accept `UNSTRING` with `DELIMITED BY [ALL] value OR ...`, `DELIMITER IN`, `COUNT IN`, `WITH POINTER`, `TALLYING IN` and the overflow phrases.
4. THE Front_End SHALL accept `INSPECT` with `TALLYING`, `REPLACING` and `CONVERTING`, with `ALL`, `LEADING`, `FIRST`, `CHARACTERS` and `BEFORE|AFTER INITIAL`.
5. THE Generated_Program SHALL give the pointer, count and tally items the values that GnuCOBOL gives them.

### Requirement 6: Intrinsic functions

**User Story:** As a developer, I want common functions supported.

#### Acceptance Criteria

1. THE Front_End SHALL accept these functions wherever `cobc` does: `LENGTH`, `UPPER-CASE`, `LOWER-CASE`, `TRIM`, `REVERSE`, `NUMVAL`, `NUMVAL-C`, `MOD`, `REM`, `INTEGER`, `INTEGER-PART`, `ABS`, `MAX`, `MIN`, `SUM`, `ORD`, `CHAR`, `CURRENT-DATE`, `INTEGER-OF-DATE`, `DATE-OF-INTEGER`, `DAY-OF-INTEGER` and `INTEGER-OF-DAY`.
2. THE Front_End SHALL accept `LENGTH OF item`.
3. IF another function is used, THEN THE error SHALL name it.
4. THE Generated_Program SHALL match GnuCOBOL for the value and for the DISPLAY form of a function result.

### Requirement 7: Dates and repeatable runs

**User Story:** As a user, I want programs that read the date to verify reliably, so that a run at midnight does not fail.

#### Acceptance Criteria

1. THE Front_End SHALL accept `ACCEPT item FROM DATE [YYYYMMDD]`, `DAY [YYYYDDD]`, `DAY-OF-WEEK` and `TIME`.
2. THE Verifier SHALL derive one Fixed_Clock per run from the seed and give it to both programs.
3. THE Fixed_Clock values SHALL include month ends, leap days and year ends.
4. THE report SHALL show the Fixed_Clock of a failing run when the program reads the date.
5. A program run by the user outside the Verifier SHALL use the real clock.
6. IF a form of `ACCEPT ... FROM` other than those in criterion 1 is used, including `ENVIRONMENT` and `COMMAND-LINE`, THEN THE Front_End SHALL report it as unsupported.

### Requirement 8: Verification

**User Story:** As a user, I want table and text programs tested on inputs that reach their edges.

#### Acceptance Criteria

1. THE Input_Generator SHALL give boundary values (0, 1, n, n + 1) to `ACCEPT` targets used as subscripts, in `DEPENDING ON`, or in Reference_Modification.
2. THE Input_Generator SHALL place literals from `UNSTRING` delimiters and `INSPECT` operands inside generated text.
3. THE differential property SHALL cover every construct of this spec and find no difference.
4. A verification of a program whose loops fill a table SHALL still meet the per-run time limit for the bundled samples.
