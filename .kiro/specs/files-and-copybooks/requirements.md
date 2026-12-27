# Requirements Document

## Introduction

Milestone 5 of `docs/ROADMAP.md`: `COPY` with uploaded copybooks, file input and output, and `RETURN-CODE`, by which batch programs report a bad file to the job. It is the largest milestone, because the Verifier must also generate input files and compare output files. It is delivered in four stages, each usable on its own: copybooks, sequential files, `SORT`/`MERGE`, and relative and indexed files.

Out of scope: `USE` declaratives, `LINAGE`, variable-length records with `RECORD VARYING`, file sharing and locking, printer control other than `ADVANCING`, EBCDIC.

## Glossary

- **Copybook**: Text included by `COPY`.
- **Source_Set**: The main program and its Copybooks, sent together.
- **Source_Map**: The relation between a line of expanded text and its file and line.
- **Input_File**, **Output_File**: A file that the program opens for `INPUT` or `I-O` before writing it, and a file that it writes.
- **Run_Folder**: A fresh, empty folder that is the working directory of one run of one program.
- **Safe_Name**: 1 to 64 characters from `A-Z a-z 0-9 . _ -`, starting with a letter or digit, without `..`.

## Requirements

### Requirement 1: Ground truth

**User Story:** As a developer, I want file behaviour recorded from GnuCOBOL on Linux, since it differs by platform.

#### Acceptance Criteria

1. THE Probes listed in the design SHALL be recorded in the Dev_Image before dependent code is written.
2. THE Probe scripts and `ProbeCobcTest` SHALL support input files and expected output files.

### Requirement 2: COPY

**User Story:** As a developer, I want to upload copybooks with my program, so that it translates without editing.

#### Acceptance Criteria

1. THE Front_End SHALL accept `COPY name.` and `COPY name REPLACING ...` with pseudo-text, words, identifiers and literals, and nested `COPY`.
2. THE Front_End SHALL find a Copybook only in the Source_Set, ignoring case and the extensions `.cpy`, `.cbl` and `.cob`.
3. IF a Copybook is missing, THEN THE error SHALL name it and point at the `COPY` statement, and THE Coverage_Report SHALL list all missing Copybooks.
4. IF Copybooks include each other in a cycle, or nest deeper than 16, THEN THE Front_End SHALL throw a ParseException.
5. THE expanded source SHALL be limited to 500 KB.
6. EVERY error and line comment that concerns a Copybook SHALL give its name and line.
7. THE reference compile SHALL use the uploaded files, not Séance's expansion, so that the expansion itself is verified.
8. NO file name or path from the source SHALL reach `cobc` unless it resolved to a member of the Source_Set.

### Requirement 3: Uploading several files

**User Story:** As a user of the web app, I want to open a program and its copybooks together.

#### Acceptance Criteria

1. `/api/translate`, `/api/verify`, `/api/explain` and `/api/haunt` SHALL accept an optional `files{ name: text }` next to `source`; requests without it SHALL behave as before.
2. IF a name is not a Safe_Name, two names differ only by case, there are more than 50 files, or the Source_Set exceeds 200 KB, THEN THE Web_App SHALL reject the request before any other work.
3. THE body limits of the Web_App and of Caddy SHALL be raised to fit criterion 2 and SHALL stay consistent with each other.
4. THE UI SHALL let the user open or drop several files, choose the main program, and switch between files.

### Requirement 4: Sequential files

**User Story:** As a developer, I want sequential files translated, so that ordinary batch programs work.

#### Acceptance Criteria

1. THE Front_End SHALL accept `SELECT ... ASSIGN TO` a literal or an undeclared word, `ORGANIZATION [LINE] SEQUENTIAL`, `ACCESS SEQUENTIAL`, `FILE STATUS`, `FD` with several record descriptions, and ignore `BLOCK CONTAINS`, `LABEL RECORDS`, `RECORDING MODE` and `DATA RECORD`.
2. THE Front_End SHALL accept `OPEN INPUT|OUTPUT|I-O|EXTEND`, `CLOSE`, `READ [NEXT] [INTO] [AT END] [NOT AT END]`, `WRITE [FROM] [BEFORE|AFTER ADVANCING]` and `REWRITE [FROM]`.
3. THE Runtime SHALL read and write the same bytes as GnuCOBOL, including padding, trailing spaces and record splitting.
4. AFTER every file statement, THE Generated_Program SHALL set the `FILE STATUS` item to the value GnuCOBOL gives.
5. WHEN a file statement fails and neither a phrase nor a `FILE STATUS` item handles it, THE Generated_Program SHALL end with a non-zero status, as GnuCOBOL does.
6. ALL records of an `FD` SHALL share one Byte_Record.

### Requirement 5: File safety

**User Story:** As the operator of a public server, I want submitted programs unable to touch any file but their own.

#### Acceptance Criteria

1. IF an assigned name is not a Safe_Name, or `ASSIGN` names a declared data item, or `ASSIGN` uses `DYNAMIC`, a device or a pipe, THEN THE Validator SHALL reject the program before `cobc` starts.
2. EACH run of each program SHALL use its own Run_Folder, deleted afterwards.
3. THE COBOL child's environment SHALL NOT contain any variable that redirects file names (`DD_*`, `dd_*`, `COB_FILE_PATH`), and no assigned name SHALL be resolved through a variable.
4. THE Verifier SHALL stop a run whose Run_Folder exceeds 1 MB or 20 files and report it like the output limit.
5. THE Runtime SHALL resolve every file inside the working directory and SHALL refuse symbolic links.
6. IF two `SELECT` clauses assign the same name, THEN THE Validator SHALL accept or reject it as decided from the Probes.

### Requirement 6: Verifying programs with files

**User Story:** As a user, I want file programs proven like any other, so that a passing verdict covers what they write.

#### Acceptance Criteria

1. THE Input_Generator SHALL generate the content of each Input_File from its record description: from 0 to 20 records, with the value rules used for `ACCEPT`.
2. THE Input_Generator SHALL include runs with an empty file and, when the program has a `FILE STATUS` item for it, runs with a missing file.
3. WHEN a program compares a field of one file with a field of another, or reads until a key changes, THE Input_Generator SHALL use repeated and matching values in those fields.
4. THE comparison SHALL cover stdout and every Output_File; a file present on only one side is a mismatch.
5. SEQUENTIAL and LINE SEQUENTIAL files SHALL be compared byte for byte.
6. THE report, API and UI SHALL show the input files of a run and, for a mismatch, the file and the first differing record.
7. THE Shrinker SHALL also remove records and simplify fields of Input_Files.
8. THE harness SHALL run several inputs in one JVM without files or open handles carrying over.

### Requirement 7: SORT and MERGE

**User Story:** As a developer, I want `SORT` and `MERGE` supported.

#### Acceptance Criteria

1. THE Front_End SHALL accept `SD`, `SORT` with `ASCENDING|DESCENDING KEY`, `WITH DUPLICATES IN ORDER`, `USING`, `GIVING`, `INPUT PROCEDURE` and `OUTPUT PROCEDURE`, `RELEASE`, `RETURN`, and `MERGE`.
2. THE Generated_Program SHALL order records by key category as GnuCOBOL does.
3. THE Generated_Program SHALL keep records with equal keys in input order, provided the Probes show that GnuCOBOL does so without `WITH DUPLICATES`.
4. `SORT` of a table SHALL be supported with the same key rules.

### Requirement 8: Relative and indexed files

**User Story:** As a developer, I want keyed files supported.

#### Acceptance Criteria

1. THE Front_End SHALL accept `ORGANIZATION RELATIVE` and `INDEXED`, all three access modes, `RECORD KEY`, `ALTERNATE RECORD KEY [WITH DUPLICATES]`, `RELATIVE KEY`, `START`, `DELETE`, `READ ... KEY`, `READ NEXT` and `INVALID KEY`.
2. THE Generated_Program SHALL return the same records in the same order and the same statuses as GnuCOBOL.
3. THE Runtime SHALL store these files in its own format; THE README SHALL say that they cannot be exchanged with GnuCOBOL's.
4. THE Verifier SHALL compare them by content, record by record in key order.
5. IF the Dev_Image's GnuCOBOL has no indexed file support, THEN indexed files SHALL stay unsupported and THE developer SHALL raise it with the user.

### Requirement 9: Downloaded programs

**User Story:** As a user, I want the downloaded Java to work on real files.

#### Acceptance Criteria

1. THE downloaded program SHALL read and write files in its working directory under their assigned names.
2. THE UI's "How to run" section SHALL list the files that the program reads and writes.

### Requirement 10: RETURN-CODE

**User Story:** As a developer, I want return codes kept, since batch jobs depend on them.

#### Acceptance Criteria

1. THE Front_End SHALL accept the special register `RETURN-CODE` in `MOVE`, arithmetic, conditions and `DISPLAY`.
2. WHEN the run ends, THE Java process SHALL exit with `RETURN-CODE`, reduced as the operating system does for GnuCOBOL.
3. THE Verifier SHALL compare exit statuses as well as output, and THE report SHALL show both when they differ.
4. A normal end with a non-zero `RETURN-CODE` SHALL be told apart from a Data_Abort and from an unhandled file error (Requirement 4.5).
5. FOR a program that does not use `RETURN-CODE`, the generated Java SHALL NOT change because of this requirement.
6. THE differential property SHALL cover programs that set `RETURN-CODE`.
