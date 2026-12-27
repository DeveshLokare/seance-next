# Design Document

## Overview

| Part | Change |
|---|---|
| Front end | a `CopyExpander` before the lexer; environment and file sections |
| Runtime | `CobolFile` and its organizations, working on `CobolRecord` |
| Verifier | a run's input becomes stdin **plus files**, and its result becomes stdout **plus files** |
| Web | several files per request; file views in the report |

## Probe table

| Probe | Checks |
|---|---|
| K1 | `COPY REPLACING`: pseudo-text, partial words (`==:P:==`), nested copies, continuation lines |
| L1 | `LINE SEQUENTIAL` read: short, exact, long and empty lines, missing last newline, CR, tabs, control characters |
| L2 | `LINE SEQUENTIAL` write: trailing spaces, all-space records, `ADVANCING` |
| Q1 | `SEQUENTIAL`: short last record, `EXTEND`, `REWRITE` |
| Q2 | the status of every statement in a wrong state: read after end, write to an input file, open twice, close twice |
| Q3 | record area after `READ` at end, after `WRITE`, and `READ INTO` |
| Q4 | errors without a status item: stdout so far and exit status |
| Q5 | two `SELECT`s with one name; name lookup for literals and words |
| R1 | `RETURN-CODE`: DISPLAY form, range, decimals and overflow in arithmetic; values above 255 and below 0 as exit status; its value after a file error |
| O1 | `SORT`: signed, packed and alphanumeric keys, mixed directions, equal keys |
| O2 | `MERGE`; `RETURN` after the end; `SORT` without records |
| X1 | indexed: order, duplicates, `START`, changing the key on `REWRITE`, statuses |
| X2 | relative: gaps, `START`, sequential read, statuses |
| X3 | `cobc --info` in the Dev_Image: indexed handler |

The local Windows build splits a long line into several records with status 06 and reports Berkeley DB as its indexed handler. Neither is known yet for Linux.

Preliminary results for R1 (Dev_Image, 2026-12-27): `RETURN-CODE` displays 8 as `+000000008`, works in ADD, COMPUTE and conditions, and 260 becomes exit status 4.

## Source_Set and COPY

```java
public record SourceSet(String main, Map<String, String> files) { }
```

`Seance.translate(String)` and the other facades stay and wrap a single source. `CopyExpander` works on normalized lines and tokens, since `REPLACING` is defined on words. Each token carries a `SourcePosition(file, line, column)`; `file` is empty for the main program, so existing messages do not change. `SeanceException` gains an optional file name, and error bodies gain an optional `file` field.

For the reference, the Verifier writes the members into the compile folder under names **it** chooses, runs `cobc -I .`, and rewrites nothing in the user's text. Because `cobc` resolves names itself, the expander first checks every `COPY` name against the Source_Set. `COPY "../x"` is therefore rejected before `cobc` runs, and no compiler message can quote a server file.

## Runtime

```java
abstract sealed class CobolFile permits LineSequentialFile, SequentialFile, RelativeFile, IndexedFile
    void open(Mode m);  void close();
    boolean read();     void write();   ...   // set status(); false = AT END or INVALID KEY
```

- The status is a two-character `TextItem`. An unhandled error calls `CobolFiles.fail(...)`, which ends the program with status 1.
- `RelativeFile` and `IndexedFile` keep a sorted map in memory and write it on close. That is enough for the sizes the Verifier allows and keeps the runtime free of dependencies. The README states that such files must fit in memory.
- `CobolFiles.root()` is the working directory, or the Run_Folder that the harness sets for each input. A batch JVM cannot change its working directory, so generated code never opens a path itself.

## Exit status

`CobolRun` holds what belongs to the whole run; in this milestone that is `RETURN-CODE` alone. It is emitted only for a program that uses the register, so all others keep today's `main`. `StopRun` carries the status, and `main` calls `System.exit` with it only when it is not zero. In a batch JVM the harness catches `StopRun` first and puts the status into the Result_Frame.

`OutcomeKind` today treats every non-zero exit of the COBOL child as CRASHED. It gets the exit status as an extra field, and the comparison becomes: same kind, same status, same output. A Data_Abort is recognised on the COBOL side by libcob's error message on stderr. That is used only to label the run, never to decide the verdict.

## Verification

**Inputs.** `TestInput` gains `Map<String, List<GeneratedRecord>>`. `FileSchema` is derived from the `FD`s and the `OPEN` statements: a file opened for `INPUT` or `I-O` is an Input_File. A field's values come from the same domains as `ACCEPT` targets, plus literals it is compared with. Fields that are compared across files, or with a saved previous value, share one small pool of values, so that matches and control breaks occur (Requirement 6.3). If an `FD` has several records, a record type is chosen by its 88-level or literal tests, or at random.

**Loading keyed files.** Input_Files with a relative or indexed organization cannot be written directly for GnuCOBOL. Séance generates a small COBOL loader from the `SELECT` and `FD`, which reads a sequential file and writes the keyed one. A generated dumper does the reverse after the run, so contents are compared as sequential text. Both are compiled once per verification. They contain only validated text from the program itself.

**Transport.** The harness frame format goes to a new version with a file section in both directions, under the existing size caps. The COBOL side uses the folder directly.

**Comparison.** `RunComparator` compares stdout, then the files in name order, and reports the first difference with its file and record. Bytes are compared without CR/LF normalization on Linux; on Windows LINE SEQUENTIAL files are normalized as stdout is.

**Limits.** The Run_Folder is checked while the child runs and at its end, because a program can fill the 512 MB tmpfs well within 5 s. The COBOL child also gets a hard file-size limit from the operating system, set by the container (**VERIFY** which mechanism the image allows without a shell).

## Web

- Limits: 200 KB for the Source_Set, 512 KB for a request body in the application and in Caddy (now 128 KB and 64 KB). JSON escaping makes the body larger than the text.
- The report shows files as tables of records, cut like stdout.
- The explanation prompt gets the expanded program without duplicate copies, under the existing length limit.

## Correctness properties

1. **COPY equals inlining.** Expanding random copies with `REPLACING` gives the token stream that `cobc -E` gives. *Requirement 2.1*
2. **Names are safe.** For any string used as a file, copybook or upload name, either it is rejected before a process starts or it resolves inside the Run_Folder. *2.8, 3.2, 5.1, 5.5*
3. **Files round-trip** through each organization. *4.3, 8.2*
4. **Sequences of file operations match `cobc`**: random statements in random order, comparing status and record area after each. *4.4, 8.2*
5. **SORT matches `cobc`** for random keys. *7.2, 7.3*
6. **Runs are isolated.** The order of inputs in a batch does not change any result. *6.8*
7. **Differential.** *6.4, 10.6*

## Risks

- **Size.** If the milestone runs long, it can ship after any of its four stages.
- **Time budget.** Loader and dumper mean up to three COBOL compiles and three processes per run. The number of runs for keyed files may have to fall below 100; the report shows the number used.
- **System.exit in generated code** must never run inside the server or the batch JVM. An architecture test checks that only `main` can reach it.
- **Security.** This is the first time that submitted programs write files on purpose. Task 7 is a review of its own and comes before deployment.
