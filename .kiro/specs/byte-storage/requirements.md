# Requirements Document

## Introduction

Milestone 2 of `docs/ROADMAP.md`. In v1 every elementary item is its own Java object, so nothing can look at the bytes of a record. This spec adds byte-backed storage for the records that need it, and the constructs that depend on it: groups as operands, `REDEFINES`, binary and packed usages, edited pictures, qualified names and class conditions. It also adds powers with a variable exponent, which need no bytes but occur in the usual loan and savings formulas. Two small gaps of milestone 1 that the NIST suite showed are closed here too: alphabetic pictures (`PIC A`) and arithmetic with several receiving fields. Tables, files and `CALL` build on it.

Programs that do not need bytes keep today's Java.

Out of scope: `OCCURS`, reference modification, file records, `COMP-1`/`COMP-2`, `RENAMES`, more than 18 digits, fractional exponents.

## Glossary

- **Record**: A level 01 or 77 item with everything under it.
- **Plain_Record**: A Record whose items are `CobolNumeric` and `CobolAlphanumeric` objects, as in v1.
- **Byte_Record**: A Record whose items are views on one shared byte array.
- **Storage_Planner**: The component that decides which Records are Byte_Records.
- **Checked_Build**: The reference program compiled with `cobc -x -debug`, which stops with a non-zero status on invalid data instead of continuing with undefined results.
- **Data_Abort**: The end of a program with a non-zero status because a run-time check failed.
- **Edited_Item**: An item whose PIC has editing symbols.
- **Alphabetic_Item**: An item whose PIC consists of `A` only.

## Requirements

### Requirement 1: Ground truth and the Checked_Build

**User Story:** As a user, I want programs with undefined behaviour reported honestly, so that a verdict never depends on what happened to be in memory.

#### Acceptance Criteria

1. THE Probes listed in the design SHALL be recorded in the Dev_Image before dependent code is written.
2. THE Cobc_Runner SHALL compile the original with `cobc -x -debug`.
3. BEFORE criterion 2 is adopted, every existing Probe SHALL give the same output with and without `-debug`; IF one differs, THEN THE developer SHALL stop and raise it with the user.
4. WHEN arithmetic or a numeric comparison reads an item that holds non-numeric data, THE Generated_Program SHALL end with a Data_Abort in the cases where the Checked_Build does.
5. WHEN both sides end with a Data_Abort and equal output, THE run SHALL count as MATCHED under the existing comparison rules, and THE report SHALL state how many runs ended that way.
6. IF every run ends with a Data_Abort, THEN THE verdict SHALL NOT be PASSED.

### Requirement 2: Choosing the storage

**User Story:** As a reader of the generated Java, I want simple programs to stay simple, so that byte handling appears only where the COBOL relies on it.

#### Acceptance Criteria

1. THE Storage_Planner SHALL make a Record a Byte_Record if and only if a group in it is used as an operand, it contains or is the object of a `REDEFINES`, or a later milestone's rule requires it.
2. THE Storage_Planner SHALL keep every other Record a Plain_Record, including those with `COMP` and `COMP-3` items.
3. THE golden files of the six v1 samples SHALL NOT change.
4. FOR any program that allows both, forcing every Record to be a Byte_Record SHALL NOT change the program's output.

### Requirement 3: Byte layout

**User Story:** As a developer, I want each item stored in the bytes GnuCOBOL uses, so that group moves and redefinitions give the same result.

#### Acceptance Criteria

1. THE Runtime SHALL store DISPLAY digits as ASCII digits; in a negative signed item the last digit SHALL be stored as its character plus 0x40.
2. THE Runtime SHALL store `COMP-3`/`PACKED-DECIMAL` as packed decimal with sign nibble `C`, `D` or `F`, as recorded in the Verified_Table.
3. THE Runtime SHALL store `COMP`/`BINARY`/`COMP-4` big-endian and `COMP-5` in native little-endian order, in 1, 2, 4 or 8 bytes by digit count.
4. WHEN a value is stored in a `COMP` item, THE Runtime SHALL drop high-order decimal digits by PIC; WHEN it is stored in a `COMP-5` item, THE Runtime SHALL keep every value that fits the bytes and wrap as recorded in the Verified_Table.
5. THE Front_End SHALL accept `SIGN IS LEADING|TRAILING [SEPARATE]`, `SYNCHRONIZED` and `JUSTIFIED RIGHT`, with the layout and store rules in the Verified_Table.
6. A usage given on a group SHALL apply to the items in it.
7. THE initial bytes of a Byte_Record SHALL follow the VALUE clauses, including a VALUE on a group.

### Requirement 4: Groups as operands

**User Story:** As a developer, I want group items usable in statements, so that record moves and resets translate.

#### Acceptance Criteria

1. THE Front_End SHALL accept group items in `MOVE`, `DISPLAY`, `ACCEPT`, `INITIALIZE` and alphanumeric conditions.
2. WHEN a group is the source or the target of a `MOVE`, THE Generated_Program SHALL copy bytes as an alphanumeric move, without converting elementary items.
3. WHEN a group is displayed or compared, THE Generated_Program SHALL use its raw bytes.
4. IF a group is used in arithmetic, THEN THE Validator SHALL throw a ParseException.

### Requirement 5: REDEFINES

**User Story:** As a developer, I want redefined records to share storage, so that programs that view data in two ways work.

#### Acceptance Criteria

1. THE Front_End SHALL accept `REDEFINES` at level 01 and below, on elementary items and groups, including several redefinitions of one item.
2. WHEN an item is stored, every item that shares its bytes SHALL see the change.
3. IF the redefined item is not the preceding item of the same level (ignoring other redefinitions of it), or a size rule of `cobc` is broken, THEN THE Validator SHALL throw a ParseException.

### Requirement 6: Edited pictures

**User Story:** As a developer, I want edited pictures supported, so that reports print the same amounts and dates.

#### Acceptance Criteria

1. THE Front_End SHALL accept numeric edited pictures with `Z * $ + - , . B 0 / CR DB`, floating insertion, and `BLANK WHEN ZERO`, and alphanumeric edited pictures with `B 0 /`.
2. WHEN a numeric value is moved to an Edited_Item, THE Runtime SHALL produce exactly the characters that GnuCOBOL produces.
3. WHEN an Edited_Item is an arithmetic `GIVING` or `COMPUTE` receiver, THE Generated_Program SHALL edit the stored result, with size errors decided by the digit positions.
4. WHEN an Edited_Item is moved to a numeric item, THE Runtime SHALL de-edit it as recorded in the Verified_Table.
5. IF an Edited_Item is used as an arithmetic operand, THEN THE Validator SHALL throw a ParseException.

### Requirement 7: Moves, names and class conditions

**User Story:** As a developer, I want the remaining moves and name forms accepted, so that ordinary record handling needs no rewriting.

#### Acceptance Criteria

1. THE Generated_Program SHALL support `MOVE` between every pair of categories that `cobc` accepts, with the results in the Verified_Table, including alphanumeric to numeric.
2. THE Front_End SHALL accept `name OF|IN group ...`, and SHALL allow the same name in different groups.
3. IF a reference matches no item or more than one, THEN THE Validator SHALL throw a ParseException that lists the candidates.
4. THE Name_Mapper SHALL give items with the same COBOL name different Java names, using the shortest qualifier that separates them.
5. THE Front_End SHALL accept `IS [NOT] NUMERIC`, `ALPHABETIC`, `ALPHABETIC-UPPER` and `ALPHABETIC-LOWER`.
6. THE Front_End SHALL accept comparisons between numeric and alphanumeric items where `cobc` does.

### Requirement 8: Verification

**User Story:** As a user, I want storage behaviour tested with the same rigour as arithmetic.

#### Acceptance Criteria

1. THE Input_Generator SHALL produce lines for `ACCEPT` into groups, `COMP`, `COMP-3` and Edited_Items by the rules in the Verified_Table.
2. THE program generator SHALL produce groups, redefinitions, all supported usages and edited pictures, and THE differential property SHALL find no difference.
3. THE `JavaMutator` SHALL offer mutants of field offsets, usages and edit pictures.

### Requirement 9: Powers with a variable exponent

**User Story:** As a developer, I want `(1 + RATE) ** MONTHS` translated, so that loan and savings calculations work.

#### Acceptance Criteria

1. THE Front_End SHALL accept as the right operand of `**` a numeric item without decimals, an integer literal with or without a minus sign, and an expression of such operands with `+`, `-` and `*`. This replaces the rule of `cobol-parser` that allows only non-negative integer literals.
2. IF the exponent can have decimals (an item with decimals, a literal such as `0.5`, a division, or a power), THEN THE Front_End SHALL report it as unsupported, because GnuCOBOL computes such powers approximately.
3. THE Runtime SHALL compute a power with a positive or negative whole exponent to the digits that GnuCOBOL gives, including where GnuCOBOL shortens intermediate results, as recorded in the Verified_Table.
4. WHEN base and exponent are both zero, or the base is zero and the exponent negative, THE Generated_Program SHALL store the value and choose the size-error branch as recorded in the Verified_Table. The two can disagree: `0 ** 0` stores 1 and still runs the ON SIZE ERROR branch.
5. IF a power would need more digits or time than a limit set from the Probes, THEN THE Generated_Program SHALL raise a size error only where GnuCOBOL does; a case in which GnuCOBOL gives a result that the Runtime cannot SHALL be rejected or documented, never silently different.
6. THE Input_Generator SHALL give items used in an exponent small values, zero and, when signed, negative values.
7. THE program generator and `JavaMutator` SHALL cover variable exponents, and constant folding of literal powers SHALL stay as it is.

### Requirement 10: Alphabetic and mixed pictures

**User Story:** As a developer, I want `PIC A(20)` accepted, so that programs that declare names as alphabetic translate.

#### Acceptance Criteria

1. THE Front_End SHALL accept pictures made only of `A` (an Alphabetic_Item), and pictures that mix `A`, `X` and `9`, which are alphanumeric with one character per symbol.
2. THE Generated_Program SHALL store, display and compare an Alphabetic_Item as an alphanumeric item of the same length. `cobc` does not check the characters: `1-c` can be moved or accepted into it.
3. IF a numeric item, a numeric literal or `ZERO` is moved to an Alphabetic_Item, or an Alphabetic_Item to a numeric item, THEN THE Validator SHALL throw a ParseException, as `cobc` does.
4. `INITIALIZE` SHALL set an Alphabetic_Item to spaces; with `REPLACING`, only the category `ALPHABETIC` SHALL change it, and THE Front_End SHALL accept that category.
5. THE Input_Generator SHALL give Alphabetic_Items the inputs of alphanumeric items, including characters that are not letters, so that both branches of `IS ALPHABETIC` are reached.

### Requirement 11: Several receiving fields

**User Story:** As a developer, I want `ADD 1 N GIVING A B` and `COMPUTE A B = ...` accepted, so that every arithmetic statement takes a list of receivers, as `ADD ... TO` already does.

#### Acceptance Criteria

1. THE Front_End SHALL accept one or more receiving fields, each with its own `ROUNDED`, in `ADD ... GIVING`, `ADD ... TO ... GIVING`, `SUBTRACT ... FROM`, `SUBTRACT ... GIVING`, `MULTIPLY ... BY`, `MULTIPLY ... GIVING`, `DIVIDE ... INTO`, `DIVIDE ... GIVING` and `COMPUTE`.
2. WITH `GIVING` and in `COMPUTE`, THE Generated_Program SHALL compute the result once and store it in each receiver in source order, so that a receiver that is also an operand does not change the later ones.
3. WITHOUT `GIVING`, `MULTIPLY`, `DIVIDE` and `SUBTRACT` with a single operand SHALL read that operand again for each receiver; `SUBTRACT` with several operands SHALL add them up once. This is the rule that `ADD ... TO` follows (probe S20).
4. WHEN the result does not fit one receiver, only that receiver SHALL keep its value; the others SHALL be stored, and the ON SIZE ERROR branch SHALL run once after all of them. The NOT branch SHALL run only if every receiver was stored.
5. WHEN `DIVIDE` or `COMPUTE` divides by zero, every receiver SHALL keep its value.
6. IF `REMAINDER` is used with several quotients, THEN THE Front_End SHALL throw a ParseException, as `cobc` does.
7. THE Java of statements with one receiver SHALL NOT change.
8. THE program generator SHALL produce lists of receivers, including receivers that are operands and repeated receivers, and THE `JavaMutator` SHALL offer its existing arithmetic and size-error mutants in them.
