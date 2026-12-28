# Implementation Plan: byte-storage

## Overview

Two preparations with no visible change (the Checked_Build and identity-based names), then the runtime, the planner, and the constructs on top. The task rules are those of `coverage-and-syntax/tasks.md`.

## Tasks

- [ ] 1. Ground truth
  - [ ] 1.1 Run every existing probe and sample with and without `-debug` in the Dev_Image
    - **Stop and ask the user** if any output differs
    - _Requirements: 1.3_
  - [ ] 1.2 Write and record probes B1 to B15; correct this spec where they disagree
    - _Requirements: 1.1, 9.3, 9.4, 10.2–10.4, 11.2–11.5_
  - [ ] 1.3 Compile the reference with `-debug`; check the per-run timings against the performance test
    - _Requirements: 1.2_

- [ ] 2. Names by identity
  - [ ] 2.1 Resolve references to `DataItem` identity in the Validator, emitter and schema, with no new syntax and unchanged golden files
    - _Requirements: 7.2_
  - [ ] 2.2 Qualified references, duplicate names, Java names and API name map
    - _Requirements: 7.2–7.4_

- [ ] 3. Runtime
  - [ ] 3.1 `NumericItem` and `TextItem`; the two v1 classes implement them
    - _Requirements: 2.3_
  - [ ] 3.2 `CobolRecord`, `ZonedField`, `TextField`, with Property 2
    - _Requirements: 3.1_
  - [ ] 3.3 `PackedField` and `BinaryField`, with Property 2
    - _Requirements: 3.2–3.4_
  - [ ] 3.4 `DataAbort`, and the exit status through `main` and `BatchHarness`
    - _Requirements: 1.4_
  - [ ] 3.5 `EditMask` and `EditedField`, with Property 4
    - _Requirements: 6.1, 6.2, 6.4_

- [ ] 4. Front end
  - [ ] 4.1 `USAGE`, `SIGN`, `SYNC` and `JUSTIFIED` clauses, on items and groups
    - _Requirements: 3.2–3.6_
  - [ ] 4.2 `REDEFINES`
    - _Requirements: 5.1, 5.3_
  - [ ] 4.3 Edited PICs
    - _Requirements: 6.1, 6.5_
  - [ ] 4.4 Groups as operands, the MOVE matrix, mixed comparisons and class conditions
    - _Requirements: 4.1, 4.4, 7.1, 7.5, 7.6_

- [ ] 5. Storage and emission
  - [ ] 5.1 `StoragePlanner` and offsets, with Property 3
    - _Requirements: 2.1, 2.2, 3.3, 3.5_
  - [ ] 5.2 Emit Byte_Records and their initial bytes
    - _Requirements: 3.7, 5.2_
  - [ ] 5.3 Emit group operations, moves, edited receivers and class conditions
    - _Requirements: 4.2, 4.3, 6.3, 7.1, 7.5_
  - [ ] 5.4 Test switch that forces bytes everywhere; Properties 1 and 5
    - _Requirements: 2.4, 5.2_

- [ ] 6. Verification
  - [ ] 6.1 Input rules for the new ACCEPT targets
    - _Requirements: 8.1_
  - [ ] 6.2 Data_Abort count and note in the report, API and UI; the verdict rule for all-aborted
    - _Requirements: 1.5, 1.6_
  - [ ] 6.3 Program generator, mutants and Property 6
    - _Requirements: 8.2, 8.3_

- [ ] 7. Powers with a variable exponent
  - Needs only task 1, so it can be built at any point of this milestone
  - [ ] 7.1 `CobolMath.power` for whole exponents of either sign, with Property 7
    - **Stop and ask the user** if B13 shows results that cannot be reproduced
    - _Requirements: 9.3–9.5_
  - [ ] 7.2 Validator, emitter, size-error flag for `0 ** 0`, inputs, program generator and mutants
    - _Requirements: 9.1, 9.2, 9.4, 9.6, 9.7_

- [ ] 8. Several receiving fields
  - Needs only task 1, so it can be built at any point of this milestone
  - [ ] 8.1 AST, parser, `CobolPrinter` and Validator for lists of receivers in every arithmetic verb, and `ADD ... TO ... GIVING`
    - _Requirements: 11.1, 11.6_
  - [ ] 8.2 Emitter, with unchanged Java for one receiver; program generator, mutants and Property 8
    - _Requirements: 11.2–11.5, 11.7, 11.8_

- [ ] 9. Alphabetic and mixed pictures
  - Needs task 1; `IS ALPHABETIC` comes with task 4.4 and edited pictures with 4.3
  - [ ] 9.1 `PicParser`, category, Validator rules for MOVE, and `INITIALIZE REPLACING ALPHABETIC`
    - _Requirements: 10.1, 10.3, 10.4_
  - [ ] 9.2 Emitter, inputs, program generator
    - _Requirements: 10.2, 10.5_

- [ ] 10. Sample `invoice-line` (packed amounts, edited output, a redefined date) and the definition of done from `docs/ROADMAP.md`
