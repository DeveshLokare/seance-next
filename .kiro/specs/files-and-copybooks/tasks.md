# Implementation Plan: files-and-copybooks

## Overview

Four stages. After each one the project can be released. The task rules are those of `coverage-and-syntax/tasks.md`.

## Tasks

### Stage A: copybooks

- [ ] 1. Ground truth
  - [ ] 1.1 Give the probe scripts and `ProbeCobcTest` input files, expected output files and copybooks
    - _Requirements: 1.2_
  - [ ] 1.2 Write and record all probes; correct this spec where they disagree
    - **Stop and ask the user** if X3 shows no indexed file support
    - _Requirements: 1.1, 5.6, 7.3, 8.5_

- [ ] 2. COPY
  - [ ] 2.1 `SourceSet`, positions with file names, and optional `file` in errors
    - _Requirements: 2.6_
  - [ ] 2.2 `CopyExpander` with `REPLACING`, limits and cycle check, with Property 1
    - _Requirements: 2.1–2.5_
  - [ ] 2.3 Reference compile from the uploaded files
    - _Requirements: 2.7, 2.8_
  - [ ] 2.4 API, body limits (application, Caddy, smoke tests and `docs/DEPLOY.md`) and UI for several files
    - _Requirements: 3.1–3.4_

### Stage B: sequential files

- [ ] 3. Front end: `FILE-CONTROL`, `FD`, the file statements, and name rules, with the first half of Property 2
  - _Requirements: 4.1, 4.2, 4.6, 5.1, 5.6_

- [ ] 4. Runtime and emission
  - [ ] 4.1 `CobolFile`, `LineSequentialFile`, `SequentialFile`, with Properties 3 and 4
    - _Requirements: 4.3, 4.4, 5.5_
  - [ ] 4.2 Emit the file statements and unhandled errors
    - _Requirements: 4.2, 4.5, 9.1_
  - [ ] 4.3 The `RETURN-CODE` register, `CobolRun` and the exit of `main`
    - _Requirements: 10.1, 10.2, 10.5_

- [ ] 5. Verifier
  - [ ] 5.1 Run_Folders, allowlisted environment and folder limits, with the second half of Property 2
    - _Requirements: 5.2–5.4_
  - [ ] 5.2 Files in the harness frames, with Property 6
    - _Requirements: 6.8_
  - [ ] 5.3 `FileSchema` and generated files, including empty and missing files and shared key pools
    - _Requirements: 6.1–6.3_
  - [ ] 5.4 Comparison, run records and shrinking
    - _Requirements: 6.4, 6.5, 6.7_
  - [ ] 5.5 API, UI and "How to run"
    - _Requirements: 6.6, 9.2_
  - [ ] 5.6 Exit status in outcomes, frames, comparison, report and UI
    - _Requirements: 10.3, 10.4_

- [ ] 6. Program generator, mutants (`AT END` branch, `OPEN` mode, record field offset, `RETURN-CODE` value) and Property 7
  - _Requirements: 6.4, 10.6_

- [ ] 7. Security review of stages A and B before deployment
  - Try path escapes in every name, links, folder filling, many files and environment lookups against the production image; record the results in `docs/DEPLOY.md`
  - _Requirements: 2.8, 5.1–5.5_

- [ ] 8. Sample `sales-report` (reads a file, control break, edited report file)

### Stage C: SORT and MERGE

- [ ] 9. `SORT`, `MERGE`, `RELEASE`, `RETURN` and table `SORT`, with Property 5
  - Input and output procedures use the range rules of `control-flow`
  - _Requirements: 7.1–7.4_

### Stage D: keyed files

- [ ] 10. Relative and indexed files
  - [ ] 10.1 Syntax and validation
    - _Requirements: 8.1_
  - [ ] 10.2 `RelativeFile` and `IndexedFile`; extend Properties 3 and 4
    - _Requirements: 8.2, 8.3_
  - [ ] 10.3 Generated loader and dumper, and comparison by content
    - _Requirements: 8.4_

- [ ] 11. Sample `customer-master` (indexed update) and the definition of done from `docs/ROADMAP.md`
