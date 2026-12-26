# Design Document

## Overview

A control-flow analysis decides whether a program is structured. Structured programs keep the v1 shape. The others get a runtime dispatcher that follows GnuCOBOL's own model: paragraphs are numbered in source order, and a `PERFORM` is a frame that ends when control passes the end of its last paragraph.

## Probe table

| Probe | Checks |
|---|---|
| C1 | `THRU` over paragraphs, across sections and with the end before the start |
| C2 | `GO TO` out of a range that never comes back, that comes back through its end, and that ends the program |
| C3 | nested ranges with the same last paragraph; jump from an inner range past the end of an outer one |
| C4 | `GO TO ... DEPENDING ON` with 0, n + 1, negative and decimal values |
| C5 | `GO TO` into and out of the paragraph that holds an inline `PERFORM` |
| C6 | `EXIT` forms, including inside `IF` and `EVALUATE` |
| C7 | `TEST AFTER` with `VARYING` and `AFTER`; value of the control item at the end |
| C8 | duplicate paragraph names and unqualified references |
| C9 | recursive `PERFORM`, with and without `-debug` |

In the preliminary run, `PERFORM D`, where D jumps back to an earlier paragraph, ran on through the following paragraphs as described in Requirement 4.3.

## Analysis

`FlowAnalyzer` builds a graph with one node per paragraph and these edges: fall-through, `GO TO` and `PERFORM`. It provides:

- the paragraphs reachable while a range is active, which decides recursion (Requirement 3.5). The check errs on the side of rejecting;
- the class of each `GO TO`: exit jump (Requirement 6.2) or general;
- for the `SchemaBuilder`, the paragraphs that can run more than once.

`ALTER` stays unsupported, so the graph is complete.

## Structured form

- A section becomes a method that calls its paragraph methods. A `THRU` range becomes a method such as `readThruReadExit()`, shared by all `PERFORM`s of that range.
- An exit jump needs to skip the paragraphs between the `GO TO` and the end of the range. When a range has only the jumping paragraph and the exit paragraph, the jump is a plain `return`. When there are paragraphs in between, the paragraph method returns a `boolean` ("continue with the next one"), and the range method checks it.
- `EXIT PARAGRAPH` is `return`; `EXIT PERFORM` and `CYCLE` are labelled `break` and `continue`.

## Dispatched form

```java
private static final int MAIN_PARA = 0, READ_LOOP = 1, CLOSE_FILES = 2, PARAGRAPHS = 3;

private int paragraph(int p) {
    return switch (p) {
        case MAIN_PARA -> mainPara();
        case READ_LOOP -> readLoop();
        case CLOSE_FILES -> closeFiles();
        default -> throw new IllegalStateException();
    };
}

private int readLoop() {
    // L31: IF WS-COUNT > 5 GO TO CLOSE-FILES
    if (wsCount.value().compareTo(CobolMath.decimal("5")) > 0) {
        return CLOSE_FILES;
    }
    return NEXT;
}
```

`CobolFlow.perform(first, last, this::paragraph)` in the runtime:

```
p = first
loop:
    next = paragraph(p)
    if next == NEXT:
        if p == last: return
        p = p + 1
        if p == PARAGRAPHS: throw StopRun
    else:
        p = next
```

Only the innermost frame checks its end, because an outer `perform` is waiting inside a paragraph method. C3 confirms or corrects this. The main program is `perform(0, PARAGRAPHS - 1)`.

- `EXIT PARAGRAPH` returns `NEXT`. `EXIT SECTION` needs the end of the section to count as reached; it returns the number of a synthetic empty paragraph at the end of the section.
- A `GO TO` is emitted as `return X;` when it is the last statement of its block. Otherwise it is `if (true) { return X; }`, because Java rejects unreachable statements and the COBOL after it must stay visible.
- `MethodSplitter` moves statements of large paragraphs to helper methods. In a Dispatched_Program a helper that contains a jump returns `int` as well, and its caller passes on any value other than `NEXT`.

## Correctness properties

1. **Forms agree.** Every Structured_Program gives the same output when it is forced through the dispatcher. *Requirements 6.1, 6.2*
2. **Dispatcher matches a reference interpreter** written in the tests for random paragraph graphs. *4.2 to 4.4*
3. **Recursion check is safe.** No accepted program ever has the same range active twice at run time. *3.5*
4. **Differential**, with a step counter in each generated program that forces an end. *7.1, 7.2*

## Risks

- **The recursion check may reject programs that are fine in practice**, because `GO TO` makes many paths look possible. The coverage script measures how often; if it matters, the dispatcher can support what C9 shows for real recursion.
- **Endless loops become more common.** They are already handled: both sides timing out is INCONCLUSIVE.
