       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S10B-NEXT-SENTENCE.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 9.
       01 B PIC 9 VALUE 2.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM N1 VARYING A FROM 0 BY 1 UNTIL A > 3
           DISPLAY ' N1'
           PERFORM N2 VARYING A FROM 0 BY 1 UNTIL A > 3
           DISPLAY ' N2'
           PERFORM N3 VARYING A FROM 0 BY 1 UNTIL A > 3
           DISPLAY ' N3'
           PERFORM N4 VARYING A FROM 0 BY 1 UNTIL A > 3
           DISPLAY ' N4'
           PERFORM N5 VARYING A FROM 0 BY 1 UNTIL A > 3
           DISPLAY ' N5'
           PERFORM N6 VARYING A FROM 0 BY 1 UNTIL A > 3
           DISPLAY ' N6'
           STOP RUN.
       N1.
           EVALUATE A
               WHEN 1 NEXT SENTENCE
               WHEN 2 DISPLAY 'A' WITH NO ADVANCING
               WHEN OTHER NEXT SENTENCE
           END-EVALUATE
           DISPLAY 'B' WITH NO ADVANCING.
           DISPLAY '.' WITH NO ADVANCING.
       N2.
           IF A = 1
               IF B = 2 NEXT SENTENCE ELSE DISPLAY 'A' END-IF
           ELSE
               DISPLAY 'B' WITH NO ADVANCING
           END-IF
           DISPLAY 'C' WITH NO ADVANCING.
           DISPLAY '.' WITH NO ADVANCING.
       N3.
           PERFORM 2 TIMES
               PERFORM 2 TIMES
                   DISPLAY 'A' WITH NO ADVANCING
                   IF A = 1 NEXT SENTENCE END-IF
                   DISPLAY 'B' WITH NO ADVANCING
               END-PERFORM
               DISPLAY 'C' WITH NO ADVANCING
           END-PERFORM
           DISPLAY 'D' WITH NO ADVANCING.
           DISPLAY '.' WITH NO ADVANCING.
       N4.
           DISPLAY 'A' WITH NO ADVANCING
           NEXT SENTENCE
           DISPLAY 'B' WITH NO ADVANCING.
           DISPLAY '.' WITH NO ADVANCING.
       N5.
           IF A = 1 NEXT SENTENCE ELSE NEXT SENTENCE END-IF
           DISPLAY 'A' WITH NO ADVANCING.
           DISPLAY '.' WITH NO ADVANCING.
       N6.
           DISPLAY '.' WITH NO ADVANCING
           IF A = 1 NEXT SENTENCE END-IF
           DISPLAY 'A' WITH NO ADVANCING.
