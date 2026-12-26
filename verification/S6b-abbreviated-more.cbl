       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S6B-ABBREVIATED-MORE.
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
           PERFORM C6 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C6'
           PERFORM C7 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C7'
           PERFORM C8 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C8'
           PERFORM C9 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C9'
           PERFORM C10 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C10'
           PERFORM C11 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C11'
           PERFORM C12 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C12'
           PERFORM C13 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C13'
           PERFORM C14 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C14'
           PERFORM C15 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C15'
           PERFORM C16 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C16'
           PERFORM C17 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C17'
           PERFORM C18 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C18'
           PERFORM C19 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C19'
           PERFORM C20 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C20'
           PERFORM C21 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C21'
           PERFORM C22 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C22'
           PERFORM C23 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C23'
           PERFORM C24 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C24'
           PERFORM C25 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C25'
           PERFORM C26 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C26'
           PERFORM C27 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C27'
           PERFORM C28 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C28'
           PERFORM C29 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C29'
           PERFORM C30 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C30'
           PERFORM C31 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C31'
           PERFORM C32 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C32'
           PERFORM C33 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C33'
           PERFORM C34 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C34'
           PERFORM C35 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C35'
           PERFORM C36 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C36'
           PERFORM C37 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C37'
           PERFORM C38 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C38'
           PERFORM C39 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C39'
           PERFORM C40 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C40'
           PERFORM C41 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C41'
           PERFORM C42 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C42'
           PERFORM C43 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C43'
           PERFORM C44 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C44'
           PERFORM C45 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C45'
           PERFORM C46 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C46'
           PERFORM C47 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' C47'
           STOP RUN.
       C1.
           IF A = 1 OR 1 + 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C2.
           IF A = 1 OR (B + 1) * 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C3.
           IF A = 1 OR (2)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C4.
           IF A + 1 = 2 OR 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C5.
           IF A = B OR B + 1 AND NOT B - 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C6.
           IF A = 1 OR -1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C7.
           IF A = 1 OR - 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C8.
           IF A = 1 OR ZERO
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C9.
           IF A > 2 OR ZERO
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C10.
           IF A = 3 OR A ZERO OR 4
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C11.
           IF A = 1 OR B POSITIVE AND 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C12.
           IF A < 3 AND B POSITIVE AND > 0
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C13.
           IF A = 3 OR LOW-A OR 4
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C14.
           IF A = 1 OR NOT LOW-A AND NOT 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C15.
           IF A NOT = 1 AND LOW-A AND 0
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C16.
           IF A > 1 AND NOT A-IS-3 AND < 5
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C17.
           IF A = 1 OR 2 AND B = 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C18.
           IF A = 1 AND B = 1 OR 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C19.
           IF A = 1 OR B = 1 AND 1 OR 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C20.
           IF A > 1 AND < 4 OR = 0
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C21.
           IF A = 1 OR 2 AND 3 OR 4
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C22.
           IF A = 3 OR B AND 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C23.
           IF NOT A = 1 AND 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C24.
           IF NOT A = 1 AND NOT 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C25.
           IF A = 1 OR NOT A = 2 OR 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C26.
           IF A NOT = 1 AND NOT = 2 AND NOT 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C27.
           IF A = 3 OR NOT 2 AND 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C28.
           IF A = 3 OR NOT > 1 AND 0
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C29.
           IF A <> 1 AND 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C30.
           IF A <> 1 AND NOT 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C31.
           IF A NOT <> 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C32.
           IF A <> 1 OR NOT <> 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C33.
           IF NOT A <> 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C34.
           IF A NOT GREATER THAN OR EQUAL TO 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C35.
           IF A GREATER OR EQUAL 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C36.
           IF A LESS OR EQUAL TO 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C37.
           IF A > 2 OR EQUAL TO 0
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C38.
           IF A = 1 OR GREATER THAN OR EQUAL TO 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C39.
           IF A = 1 OR NOT LESS THAN OR EQUAL TO 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C40.
           IF A = 1 OR IS NOT = 2
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C41.
           IF 1 = A OR B
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C42.
           IF X = 'CD' OR 'AB' AND A = 2 OR 3
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C43.
           IF X > 'AA' AND < 'AC' AND A > 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C44.
           IF X = SPACES OR ALL 'AB' AND A < 1
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C45.
           IF A = 1 OR (A = 2 OR 3)
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C46.
           IF (A = 1 OR 2) OR A = 3 OR 4
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
       C47.
           IF NOT (A = 1 OR 2) AND A > 0
               DISPLAY 'T' WITH NO ADVANCING
           ELSE
               DISPLAY '.' WITH NO ADVANCING
           END-IF.
