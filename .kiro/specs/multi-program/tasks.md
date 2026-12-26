# Implementation Plan: multi-program

## Overview

Safety first: no task that lets a `CALL` reach `cobc` may be merged before task 2 is complete. The task rules are those of `coverage-and-syntax/tasks.md`.

## Tasks

- [ ] 1. Write and record probes P1 to P8; correct this spec where they disagree
  - _Requirements: 1.1_

- [ ] 2. Call safety
  - [ ] 2.1 `ProgramSet`, the choice of the Main_Program, and validation of all programs
    - _Requirements: 2.6, 6.4, 6.5_
  - [ ] 2.2 Parse `CALL` and `CANCEL`; `CallAnalyzer` with the closed Call_Set and Reserved_Names
    - _Requirements: 2.1–2.4, 3.2, 3.7_
  - [ ] 2.3 Environment allowlist and forbidden library file names
    - _Requirements: 2.5_
  - [ ] 2.4 Property 1, and API tests with the logging `cobc` stand-in for `SYSTEM`, `CBL_*`, `C$*`, computed names and shadowed names
    - _Requirements: 2.1–2.5_

- [ ] 3. RETURN-CODE and exit status
  - [ ] 3.1 Exit status in outcomes, frames, comparison, report and UI
    - _Requirements: 4.4, 4.5_
  - [ ] 3.2 The `RETURN-CODE` register and the exit of `main`
    - _Requirements: 4.1, 4.3_

- [ ] 4. Subprograms
  - [ ] 4.1 `LINKAGE SECTION` and `USING`: parser, validator, printer
    - _Requirements: 3.1, 3.6_
  - [ ] 4.2 `CobolProgram`, `CobolRun` and unbound records, with Property 2
    - _Requirements: 3.3–3.5, 4.2_
  - [ ] 4.3 Emit `CALL`, `CANCEL`, `GOBACK` and the exception phrases
    - _Requirements: 3.2–3.5, 3.8_
  - [ ] 4.4 Several classes: names, compilation, API, UI tabs and zip
    - _Requirements: 5.1–5.5_

- [ ] 5. Verification
  - [ ] 5.1 Compile the set into one executable; schema over all reachable programs
    - _Requirements: 6.1, 6.2_
  - [ ] 5.2 Generator for source sets, mutants (by reference to by content, dropped `CANCEL`), Properties 3 and 4
    - _Requirements: 6.3_

- [ ] 6. Security review before deployment
  - Attack the production image with shell calls, system routines, computed names and planted libraries; in a local test build, repeat with the first layer switched off to see what the other two stop. Record the results in `docs/DEPLOY.md`
  - _Requirements: 2.1–2.6_

- [ ] 7. Sample `loan-batch` (main program, rate Subprogram and shared copybook) and the definition of done from `docs/ROADMAP.md`
