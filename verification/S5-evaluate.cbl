       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S5-EVALUATE.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 G PIC 99 VALUE 11.
       01 H PIC 99 VALUE 5.
       01 X PIC X(3) VALUE 'AB'.
          88 X-AB VALUE 'AB'.
       PROCEDURE DIVISION.
       MAIN-PARA.
           EVALUATE G ALSO X
               WHEN 1 THRU 5 ALSO ANY DISPLAY 'E1 A'
               WHEN 11 ALSO 'CD'
               WHEN 11 ALSO 'AB' DISPLAY 'E1 B'
               WHEN 11 ALSO ANY DISPLAY 'E1 C'
               WHEN OTHER DISPLAY 'E1 O'
           END-EVALUATE
           EVALUATE TRUE
               WHEN G < 5 DISPLAY 'E2 A'
               WHEN G > 10 AND H = 5 DISPLAY 'E2 B'
               WHEN OTHER DISPLAY 'E2 O'
           END-EVALUATE
           EVALUATE FALSE
               WHEN G = 11 DISPLAY 'E3 A'
               WHEN G = 12 DISPLAY 'E3 B'
           END-EVALUATE
           EVALUATE G
               WHEN NOT 3 THRU 8 DISPLAY 'E4 A'
               WHEN OTHER DISPLAY 'E4 O'
           END-EVALUATE
           EVALUATE G
               WHEN NOT 11 DISPLAY 'E5 A'
               WHEN H + 6 DISPLAY 'E5 B'
           END-EVALUATE
           EVALUATE G + 1
               WHEN 12 DISPLAY 'E6 A'
               WHEN OTHER DISPLAY 'E6 O'
           END-EVALUATE
           EVALUATE G
               WHEN 11
                   MOVE 12 TO G
                   DISPLAY 'E7 A'
               WHEN 12 DISPLAY 'E7 B'
           END-EVALUATE
           EVALUATE TRUE ALSO G
               WHEN X-AB ALSO 12 DISPLAY 'E8 A'
               WHEN OTHER DISPLAY 'E8 O'
           END-EVALUATE
           EVALUATE G
               WHEN 1 DISPLAY 'E9 A'
           END-EVALUATE
           EVALUATE G = 12
               WHEN TRUE DISPLAY 'E10 A'
               WHEN FALSE DISPLAY 'E10 B'
           END-EVALUATE
           EVALUATE 12
               WHEN G DISPLAY 'E11 A'
           END-EVALUATE
           EVALUATE X
               WHEN 'A' THRU 'B' DISPLAY 'E12 A'
               WHEN OTHER DISPLAY 'E12 O'
           END-EVALUATE.
           STOP RUN.
