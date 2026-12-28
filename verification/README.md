# GnuCOBOL probes

Small COBOL programs that show what GnuCOBOL really does. Their recorded output is the ground truth
for `seance-runtime` and the translator (`.kiro/steering/semantics-verified.md`).

- **GnuCOBOL version:** 3.2.0 (Docker dev image `seance-cobc-dev`, built from `Dockerfile.dev`:
  `eclipse-temurin:21-jdk` + apt `gnucobol3`). Recorded 2026-12-04; probes S1 to S17 on 2026-12-26; S1b to S1i, S3b to
  S3e, S10c, S18 to S21b, S7b to S7h, S11b to S11j, N19d, S5p, S15b and S22 on 2026-12-27; S23 to S25d on 2026-12-28.
- Each probe prints every value between `[` `]` so trailing spaces are visible.
- `<probe>.in` is the stdin file (absent means empty stdin). `<probe>.expected` is the exact stdout
  from the Docker image, or the single line `COMPILE ERROR` when `cobc` rejected the program.

## Commands

```
scripts/run-probes.sh             # compare every probe with its .expected file (needs Docker)
scripts/run-probes.sh --record    # rewrite the .expected files
scripts\run-probes.ps1            # same on Windows
scripts\run-probes.ps1 -Record
scripts/cobc-run.sh verification/T1-display-unsigned.cbl   # run one probe
```

`ProbeCobcTest` (`@Tag("cobc")`) runs the probes with a local `cobc` instead of Docker.

## Version-dependent probes

The local MSYS2 build of GnuCOBOL 3.2.0 on Windows differs from the Linux build in one place: it strips
the `\r` of a CRLF line in `ACCEPT`. `ProbeCobcTest` skips these probes with a message: `T9-accept-crlf`,
`N19c-accept-truncation`. The Docker (Linux) result is the one the runtime follows.

## Running the full build on Linux

Every `@Tag("cobc")` test (the probes included) runs on Linux, with the same GnuCOBOL package as the dev image,
through the test image `seance-test` (`Dockerfile.test`: the dev image plus Maven). The CR probes
`T9-accept-crlf` and `N19c-accept-truncation` run there too.

```sh
scripts/test-in-docker.sh                       # Default_Tier: mvn -q clean verify in the container
scripts/test-in-docker.sh --thorough            # Thorough_Tier: every property runs 100 tries (-Pthorough)
scripts/test-in-docker.sh --cpus 1              # same with one CPU, for the performance check
scripts/test-in-docker.sh -- -pl seance-core -am -Dtest=VerifierTest   # extra Maven arguments after --
```

```powershell
scripts\test-in-docker.ps1                      # Default_Tier
scripts\test-in-docker.ps1 -Thorough            # Thorough_Tier
scripts\test-in-docker.ps1 -Cpus 1              # one CPU
scripts\test-in-docker.ps1 -MavenArgs '-pl','seance-core','-am','-Dtest=VerifierTest'
```

The repository is mounted read-only at `/src` and copied to a scratch directory inside the container, so nothing
is written to your checkout. The Maven repository lives in the Docker volume `seance-m2`, so only the first run
downloads dependencies. To pick up a changed `Dockerfile.test`, run `docker rmi seance-test`. Exit status 2
means bad arguments or a failed image build; otherwise the exit status is Maven's.
## Probes

| Probe | Behaviour | Table row |
|---|---|---|
| `T1-display-unsigned` | DISPLAY of unsigned numeric items, decimal point shown | T1 |
| `T2-display-signed` | DISPLAY of signed items, `+` for zero | T2 |
| `T3-overflow` | high-order truncation for ADD, SUBTRACT, MULTIPLY, DIVIDE, COMPUTE | T3 |
| `T4-intermediate` | division precision inside COMPUTE, with and without ROUNDED | T4 |
| `T5-divide-by-zero` | zero divisor leaves the field unchanged | T5 |
| `T6-accept-invalid` (+ `.in`) | ACCEPT of invalid text, empty line, EOF | T6 |
| `T7-display-literal` | DISPLAY of numeric literals, ZERO, SPACES | T7 |
| `T8-rounded-negative` | ROUNDED and truncation at 2.5 and -2.5 | T8 |
| `T9-accept-crlf` (+ `.in`, CRLF) | CR handling and cutting of ACCEPT lines | T9 |
| `N1-move-numeric` | MOVE truncation, negative into unsigned, negative zero | N1 |
| `N2-move-alnum` | MOVE between alphanumeric items and literals | N2 |
| `N3-move-to-alnum` | MOVE of numeric items, literals, ZERO, SPACES into alphanumeric | N3 |
| `N4-rounded-half` | ROUNDED at .5, carry into a dropped digit, ROUNDED on one of two targets | N4 |
| `N5-unsigned-negative` | negative result into an unsigned field, every verb | N5 |
| `N6-roles-add` | operand roles of ADD, receiver that is also an addend | N6 |
| `N6b-add-sequential` | addends are summed before they are added | N6b |
| `N7-roles-subtract` | operand roles of SUBTRACT | N7 |
| `N8-roles-multiply` | operand roles of MULTIPLY | N8 |
| `N9-roles-divide` | operand roles of DIVIDE, ROUNDED | N9 |
| `N10-display-multi` | DISPLAY of several operands, NO ADVANCING | N10 |
| `N11-alnum-compare` | alphanumeric comparison with padding, ZERO, SPACES | N11 |
| `N11b-zero-spaces` | `ZERO = SPACES` | N11b |
| `N12-perform-times` | TIMES count read once; negative and zero counts | N12 |
| `N12b-times-decimal-item`, `N12c-times-decimal-literal` | decimal TIMES counts are compile errors | N12b, N12c |
| `N13-varying` | VARYING step truncation, FROM truncation, BY read each step | N13 |
| `N14-value-alnum-long` ... `N17-value-negative-unsigned` | VALUE clauses that do not fit | N14–N17 |
| `N18-power`, `N18b-power-zero`, `N18c-unary-minus-power`, `N18d-power-large`, `N18e-power-items` | exponentiation, unary minus, 64-bit folding of literal powers | N18–N18e |
| `N19-accept-numeric` (+ `.in`), `N19b-accept-numeric-wide` (+ `.in`), `N19c-accept-truncation` (+ `.in`), `N19d-accept-full-field` (+ `.in`) | ACCEPT numeric text grammar and cutting; what follows the last digit that fits | N19–N19d |
| `N20-divide-in-condition`, `N20b-divide-in-until`, `N20c-divide-zero-more`, `N20d-divide-zero-arith` | division by zero inside conditions | N20 |
| `N21-sign-conditions` | POSITIVE / NEGATIVE / ZERO and NOT forms | N21 |
| `N26-empty-literal` | Zero-length literal in DISPLAY, MOVE and a comparison | N26 |
| `N22-control-flow` | fall-through, PERFORM return, GOBACK | N22 |
| `S1-size-error`, `S2-not-size-error` | ON SIZE ERROR and NOT ON SIZE ERROR for every verb | S1, S2 |
| `S1b-size-error-forms` | which statement a phrase or END- word belongs to | S1b |
| `S1c-duplicate-phrase`, `S1d-empty-phrase`, `S1e-wrong-end-word` | malformed size-error phrases | S1c–S1e |
| `S1f-size-error-values` | limits, signs, large intermediate results, zero divisors in expressions | S1f |
| `S1g-size-error-empty-when`, `S1h-size-error-empty-when-open` | an EVALUATE that ends with an empty WHEN inside a phrase, with and without END-ADD | S1g, S1h |
| `S1i-zero-power-zero` | `0 ** 0` with ON SIZE ERROR | S1i |
| `S3-remainder` | DIVIDE ... REMAINDER, signs, decimals, size errors | S3 |
| `S3b-remainder-more` | REMAINDER with shared items, 18 digits and ROUNDED quotients, with and without a phrase | S3b |
| `S3c-remainder-rounded`, `S3d-remainder-no-giving`, `S3e-remainder-two-quotients` | REMAINDER forms that are ignored or rejected | S3c–S3e |
| `S4-condition-names` ... `S4d-value-too-long` | 88-levels, SET TO TRUE, reversed range, wrong kind, values that do not fit | S4–S4d |
| `S5-evaluate` ... `S5e-empty-when` | EVALUATE forms, partial condition, malformed WHEN | S5–S5e |
| `S5f-evaluate-more` | 30 EVALUATE forms, each for eight values | S5f |
| `S5g-condition-object` ... `S5l-name-object`, `S5n-empty-when-end-if`, `S5o-zero-and` | malformed WHEN phrases | S5g–S5o |
| `S5m-empty-when-nested` | an EVALUATE that ends with an empty WHEN inside another WHEN | S5m |
| `S5p-empty-other-nested` | the same with an empty WHEN OTHER, in front of WHEN, CONTINUE and END-EVALUATE | S5p |
| `S6-abbreviated` | abbreviated conditions with NOT in each position | S6 |
| `S6b-abbreviated-more` | 47 abbreviated conditions, each for eight values | S6b |
| `S6c-abbreviation-parentheses` ... `S6f-carry-from-name` | abbreviations next to parentheses, sign conditions and level-88 names | S6c–S6f |
| `S6g-value-lists` | 32 conditions with a list of values in parentheses | S6g |
| `S6h-not-unequal-list` | a list of values after `NOT <>` | S6h |
| `S7-initialize` | INITIALIZE and REPLACING | S7 |
| `S7b-initialize-more` | INITIALIZE with FILLER, repeated targets and every kind of value | S7b |
| `S7c-initialize-text-to-number` ... `S7h-initialize-then` | values that do not match, other phrases, a category twice, a condition name, THEN | S7c–S7h |
| `S8-continuation` ... `S8g-other-quote` | continuation lines, inline comments, free format | S8–S8g |
| `S12-separators`, `S12b-comma-in-parentheses` | commas, semicolons and periods as separators | S12, S12b |
| `S9-figurative`, `S9b-high-to-numeric` | HIGH-VALUES, LOW-VALUES, QUOTES, ALL | S9, S9b |
| `S10-next-sentence`, `S10b-next-sentence-blocks` | NEXT SENTENCE and CONTINUE, in every kind of block | S10, S10b |
| `S13-data-entries` ... `S13e-set-data-item` | FILLER, unnamed items, levels, 88-level values and misuse | S13–S13e |
| `S14-all-literal` | ALL literal in VALUE, MOVE, DISPLAY and comparisons | S14 |
| `S15-negative-literal` | order comparison with a negative literal longer than the item | S15 |
| `S15b-negative-constant` | the same with sums, products and quotients of literals | S15b |
| `S10c-next-sentence-size-error` | NEXT SENTENCE in the branches of a size-error phrase | S10c |
| `S16-not-zero` | NOT in front of a comparison that starts with ZERO | S16 |
| `S17-constant-overflow` | sums and products of literals beyond 64 bits | S17 |
| `S18-division-precision` | how many decimals a quotient keeps | S18 |
| `S19-constant-folding`, `S19b-constant-quotient` | what cobc computes while compiling; `x * 0` with a zero divisor in x | S19, S19b |
| `S20-add-sum-once` | ADD with receivers that are also addends | S20 |
| `S21-point-literals`, `S21b-sign-point` | literals that start with a point | S21, S21b |
| `S22-constant-comparison` | comparisons of two constants | S22 |
| `S23-register-name` | an item with the name of a special register | S23 |
| `S24-decimal-comma` ... `S24e-harmless-configuration` | entries of the CONFIGURATION SECTION that change a program, and those that do not | S24–S24e |
| `S25-duplicate-names` ... `S25d-numeric-names-zero` | names used twice, free text in comment entries, numeric paragraph names, ZERO in arithmetic | S25–S25d |
| `S11-structure` | levels, FILLER, EXIT paragraph, END PROGRAM | S11 |
| `S11b-exit-end-program` ... `S11j-exit-in-blocks` | EXIT paragraphs and EXIT elsewhere; END PROGRAM: name, case, period, open sentence, second program | S11b–S11j |
