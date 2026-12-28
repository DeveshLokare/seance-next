      * C4 and C5 give no sensible result.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S6C-PARENTHESES.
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
           PERFORM C5 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C5'
           STOP RUN.
       C1.
           IF A = (1 OR 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C2.
           IF A = 1 OR (2 OR 3)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C3.
           IF (A = 1 OR 2) OR 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C4.
           IF A > (1 AND < 4)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C5.
           IF A = 1 OR (2 AND B = 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
