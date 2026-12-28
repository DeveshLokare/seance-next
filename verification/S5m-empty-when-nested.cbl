      * E3 is wrong: the program ends in the first pass of its loop.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S5M-EMPTY-NESTED.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC S9.
          88 LOW-A VALUES 0 1.
          88 A-IS-3 VALUE 3.
       01 B PIC 9 VALUE 2.
       01 X PIC XX VALUE 'AB'.
          88 X-AB VALUE 'AB'.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM E1 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E1'
           PERFORM E2 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E2'
           PERFORM E3 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E3'
           STOP RUN.
       E1.
           EVALUATE A
               WHEN 1
                   EVALUATE B
                       WHEN 1 DISPLAY '1' WITH NO ADVANCING
                       WHEN 2
                   END-EVALUATE
                   CONTINUE
               WHEN 2 DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E2.
           EVALUATE A
               WHEN 2 DISPLAY '2' WITH NO ADVANCING
               WHEN 1
                   EVALUATE B
                       WHEN 1 DISPLAY '1' WITH NO ADVANCING
                       WHEN 2.
           DISPLAY '.' WITH NO ADVANCING.
       E3.
           EVALUATE A
               WHEN 1
                   EVALUATE B
                       WHEN 1 DISPLAY '1' WITH NO ADVANCING
                       WHEN 2
                   END-EVALUATE
               WHEN 2 DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
