      * Each condition for B = 1 to 3 and, inside that, A = -2 to 5.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S6G-VALUE-LISTS.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC S9.
          88 LOW-A VALUES 0 1.
       01 B PIC S9.
       01 X PIC XX VALUE 'AB'.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C1 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C1'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C2 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C2'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C3 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C3'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C4 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C4'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C5 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C5'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C6 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C6'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C7 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C7'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C8 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C8'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C9 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C9'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C10 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C10'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C11 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C11'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C12 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C12'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C13 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C13'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C14 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C14'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C15 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C15'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C16 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C16'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C17 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C17'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C18 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C18'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C19 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C19'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C20 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C20'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C21 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C21'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C22 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C22'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C23 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C23'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C24 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C24'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C25 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C25'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C26 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C26'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C27 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C27'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C28 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C28'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C29 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C29'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C30 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C30'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C31 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C31'
           PERFORM VARYING B FROM 1 BY 1 UNTIL B > 3
               PERFORM C32 VARYING A FROM -2 BY 1 UNTIL A > 5
           END-PERFORM
           DISPLAY ' C32'
           STOP RUN.
       C1.
           IF A = (1 OR 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C2.
           IF A = (1 OR B OR B + 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C3.
           IF A NOT = (1 AND 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C4.
           IF A NOT = (1 OR 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C5.
           IF NOT A = (1 OR 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C6.
           IF NOT (A = (1 OR 2))
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C7.
           IF A > (1 AND B)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C8.
           IF A < (B AND 3 OR 0)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C9.
           IF A = (1 AND 2 OR 3)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C10.
           IF A = (ZERO AND 0 OR 3)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C11.
           IF A = (- B OR (B + 1) * 2 - 1)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C12.
           IF A = (1 OR 2) AND B = 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C13.
           IF B = 2 AND A = (1 OR 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C14.
           IF NOT B = 2 AND A = (1 OR 2) OR A = 5
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C15.
           IF A = (1 OR 2) AND B = 2 OR 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C16.
           IF (A = (1 OR 2)) AND (B = (2 OR 3))
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C17.
           IF NOT (A = (1 OR 2) OR B = (2 OR 3))
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C18.
           IF A = 4 OR = (1 OR 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C19.
           IF A > 0 AND NOT = (3 AND 4)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C20.
           IF A + B > 0 AND < (3 AND 4)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C21.
           IF A * 2 - B = (1 OR 2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C22.
           IF 3 = (A OR B)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C23.
           IF LOW-A OR A = (3 OR 4)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C24.
           IF A = (3 OR 4) OR LOW-A
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C25.
           IF X = ("CD" OR SPACES) OR A = 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C26.
           IF X NOT = ("CD" AND SPACES) AND A = 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C27.
           IF A GREATER THAN OR EQUAL TO (1 AND B)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C28.
           EVALUATE A
               WHEN = (1 OR 2)
               DISPLAY 'T' WITH NO ADVANCING
               WHEN OTHER
               DISPLAY '.' WITH NO ADVANCING
           END-EVALUATE.
       C29.
           EVALUATE A
               WHEN NOT = (1 AND 2)
               DISPLAY 'T' WITH NO ADVANCING
               WHEN OTHER
               DISPLAY '.' WITH NO ADVANCING
           END-EVALUATE.
       C30.
           EVALUATE A
               WHEN > 0 AND < (3 AND 4)
               DISPLAY 'T' WITH NO ADVANCING
               WHEN OTHER
               DISPLAY '.' WITH NO ADVANCING
           END-EVALUATE.
       C31.
           EVALUATE A = (1 OR 2)
               WHEN TRUE
               DISPLAY 'T' WITH NO ADVANCING
               WHEN OTHER
               DISPLAY '.' WITH NO ADVANCING
           END-EVALUATE.
       C32.
           EVALUATE FALSE ALSO B
               WHEN A = (1 OR 2) ALSO 2
               DISPLAY 'T' WITH NO ADVANCING
               WHEN OTHER
               DISPLAY '.' WITH NO ADVANCING
           END-EVALUATE.
