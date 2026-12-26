# Design Document

## Overview

A `Program` AST per source file is grouped into a `ProgramSet`. Each program becomes a class with a `call` method; arguments are views on the caller's bytes.

## Probe table

| Probe | Checks |
|---|---|
| P1 | by reference and by content; group arguments; the same item passed twice |
| P2 | state between calls; `CANCEL`; `CANCEL` of a program never called |
| P3 | `RETURN-CODE`: DISPLAY form, range, set by a Subprogram, values above 255 and below 0 as exit status |
| P4 | missing program with and without a phrase; name case and trailing spaces in the identifier |
| P5 | `STOP RUN`, `GOBACK` and `EXIT PROGRAM` in a Subprogram; files left open |
| P6 | fewer arguments; smaller argument; with `-debug` |
| P7 | lookup order: a linked program and a library file of the same name in the working directory; effect of `COB_LIBRARY_PATH`, `COB_PRE_LOAD` and `-static` |
| P8 | list from `cobc --list-system` |

Preliminary results: compiling all sources with one `cobc -x -o prog main.cbl sub.cbl` works, state is kept until `CANCEL`, and `RETURN-CODE` displays as `+000000004`.

## Call safety

The check has three layers. The first alone should stop every known attack; the other two limit the damage if it has a bug:

1. **Closed Call_Set.** `CallAnalyzer` finds every value that a `CALL` can use. For `CALL identifier` it accepts only items whose value cannot come from input, a file, a group move, a redefinition or an argument. This is deliberately strict; a rejected program gets an error that explains the rule and suggests `EVALUATE` with literal calls.
2. **No reserved names**, neither as a target nor as a `PROGRAM-ID`. The list comes from P8 and is checked by a `cobc`-tagged test, so that a GnuCOBOL update with new routines fails the build.
3. **Nothing to load.** The child environment is an allowlist without `COB_LIBRARY_PATH` or `COB_PRE_LOAD`. File names that a program may write (milestone 5) must not end in `.so`, `.dll` or `.dylib`, so a program cannot write a library and then call it.

`CANCEL` follows the same rules.

## Emission

```java
public final class TaxCalc implements CobolProgram {
    private final TextField lkName = CobolRecord.unbound().text(0, 20);

    @Override public void call(CobolRun run, CobolRecord... args) { ... }
}
```

- The caller's Storage_Planner gets a new reason: an item passed by reference is in a Byte_Record.
- `LINKAGE` items are views whose record is bound at each call. An unbound record throws `DataAbort` when it is used.
- `CobolRun` holds what belongs to the whole run: `RETURN-CODE`, one instance per Subprogram (`CANCEL` removes it), and open files. It is created only when a program calls another one, uses `RETURN-CODE`, or is called; single programs keep today's `main`.
- `GOBACK` becomes a `return` from the program and no longer throws `StopRun` when the program is a Subprogram.

## Exit status

`StopRun` carries the status, and `main` calls `System.exit` with it only when it is not zero. In a batch JVM the harness catches `StopRun` first and puts the status into the Result_Frame.

`OutcomeKind` today treats every non-zero exit of the COBOL child as CRASHED. It gets the exit status as an extra field, and the comparison becomes: same kind, same status, same output. A Data_Abort is recognised on the COBOL side by libcob's error message on stderr. That is used only to label the run, never to decide the verdict.

## Class names and API

- `/api/translate` adds `classes[{ className, java, program }]`, with the Main_Program first.
- The zip for download is built in the browser without compression by a small function in `app.js`, because the project allows no frontend libraries.

## Correctness properties

1. **No call escapes.** For any source set, either it is rejected before a process starts, or every name that `CALL` can use is a Subprogram or a missing name with an exception phrase. *Requirements 2.1 to 2.5*
2. **Sharing.** After a call by reference, caller and Subprogram see the same bytes; after one by content, the caller's bytes are unchanged. *3.3*
3. **Splitting is neutral.** Moving a paragraph of a generated program into a Subprogram, with its data passed by reference, does not change the output. *3.1 to 3.5*
4. **Differential.** *6.3*

## Risks

- **The Call_Set rule rejects menu programs that build names from data.** That is accepted; the coverage report counts them.
- **System.exit in generated code** must never run inside the server or the batch JVM. An architecture test checks that only `main` can reach it.
