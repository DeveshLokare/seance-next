# Implementation Plan: coverage-and-syntax

## Overview

Ground truth first, then the coverage report (which touches every parser class but adds no syntax), then the new syntax in small independent groups, then verification and the sample.

Every task ends with `mvn -q clean verify` passing (or the fast tests when `cobc` is unavailable), follows the rules in `docs/ROADMAP.md`, and includes its own unit tests. A counterexample found by a property is first added as an `@Example`.

## Tasks

- [x] 1. Ground truth and steering
  - [x] 1.1 Write probes S1 to S11, record them in the Dev_Image and add the Verified_Table rows
    - Correct this spec where a result differs, especially the items marked **VERIFY**
    - `ProbeTranslationTest`: expect a `SeanceException` for probes whose construct is not implemented yet, from an explicit list that holds only constructs that stay unsupported at the end of the spec (such as `S9b-high-to-numeric`, GnuCOBOL's bugs and a second program)
    - _Requirements: 1.1, 1.2, 1.4_
  - [x] 1.2 Split `cobol-semantics.md` into the core and four file-matched topic files
    - Check that every line of the old file is in exactly one new file
    - _Requirements: 1.3_

- [x] 2. Coverage report
  - [x] 2.1 Add `construct()` to `UnsupportedFeatureException`
    - All existing tests pass unmodified, apart from the constructor calls
    - _Requirements: 2.8_
  - [x] 2.2 Add the `CoverageCollector`, Recovery_Points and `Seance.coverage`
    - _Requirements: 2.1–2.7_
  - [x] 2.3 Properties 1 and 2
    - _Requirements: 2.1–2.5, 2.7_
  - [x] 2.4 `CoverageMain` and `scripts/coverage.sh` / `.ps1`
    - _Requirements: 2.9_
  - [x] 2.5 API field and UI list, with API tests and an entry in `docs/UI-CHECKLIST.md`
    - _Requirements: 3.1–3.4_
  - [x] 2.6 Baseline: run the script on the chosen real programs and on the NIST suite; record the numbers in `KIRO_NOTES.md`
    - Done with 20 generated programs in `baseline/` (no real ones were at hand) and with the NIST suite (`baseline/nist/`)
    - **Stop and review the milestone order with the user** using these numbers
    - _Requirements: 2.9_

- [x] 3. Source format
  - [x] 3.1 Inline comments, format directives, free format and separators
    - _Requirements: 4.4–4.10_
  - [x] 3.2 Continuation of literals and words
    - _Requirements: 4.1–4.3, 4.7_
  - [x] 3.3 Property 3
    - _Requirements: 4.1–4.5_

- [x] 4. Data entries
  - [x] 4.1 Levels 02 to 49, `FILLER` and unnamed entries
    - _Requirements: 9.3, 9.4_
  - [x] 4.2 88-levels: parsing, validation, printing, methods, `SET TO TRUE`
    - _Requirements: 5.1–5.5, 5.7_
  - [x] 4.3 New figurative constants
    - _Requirements: 9.7_

- [x] 5. Conditions and EVALUATE
  - [x] 5.1 Word operators, `<>` and abbreviated conditions, with Property 4
    - _Requirements: 8.1–8.4_
  - [x] 5.2 `EVALUATE`: parser, validator, printer
    - _Requirements: 6.1, 6.2, 6.5, 6.6_
  - [x] 5.3 `EVALUATE`: emitter and execution tests
    - _Requirements: 6.3, 6.4_
  - [x] 5.4 `NEXT SENTENCE`
    - _Requirements: 8.3_

- [x] 6. Arithmetic
  - [x] 6.1 `tryStore` and `tryStoreRounded` in the runtime, with Property 5
    - _Requirements: 7.2_
  - [x] 6.2 Size_Error_Phrase on all arithmetic statements and the `END-` terminators
    - _Requirements: 7.1–7.6, 7.8–7.10_
  - [x] 6.3 `REMAINDER`
    - _Requirements: 7.7_

- [x] 7. `INITIALIZE`, `EXIT`, `END PROGRAM`
  - _Requirements: 9.1, 9.2, 9.5, 9.6_

- [x] 8. Verification
  - [x] 8.1 New cap for the constants (those from 88-levels came with task 4, those from `WHEN` with task 5); check that the v1 samples get the same inputs
    - With more than 6 constants the first inputs go through them in order, because the higher cap alone dilutes the choice
    - _Requirements: 5.6, 6.7_
  - [x] 8.2 Extend `ProgramArbitraries` (tasks 4 to 6 added their own constructs) and `JavaMutator`; run Property 6 in the default and thorough tiers
    - _Requirements: 10.1–10.3_

- [x] 9. Sample and wrap-up
  - [x] 9.1 Add the sample `ticket-pricing` (menu with `EVALUATE`, 88-levels, `ON SIZE ERROR`) with its explanation and golden file, and test that all branches are reached
    - _Requirements: 10.4_
  - [x] 9.2 Definition of done from `docs/ROADMAP.md`; rerun the coverage baseline and record the change
