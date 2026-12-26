      * C3 to C7 are wrong: cobc multiplies literals in 64 bits.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S17-CONSTANT.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 T PIC 9 VALUE 1.
       01 R PIC S9(18).
       PROCEDURE DIVISION.
       MAIN-PARA.
           COMPUTE R =
               3037000499 * 3037000499
           DISPLAY 'C1 ' R
           COMPUTE R =
               T * 5000000 * 5000000 * 5000000
           DISPLAY 'C2 ' R
           COMPUTE R =
               3037000500 * 3037000500
           DISPLAY 'C3 ' R
           COMPUTE R =
               5000000 * 5000000 * 5000000 * T
           DISPLAY 'C4 ' R
           COMPUTE R =
               922337203685477580.7 + 0.1
           DISPLAY 'C5 ' R
           COMPUTE R =
               99999.99999 * 99999.99999
           DISPLAY 'C6 ' R
           IF 1.5 >= 571305 * 75449.9 * 199107.205
               DISPLAY 'C7 TRUE' ELSE DISPLAY 'C7 FALSE' END-IF
           STOP RUN.
