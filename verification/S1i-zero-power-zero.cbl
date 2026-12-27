      * 0 ** 0 TAKES THE SIZE ERROR BRANCH AND STILL STORES ITS RESULT.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S1I-ZERO-POWER-ZERO.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 Z PIC 9 VALUE 0.
       01 C PIC 9 VALUE 1.
       01 L PIC 9(3) VALUE 7.
       PROCEDURE DIVISION.
       MAIN-PARA.
           MOVE 7 TO L
           COMPUTE L = Z ** 0
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           MOVE 7 TO L
           COMPUTE L = (C - 1) ** 0 + 4
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           MOVE 7 TO L
           COMPUTE L = 1 / (Z ** 0)
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           MOVE 7 TO L
           COMPUTE L = 0.0 ** 0
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           MOVE 7 TO L
           COMPUTE L = (0.5 * 0) ** 0
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           MOVE 7 TO L
           COMPUTE L = C ** 0
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           MOVE 7 TO L
           COMPUTE L = 0 ** 0
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           STOP RUN.
