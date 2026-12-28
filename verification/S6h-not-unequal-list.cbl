      * A is neither 1 and 2 at once, so only B = 2 should be true.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S6H-NOT-UNEQUAL-LIST.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC S9.
       01 B PIC S9.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C1 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C1'
           STOP RUN.
       C1.
           IF B = 2 OR A NOT <> (1 AND 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
