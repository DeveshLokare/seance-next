# Baseline programs

20 batch programs written by an AI subagent on 2026-12-27 for the coverage baseline (`coverage-and-syntax`, task 2.6).
They are invented, not real shop code, all from one author, and the mix of features is that author's judgement, so
they give a hint for planning and no measurement of real COBOL. The author did not read this repository, but had seen
five commit titles that name supported features. All companies and data are made up.

- `scripts/coverage.ps1 baseline/programs` shows what Séance can translate.
- `python baseline/milestones.py` shows which milestones each program needs.
- `bash baseline/run.sh` runs all 20 in GnuCOBOL (image `seance-test`) and compares with the recorded output.

# Baseline sample: 20 batch COBOL programs

`bash run.sh` compiles and runs all of them in one `seance-test` container. The clock is
set with COB_CURRENT_DATE=2024/03/29 because LIBOVER, SALESRPT and INVSORT use today's date.
`data/<program>/` holds the inputs, `expected-run.txt` (stdout) and `expected-files/`
(files the program writes). Files named UT-S-... carry that name because GnuCOBOL takes the
unquoted ASSIGN name literally. BANKUPD, RECCNT and SALESRPT read fixed-length records without
line ends. POLMAST (CLAIMPRC) is a Berkeley DB file built by `data/CLAIMPRC/setup/LOADPOL.cbl`.

| Program | Lines | Style | What it does |
|---|---|---|---|
| ADDRFMT | 91 | 1990s, upper case, fixed | reads a CSV subscriber extract, writes mailing labels (STRING/UNSTRING) |
| ARAGING | 195 | 1990s structured, fixed | aged trial balance by customer; main program, CALLs DAYCALC |
| BANKUPD | 440 | 1980s, fixed, numbered paragraphs, GO TO, PERFORM THRU | sequential savings master update from sorted transactions, register and proof totals |
| CLAIMPRC | 445 | 1990s structured, fixed, sequence numbers in columns 1-6 | health claim adjudication; indexed policy master, fee schedule lookup |
| CUSTVAL | 234 | 1990s structured, fixed | customer file validation with an error listing |
| DAYCALC | 69 | 1990s, fixed, some GO TO | SUBPROGRAM of ARAGING: checks a date, returns a day number |
| FRTRATE | 403 | 1980s, fixed, SECTIONs, GO TO | freight rating by zone/weight matrix, trailer manifest |
| GRADEAVG | 90 | modern, mixed case, fixed | class average listing from a score file, on the console |
| INVSORT | 172 | 1990s structured, fixed | reorder list by supplier, SORT with input and output procedure |
| LIBOVER | 127 | modern, mixed case, fixed | library overdue notices and fines, date functions |
| LOANCALC | 87 | 1990s structured, fixed | interactive loan payment calculator, no files |
| PARTSUPD | 194 | late 1980s with some END-xxx, fixed | loads an indexed parts master, applies stock movements, lists it |
| PAYROLL | 467 | 1990s structured, fixed, copybook EMPREC with REPLACING | biweekly payroll: gross, taxes, checks, register, new master |
| PREMCALC | 238 | 1990s structured, fixed, copybook POLREC | auto insurance premiums from rate and factor tables |
| RECCNT | 85 | 1980s, fixed, sequence numbers in columns 1-6, GO TO | balances a receipts file against its trailer record |
| SALESRPT | 222 | 1980s, fixed, SECTIONs, GO TO, PERFORM THRU | sales report with two control breaks and page headings |
| SAVGROW | 57 | modern, lower case, FREE format | savings growth table, no files, no input |
| STOKMENU | 152 | 1980s, fixed, some GO TO | interactive parts counter menu, table in memory, no files |
| TRANSCR | 402 | modern, mixed case, fixed | student transcripts: matches two files, GPA by term and overall |
| UTILBILL | 194 | 1980s, fixed, few scope terminators | water/electric bills from meter readings, tiered rates |
