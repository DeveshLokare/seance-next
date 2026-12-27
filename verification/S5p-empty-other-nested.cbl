      * E3 is wrong: for A = 1 nothing behind its END-EVALUATE runs.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S5P-EMPTY-OTHER.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 9.
       01 B PIC 9 VALUE 2.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM E1 VARYING A FROM 1 BY 1 UNTIL A > 2
           DISPLAY ' E1'
           PERFORM E2 VARYING A FROM 1 BY 1 UNTIL A > 2
           DISPLAY ' E2'
           PERFORM E3 VARYING A FROM 1 BY 1 UNTIL A > 2
           DISPLAY ' E3'
           STOP RUN.
       E1.
           EVALUATE A
               WHEN 1
                   EVALUATE B
                       WHEN 1 DISPLAY '1' WITH NO ADVANCING
                       WHEN OTHER
                   END-EVALUATE
               WHEN 2 DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE
           DISPLAY 'X' WITH NO ADVANCING.
       E2.
           EVALUATE A
               WHEN 1
                   EVALUATE B
                       WHEN 1 DISPLAY '1' WITH NO ADVANCING
                       WHEN OTHER
                   END-EVALUATE
                   CONTINUE
           END-EVALUATE
           DISPLAY 'X' WITH NO ADVANCING.
       E3.
           EVALUATE A
               WHEN 1
                   EVALUATE B
                       WHEN 1 DISPLAY '1' WITH NO ADVANCING
                       WHEN OTHER
                   END-EVALUATE
           END-EVALUATE
           DISPLAY 'X' WITH NO ADVANCING.
