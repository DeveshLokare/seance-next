       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S6D-PARENTHESIS-BEFORE.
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
           STOP RUN.
       C1.
           IF (A = 1) OR 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
