# Implementation Plan: tables-and-strings

## Overview

Tables first, because strings and functions take subscripted operands. The task rules are those of `coverage-and-syntax/tasks.md`.

## Tasks

- [ ] 1. Write and record probes A1 to A7, R1 to R4, F1 and F2; correct this spec where they disagree
  - Decide `SEARCH ALL`, the function list and the `ACCEPT ... FROM` forms from the results
  - _Requirements: 1.1, 3.5, 6.4, 7.1_

- [ ] 2. References
  - [ ] 2.1 Replace `Identifier` by `DataRef` in statements and expressions, with no new syntax
    - _Requirements: 2.3_
  - [ ] 2.2 Parse and print subscripts and Reference_Modification
    - _Requirements: 2.3, 4.1_

- [ ] 3. Tables
  - [ ] 3.1 `OCCURS`: parser, validator, layout
    - _Requirements: 2.1, 2.4_
  - [ ] 3.2 `CobolTable` and the array form, with Property 2
    - _Requirements: 2.5–2.7_
  - [ ] 3.3 Byte form, with Property 1
    - _Requirements: 2.7_
  - [ ] 3.4 `DEPENDING ON`
    - _Requirements: 2.2_
  - [ ] 3.5 Indexes, `SET`, and `PERFORM VARYING ... AFTER`
    - _Requirements: 3.1, 3.2_
  - [ ] 3.6 `SEARCH` and `SEARCH ALL`, with Property 4
    - _Requirements: 3.3–3.5_

- [ ] 4. Text
  - [ ] 4.1 Reference_Modification for reading and storing
    - _Requirements: 4.1–4.3_
  - [ ] 4.2 `STRING`
    - _Requirements: 5.1, 5.2, 5.5_
  - [ ] 4.3 `UNSTRING`
    - _Requirements: 5.3, 5.5_
  - [ ] 4.4 `INSPECT`
    - _Requirements: 5.4, 5.5_
  - [ ] 4.5 Property 3
    - _Requirements: 5.1–5.5_

- [ ] 5. Functions
  - [ ] 5.1 Function table, parsing, validation and `LENGTH OF`
    - _Requirements: 6.1–6.3_
  - [ ] 5.2 `CobolFunctions`, tested against probe F1
    - _Requirements: 6.4_

- [ ] 6. Dates
  - [ ] 6.1 Allowlisted child environment
    - _Requirements: 7.2_
  - [ ] 6.2 `CobolClock`, the new frame field and the clock in `TestInput`, with Property 5
    - _Requirements: 7.2, 7.3, 7.5_
  - [ ] 6.3 `ACCEPT ... FROM` and the clock in the report and UI
    - _Requirements: 7.1, 7.4, 7.6_

- [ ] 7. Verification
  - [ ] 7.1 Boundary inputs for subscripts and delimiters
    - _Requirements: 8.1, 8.2_
  - [ ] 7.2 Program generator, mutants (subscript off by one, `ALL` to `LEADING`) and Property 6; check the time limits
    - _Requirements: 8.3, 8.4_

- [ ] 8. Samples `grade-book` (table and `SEARCH`) and `name-parser` (`UNSTRING`, `INSPECT`), and the definition of done from `docs/ROADMAP.md`
