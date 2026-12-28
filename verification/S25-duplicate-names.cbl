       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S25.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 G.
          05 A PIC 9 VALUE 1.
       01 H.
          05 A PIC 9 VALUE 2.
       01 N PIC 9(3) VALUE 5.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY '[' N ']'.
       P.
           DISPLAY '[P1]'.
       P.
           DISPLAY '[P2]'
           STOP RUN.
