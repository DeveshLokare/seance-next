      * A PRODUCT WITH THE CONSTANT 0 IS 0 EVEN FOR A ZERO DIVISOR, AND
      * POWERS OF CONSTANT INTEGERS WRAP AROUND IN 64 BITS. A
      * CONSTANT LOSES ITS TRAILING ZEROS, WHICH MATTERS FOR A QUOTIENT.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S19-CONSTANT-FOLDING.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 Z PIC 9 VALUE 0.
       01 C PIC 9 VALUE 1.
       01 X9 PIC 9(18) VALUE 999999999999999999.
       01 N PIC S9(18).
       PROCEDURE DIVISION.
       MAIN-PARA.
           MOVE 7 TO N
           COMPUTE N = 1 / Z * 0
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * 0 + 5
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (1 / Z + 1) * 0
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * (3 - 3)
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * (0 / 5)
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * (Z * 0)
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 0 * (1 / Z)
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * ZERO
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * 0.0
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * (5 - 5.0)
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * (0.5 * 0)
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * - 0
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / (C * 0)
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = C * 0 + 1 / Z
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1 / Z * 0 / Z
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (- 2) ** 64
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (-2) ** 64
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = - 3 ** 41
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = - (3 ** 41)
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (6 / 3) ** 64
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (6 / 2.0) ** 41
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (1.5 / 0.5) ** 41
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (7 / 2) ** 40
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (1 / 2 * 4) ** 64
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (3 * 1.0) ** 41
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (2 ** 32) ** 2
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (C * 0 + 3) ** 41
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (C * 3) ** 41
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (ZERO + 2) ** 64
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 3.0 ** 41
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (4 * 2.50) ** 19
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (0.5 - 0.5 + 2) ** 64
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (0.5 - 0.50 + 2) ** 64
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (5 * 0.00 + 2) ** 64
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = (0 / 5.0 + 2) ** 64
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 2.50 * 100 / 3 * X9 * X9 * 100000
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 250.00 / 3 * X9 * X9 * 100000
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = C / (3 * 1.00) * X9 * X9 * 100000
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 1.000 / (3 * 1.00) * X9 * X9 * 100000
           DISPLAY N
           MOVE 7 TO N
           COMPUTE N = 6 / 2 / 7 * X9 * X9 * 100000
           DISPLAY N
           STOP RUN.
