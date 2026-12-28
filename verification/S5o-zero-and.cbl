       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S5O-ZERO-AND.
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
           STOP RUN.
       E1.
           EVALUATE A
               WHEN IS ZERO AND B = 2
                   DISPLAY '1' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
