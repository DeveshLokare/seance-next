       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S5F-EVALUATE-MORE.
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
           PERFORM E4 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E4'
           PERFORM E5 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E5'
           PERFORM E6 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E6'
           PERFORM E7 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E7'
           PERFORM E8 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E8'
           PERFORM E9 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E9'
           PERFORM E10 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E10'
           PERFORM E11 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E11'
           PERFORM E12 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E12'
           PERFORM E13 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E13'
           PERFORM E14 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E14'
           PERFORM E15 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E15'
           PERFORM E16 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E16'
           PERFORM E17 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E17'
           PERFORM E18 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E18'
           PERFORM E19 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E19'
           PERFORM E20 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E20'
           PERFORM E21 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E21'
           PERFORM E22 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E22'
           PERFORM E23 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E23'
           PERFORM E24 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E24'
           PERFORM E25 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E25'
           PERFORM E26 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E26'
           PERFORM E27 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E27'
           PERFORM E28 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E28'
           PERFORM E29 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E29'
           PERFORM E30 VARYING A FROM -2 BY 1 UNTIL A > 5
           DISPLAY ' E30'
           STOP RUN.
       E1.
           EVALUATE A
               WHEN > 1 AND < 4
                   DISPLAY '1' WITH NO ADVANCING
               WHEN = 0 OR = 5
                   DISPLAY '2' WITH NO ADVANCING
               WHEN NOT > -2
                   DISPLAY '3' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '4' WITH NO ADVANCING
           END-EVALUATE.
       E2.
           EVALUATE A
               WHEN > 3 OR 0
                   DISPLAY '1' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E3.
           EVALUATE A
               WHEN > 1 AND NOT 3
                   DISPLAY '1' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E4.
           EVALUATE A
               WHEN NOT = 1 AND NOT 2
                   DISPLAY '1' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E5.
           EVALUATE A
               WHEN POSITIVE
                   DISPLAY '1' WITH NO ADVANCING
               WHEN IS NOT NEGATIVE
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E6.
           EVALUATE A
               WHEN > 1 OR LOW-A AND = 0
                   DISPLAY '1' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E7.
           EVALUATE A
               WHEN > 1 AND (B = 1 OR A = 3)
                   DISPLAY '1' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E8.
           EVALUATE A
               WHEN - 1 THRU +1
                   DISPLAY '1' WITH NO ADVANCING
               WHEN 1 + 1 THRU B * 2
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E9.
           EVALUATE A
               WHEN NOT -1 THRU B
                   DISPLAY '1' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E10.
           EVALUATE A
               WHEN NOT ZERO THRU 2
                   DISPLAY '1' WITH NO ADVANCING
               WHEN NOT ZERO
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E11.
           EVALUATE A
               WHEN 3 THRU 1
                   DISPLAY '1' WITH NO ADVANCING
               WHEN NOT 2
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E12.
           EVALUATE A + B
               WHEN > 3 AND < 6
                   DISPLAY '1' WITH NO ADVANCING
               WHEN 1
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E13.
           EVALUATE - A
               WHEN > 1
                   DISPLAY '1' WITH NO ADVANCING
               WHEN 1 THRU 2
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E14.
           EVALUATE A / 2
               WHEN 1
                   DISPLAY '1' WITH NO ADVANCING
               WHEN 0.5
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E15.
           EVALUATE 3
               WHEN > A
                   DISPLAY '1' WITH NO ADVANCING
               WHEN 1 THRU A
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E16.
           EVALUATE ZERO
               WHEN A
                   DISPLAY '1' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E17.
           EVALUATE X
               WHEN SPACES
                   DISPLAY '1' WITH NO ADVANCING
               WHEN 'AA' THRU HIGH-VALUES
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E18.
           EVALUATE 'AB'
               WHEN > X
                   DISPLAY '1' WITH NO ADVANCING
               WHEN X
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E19.
           EVALUATE TRUE
               WHEN NOT A = 1 AND A < 3
                   DISPLAY '1' WITH NO ADVANCING
               WHEN A = 1 OR 2
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E20.
           EVALUATE FALSE
               WHEN NOT A = 1 AND A < 3
                   DISPLAY '1' WITH NO ADVANCING
               WHEN LOW-A
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E21.
           EVALUATE TRUE
               WHEN NOT LOW-A AND A < 4
                   DISPLAY '1' WITH NO ADVANCING
               WHEN TRUE
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E22.
           EVALUATE TRUE
               WHEN FALSE
                   DISPLAY '1' WITH NO ADVANCING
               WHEN ANY
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E23.
           EVALUATE A = 1 OR 2
               WHEN TRUE
                   DISPLAY '1' WITH NO ADVANCING
               WHEN FALSE
                   DISPLAY '2' WITH NO ADVANCING
           END-EVALUATE.
       E24.
           EVALUATE LOW-A ALSO A-IS-3
               WHEN TRUE ALSO FALSE
                   DISPLAY '1' WITH NO ADVANCING
               WHEN ANY ALSO TRUE
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E25.
           EVALUATE A ALSO B
               WHEN 1 THRU 3 ALSO NOT 2
                   DISPLAY '1' WITH NO ADVANCING
               WHEN > 1 ALSO = 2
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E26.
           EVALUATE A ALSO TRUE
               WHEN > 1 ALSO A < 4
                   DISPLAY '1' WITH NO ADVANCING
               WHEN ANY ALSO LOW-A
                   DISPLAY '2' WITH NO ADVANCING
               WHEN OTHER
                   DISPLAY '3' WITH NO ADVANCING
           END-EVALUATE.
       E27.
           EVALUATE A
               WHEN 1
                   IF B = 2 DISPLAY '1' WITH NO ADVANCING
                   ELSE DISPLAY '2' WITH NO ADVANCING
               WHEN 2
               WHEN 3
                   EVALUATE B
                       WHEN 1 DISPLAY '3' WITH NO ADVANCING
                       WHEN A DISPLAY '4' WITH NO ADVANCING
                   END-EVALUATE
               WHEN OTHER DISPLAY '5' WITH NO ADVANCING
           END-EVALUATE.
       E28.
           IF A > 0
               EVALUATE A
                   WHEN 1 DISPLAY '1' WITH NO ADVANCING
                   WHEN 2 CONTINUE
           END-IF
           DISPLAY '.' WITH NO ADVANCING.
       E29.
           PERFORM 2 TIMES
               EVALUATE A
                   WHEN 1 DISPLAY '1' WITH NO ADVANCING
                   WHEN 2 DISPLAY '2' WITH NO ADVANCING
           END-PERFORM
           DISPLAY '.' WITH NO ADVANCING.
       E30.
           EVALUATE A
               WHEN 1 DISPLAY '1' WITH NO ADVANCING
               WHEN OTHER.
           DISPLAY '.' WITH NO ADVANCING.
