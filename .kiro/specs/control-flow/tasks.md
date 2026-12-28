# Implementation Plan: control-flow

## Overview

Syntax and structured programs first, then the dispatcher. The task rules are those of `coverage-and-syntax/tasks.md`.

## Tasks

- [ ] 1. Write and record probes C1 to C9; correct this spec where they disagree
  - **Stop and ask the user** about any result without a simple rule
  - _Requirements: 1.1, 1.2_

- [ ] 2. Front end
  - [ ] 2.1 Sections in the AST, symbol table, printer and explanation request
    - _Requirements: 2.1, 2.3, 2.4_
  - [ ] 2.2 `THRU`, `TEST AFTER` and plain inline `PERFORM`
    - _Requirements: 3.1–3.4_
  - [ ] 2.3 `GO TO`, `DEPENDING ON` and the `EXIT` forms
    - _Requirements: 4.1, 5.1, 5.3, 5.4_

- [ ] 3. `FlowAnalyzer`: graph, recursion check, classes of `GO TO`, with Property 3
  - _Requirements: 3.5, 6.2_

- [ ] 4. Structured form
  - [ ] 4.1 Section and range methods, `TEST AFTER`
    - _Requirements: 2.2, 3.1–3.3, 6.1, 6.5_
  - [ ] 4.2 `EXIT` forms and exit jumps
    - _Requirements: 5.1, 5.2, 6.2_

- [ ] 5. Dispatched form
  - [ ] 5.1 `CobolFlow` in the runtime, with Property 2
    - _Requirements: 4.2–4.4_
  - [ ] 5.2 Emission, including `DEPENDING ON`, code after a jump and split methods
    - _Requirements: 4.1, 4.5, 4.6, 6.3_
  - [ ] 5.3 Warning in the result, API and UI
    - _Requirements: 6.4_
  - [ ] 5.4 Test switch that forces the dispatcher; Property 1
    - _Requirements: 6.1, 6.2_

- [ ] 6. Verification
  - [ ] 6.1 Repeatable `ACCEPT` statements from the flow graph
    - _Requirements: 7.3_
  - [ ] 6.2 Program generator with a step counter, mutants and Property 4
    - _Requirements: 7.1, 7.2, 7.4_

- [ ] 7. Sample `atm-session` (sections, `PERFORM THRU` with an exit paragraph, one real `GO TO`) and the definition of done from `docs/ROADMAP.md`
