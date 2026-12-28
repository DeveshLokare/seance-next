# NIST COBOL-85 test suite

The suite itself is not in this repository, because its licence is not stated in the file. NIST no longer offers it;
the GnuCOBOL project does:

- `https://gnucobol.sourceforge.io/files/newcob.val.tar.gz`, 3,368,733 bytes,
  SHA-256 `e4513f26a9b38911f7bf882fe3d3339a80b45cabc2caf85eb3055b0f5ce87ee0`

To measure coverage, in a folder outside the repository:

1. Unpack the archive. It holds one text file, `newcob.val`.
2. `python -I split.py newcob.val programs` writes 458 programs and `programs/copy` with 51 copybooks. It follows the
   defaults of the suite's own tool EXEC85: optional lines A, E, H, L, T and Y stay, the others become comments, and the
   `XXXXXnnn` placeholders get values.
3. `scripts/coverage.ps1 programs`. Nothing is run.

`coverage-2026-12-28.txt` is the result after milestone 1. GnuCOBOL (`cobc -std=cobol85`) compiled 434 of the 458
programs after the split, and 3 more once two placeholders had a value; the others use the Communication Section, which it does
not have, or forms that it rejects.
