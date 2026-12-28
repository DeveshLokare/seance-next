      * A is 0. Wrong: A < -80 - 4 and the like, as A < -84 is.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S15B-FOLDED.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC S9 VALUE 0.
       01 T PIC 9 VALUE 1.
       PROCEDURE DIVISION.
       MAIN-PARA.
           IF A < -84
               DISPLAY 'A < -84: YES'
           ELSE
               DISPLAY 'A < -84: NO'
           END-IF
           IF A < -80 - 4
               DISPLAY 'A < -80 - 4: YES'
           ELSE
               DISPLAY 'A < -80 - 4: NO'
           END-IF
           IF A < -84 / 1
               DISPLAY 'A < -84 / 1: YES'
           ELSE
               DISPLAY 'A < -84 / 1: NO'
           END-IF
           IF A > 2 * -42
               DISPLAY 'A > 2 * -42: YES'
           ELSE
               DISPLAY 'A > 2 * -42: NO'
           END-IF
           IF A < 2 - 86
               DISPLAY 'A < 2 - 86: YES'
           ELSE
               DISPLAY 'A < 2 - 86: NO'
           END-IF
           IF A = -80 - 4
               DISPLAY 'A = -80 - 4: YES'
           ELSE
               DISPLAY 'A = -80 - 4: NO'
           END-IF
           IF A < - 84
               DISPLAY 'A < - 84: YES'
           ELSE
               DISPLAY 'A < - 84: NO'
           END-IF
           IF A < -4 - 4
               DISPLAY 'A < -4 - 4: YES'
           ELSE
               DISPLAY 'A < -4 - 4: NO'
           END-IF
           IF A < -84 * T
               DISPLAY 'A < -84 * T: YES'
           ELSE
               DISPLAY 'A < -84 * T: NO'
           END-IF
           IF A < (-84)
               DISPLAY 'A < (-84): YES'
           ELSE
               DISPLAY 'A < (-84): NO'
           END-IF
           IF A < -9.5 - 0
               DISPLAY 'A < -9.5 - 0: YES'
           ELSE
               DISPLAY 'A < -9.5 - 0: NO'
           END-IF
           EVALUATE -84 / 1
               WHEN > A DISPLAY 'WHEN > A: YES'
               WHEN OTHER DISPLAY 'WHEN > A: NO'
           END-EVALUATE
           STOP RUN.
