# Requirements Document

## Introduction

Milestone 6 of `docs/ROADMAP.md`: programs that `CALL` other uploaded programs. It uses the Source_Set of `files-and-copybooks` and the Byte_Records of `byte-storage`.

`CALL` is also the most dangerous statement for a public server: GnuCOBOL resolves names at run time, `CALL 'SYSTEM'` runs a shell command, and a name can load a native library. Every rule here follows from that.

Out of scope: nested programs, `GLOBAL`, `EXTERNAL`, `ENTRY`, `RECURSIVE`, `BY VALUE`, `RETURNING`, function pointers, calls to C, GnuCOBOL's system routines.

## Glossary

- **Source_Set**, **Safe_Name**: as in `files-and-copybooks`.
- **Main_Program**: The program that runs first.
- **Subprogram**: A program in the Source_Set, other than the Main_Program.
- **Call_Set**: All names that the `CALL` statements of the Source_Set can reach.
- **Reserved_Name**: `SYSTEM`, any name that starts with `CBL_`, `C$`, `X"` or `cob_`, and every other system routine that `cobc --list-system` prints.

## Requirements

### Requirement 1: Ground truth

**User Story:** As a developer, I want call behaviour confirmed by GnuCOBOL before I translate it.

#### Acceptance Criteria

1. THE Probes listed in the design SHALL be recorded in the Dev_Image before dependent code is written.

### Requirement 2: Call safety

**User Story:** As the operator of a public server, I want it impossible for a submitted program to call anything but submitted programs.

#### Acceptance Criteria

1. IF the name in `CALL literal` is not a Subprogram and the statement has no `ON EXCEPTION` or `ON OVERFLOW` phrase, THEN THE Validator SHALL reject the program and name the missing Subprogram.
2. IF a `CALL literal` names a Reserved_Name, or a program in the Source_Set has one as its `PROGRAM-ID`, THEN THE Validator SHALL reject it in every case.
3. THE Validator SHALL accept `CALL identifier` only if the item is an elementary alphanumeric item that shares no storage with another item, and every statement that changes it is a `MOVE` of a literal; the VALUE and all those literals SHALL be in the Call_Set.
4. EVERY name in the Call_Set SHALL be a Safe_Name and not a Reserved_Name.
5. WHEN a name in the Call_Set is not a Subprogram but its `CALL` has an exception phrase, THE reference program SHALL be unable to find it: no library of that name can be loaded from the Run_Folder or from any path in the environment.
6. ALL programs of the Source_Set SHALL be validated before `cobc` starts, including those that are never called.

### Requirement 3: Subprograms

**User Story:** As a developer, I want `CALL ... USING` translated, so that programs split into modules work.

#### Acceptance Criteria

1. THE Front_End SHALL accept `LINKAGE SECTION` and `PROCEDURE DIVISION USING` with level 01 and 77 items.
2. THE Front_End SHALL accept `CALL ... USING [BY REFERENCE|BY CONTENT] ...`, `ON EXCEPTION`, `ON OVERFLOW`, `NOT ON EXCEPTION` and `END-CALL`.
3. WHEN an argument is passed by reference, the Subprogram and the caller SHALL share its bytes; WHEN it is passed by content, the Subprogram SHALL work on a copy.
4. THE WORKING-STORAGE of a Subprogram SHALL keep its values between calls until `CANCEL`, after which the next call SHALL start from the VALUE clauses.
5. WHEN a Subprogram runs `GOBACK` or `EXIT PROGRAM`, or reaches its end, control SHALL return to the caller; WHEN it runs `STOP RUN`, the whole run SHALL end.
6. IF the number of arguments differs from the parameters, or an argument is smaller than its parameter, THEN THE Validator SHALL reject the `CALL`.
7. IF the calls of the Source_Set can be recursive, THEN THE Validator SHALL reject it.
8. WHEN a called program does not exist, THE Generated_Program SHALL run the exception phrase.

### Requirement 4: RETURN-CODE

**User Story:** As a developer, I want return codes kept, since batch jobs depend on them.

#### Acceptance Criteria

1. THE Front_End SHALL accept the special register `RETURN-CODE` in `MOVE`, arithmetic, conditions and `DISPLAY`.
2. WHEN a Subprogram returns, THE caller SHALL see its `RETURN-CODE`.
3. WHEN the run ends, THE Java process SHALL exit with `RETURN-CODE`, reduced as the operating system does for GnuCOBOL.
4. THE Verifier SHALL compare exit statuses as well as output, and THE report SHALL show both when they differ.
5. A normal end with a non-zero `RETURN-CODE` SHALL be told apart from a Data_Abort.

### Requirement 5: Generated Java

**User Story:** As a reader, I want one Java class per COBOL program.

#### Acceptance Criteria

1. THE Java_Emitter SHALL emit one public class per program, each in its own file.
2. `/api/translate` SHALL return all classes, and keep `java` and `className` for the Main_Program.
3. THE UI SHALL show one tab per class and download several classes as one zip file.
4. IF two programs would get the same class name, THEN THE Name_Mapper SHALL make them different.
5. FOR a Source_Set with one program, the generated Java SHALL be the same as before this spec.

### Requirement 6: Verification

**User Story:** As a user, I want the whole set of programs verified together.

#### Acceptance Criteria

1. THE Verifier SHALL compile all programs of the Source_Set into one executable.
2. THE Input_Generator SHALL cover the `ACCEPT` statements and files of all reachable programs.
3. THE differential property SHALL cover source sets of 2 to 4 programs with shared arguments, `CANCEL` and return codes.
4. THE Main_Program SHALL be the one that the user chose; without a choice, the only program that no other one calls and that has no `USING`.
5. IF criterion 4 does not give exactly one program, THEN THE error SHALL list the candidates.
