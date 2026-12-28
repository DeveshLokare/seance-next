      * Wrong: -60.8 >= -25.0, 131.47 >= 99.199, 1.23 = 12.3 and 11 >= 8.4.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S22-CONSTANTS.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 N PIC 99V9 VALUE 15.9.
       PROCEDURE DIVISION.
       MAIN-PARA.
           IF 15.9 < 10.0
               DISPLAY '15.9 < 10.0: YES'
           ELSE
               DISPLAY '15.9 < 10.0: NO'
           END-IF
           IF 10.0 > 15.9
               DISPLAY '10.0 > 15.9: YES'
           ELSE
               DISPLAY '10.0 > 15.9: NO'
           END-IF
           IF -60.8 >= -25.0
               DISPLAY '-60.8 >= -25.0: YES'
           ELSE
               DISPLAY '-60.8 >= -25.0: NO'
           END-IF
           IF 131.47 >= 99.199
               DISPLAY '131.47 >= 99.199: YES'
           ELSE
               DISPLAY '131.47 >= 99.199: NO'
           END-IF
           IF 1.23 = 12.3
               DISPLAY '1.23 = 12.3: YES'
           ELSE
               DISPLAY '1.23 = 12.3: NO'
           END-IF
           IF 11 >= -5.1 + 13.5
               DISPLAY '11 >= -5.1 + 13.5: YES'
           ELSE
               DISPLAY '11 >= -5.1 + 13.5: NO'
           END-IF
           IF - 60.8 >= - 25.0
               DISPLAY '- 60.8 >= - 25.0: YES'
           ELSE
               DISPLAY '- 60.8 >= - 25.0: NO'
           END-IF
           IF -60 >= -25
               DISPLAY '-60 >= -25: YES'
           ELSE
               DISPLAY '-60 >= -25: NO'
           END-IF
           IF 159 < 100
               DISPLAY '159 < 100: YES'
           ELSE
               DISPLAY '159 < 100: NO'
           END-IF
           IF 15.9 < 100.0
               DISPLAY '15.9 < 100.0: YES'
           ELSE
               DISPLAY '15.9 < 100.0: NO'
           END-IF
           IF N < 10.0
               DISPLAY 'N < 10.0: YES'
           ELSE
               DISPLAY 'N < 10.0: NO'
           END-IF
           STOP RUN.
