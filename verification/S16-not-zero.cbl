      * C3 and C4 are wrong: GnuCOBOL reads NOT ZERO as a sign test.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S16-NOT-ZERO.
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
           PERFORM C1 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C1'
           PERFORM C2 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C2'
           PERFORM C3 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C3'
           PERFORM C4 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C4'
           STOP RUN.
       C1.
           IF NOT (ZERO = A)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C2.
           IF A = 1 OR ZERO = A
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C3.
           IF B = 2 AND NOT ZERO < A
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C4.
           IF A = 1 OR NOT ZERO = A
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
