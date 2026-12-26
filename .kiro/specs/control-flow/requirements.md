# Requirements Document

## Introduction

Milestone 4 of `docs/ROADMAP.md`: sections, `PERFORM ... THRU`, `GO TO` and `EXIT`. Java has no `GO TO`, so programs that need it get a small dispatcher; all others keep one plain method per paragraph.

This spec does not depend on milestones 2 and 3.

Out of scope: `ALTER`, declaratives, segmentation, recursive `PERFORM`.

## Glossary

- **Procedure**: A paragraph or a section.
- **Performed_Range**: The paragraphs from the first to the last Procedure of a `PERFORM`.
- **Structured_Program**: A program that can be translated without a dispatcher.
- **Dispatched_Program**: A program translated with a dispatcher.

## Requirements

### Requirement 1: Ground truth

**User Story:** As a developer, I want the odd corners of COBOL control flow confirmed by GnuCOBOL before I translate them.

#### Acceptance Criteria

1. THE Probes listed in the design SHALL be recorded in the Dev_Image before dependent code is written.
2. IF a Probe shows behaviour that no simple rule describes, THEN THE developer SHALL stop and raise it with the user.

### Requirement 2: Sections

**User Story:** As a developer, I want sections supported, so that programs organised by section translate.

#### Acceptance Criteria

1. THE Front_End SHALL accept `name SECTION.` in the PROCEDURE DIVISION, with or without paragraphs, and statements before its first paragraph.
2. WHEN a section is performed, THE Generated_Program SHALL run all its paragraphs in order.
3. THE Front_End SHALL allow the same paragraph name in different sections and SHALL accept `paragraph OF|IN section`.
4. WHEN an unqualified paragraph name is ambiguous, THE Front_End SHALL prefer the current section, and otherwise throw a ParseException.

### Requirement 3: PERFORM

**User Story:** As a developer, I want every `PERFORM` form supported.

#### Acceptance Criteria

1. THE Front_End SHALL accept `PERFORM a THRU|THROUGH b` with every option of `PERFORM a`.
2. THE Front_End SHALL accept `WITH TEST AFTER`, and THE Generated_Program SHALL then run the body before the first test.
3. THE Front_End SHALL accept an inline `PERFORM ... END-PERFORM` without an option, which runs once.
4. IF the last Procedure of a range comes before the first, THEN THE Validator SHALL do what `cobc` does (**VERIFY**).
5. IF a Performed_Range can perform itself, directly or through other Procedures, taking `GO TO` and fall-through into account, THEN THE Validator SHALL report recursive PERFORM as unsupported.

### Requirement 4: GO TO

**User Story:** As a developer with old code, I want `GO TO` translated exactly, so that I do not have to restructure the program first.

#### Acceptance Criteria

1. THE Front_End SHALL accept `GO TO procedure` and `GO TO p1 p2 ... DEPENDING ON item`.
2. WHEN `GO TO` runs, THE Generated_Program SHALL continue at the start of the named Procedure and fall through from there.
3. WHEN `GO TO` leaves a Performed_Range, THE Generated_Program SHALL keep running until control reaches the end of the range's last paragraph, and only then return to the `PERFORM`.
4. WHEN control passes the end of the last paragraph of the program, THE Generated_Program SHALL end, whatever ranges are active.
5. WHEN the value of `DEPENDING ON` is not between 1 and the number of targets, THE Generated_Program SHALL continue with the next statement.
6. THE Front_End SHALL accept statements after a `GO TO` in the same sentence, and THE generated Java SHALL compile.

### Requirement 5: EXIT

**User Story:** As a developer, I want the `EXIT` forms supported.

#### Acceptance Criteria

1. THE Front_End SHALL accept `EXIT PARAGRAPH`, `EXIT SECTION`, `EXIT PERFORM` and `EXIT PERFORM CYCLE`.
2. THE Generated_Program SHALL leave the innermost inline `PERFORM` for `EXIT PERFORM` and start its next pass for `CYCLE`.
3. IF `EXIT PERFORM` is outside an inline `PERFORM`, THEN THE Validator SHALL throw a ParseException.
4. `EXIT PROGRAM` SHALL do nothing in a main program.

### Requirement 6: Readable Java

**User Story:** As a reader, I want a dispatcher only where `GO TO` forces one.

#### Acceptance Criteria

1. WHEN a program has no `GO TO`, THE Java_Emitter SHALL emit a Structured_Program.
2. WHEN every `GO TO` in a program only jumps to the last paragraph of each Performed_Range that contains it, and that paragraph consists only of `EXIT`, THE Java_Emitter SHALL emit a Structured_Program that uses `return`.
3. OTHERWISE THE Java_Emitter SHALL emit a Dispatched_Program that still has one method per paragraph, with symbolic names for the paragraph numbers.
4. THE Translation_Result SHALL warn when a dispatcher was needed and list the lines of the `GO TO` statements responsible.
5. THE golden files of the v1 samples SHALL NOT change.

### Requirement 7: Verification

**User Story:** As a user, I want jumps tested as hard as arithmetic.

#### Acceptance Criteria

1. THE program generator SHALL produce sections, ranges, `GO TO` and `EXIT` in programs that always end.
2. THE differential property SHALL find no difference, for both Structured_Programs and Dispatched_Programs.
3. THE Input_Generator's estimate of repeatable `ACCEPT` statements SHALL take backward `GO TO` into account.
4. THE `JavaMutator` SHALL offer mutants of a `GO TO` target and of a range end.
