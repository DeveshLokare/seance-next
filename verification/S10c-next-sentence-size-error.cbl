       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S10C-NEXT-SENTENCE-SIZE-ER.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 99.
       01 C PIC 9.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM VARYING C FROM 1 BY 1 UNTIL C > 2
               PERFORM N1 PERFORM N2 PERFORM N3 PERFORM N4
               PERFORM N5 PERFORM N6 PERFORM N7
           END-PERFORM
           STOP RUN.
       SET-A.
           IF C = 1 MOVE 95 TO A ELSE MOVE 5 TO A END-IF.
       N1.
           PERFORM SET-A
           ADD 10 TO A
               ON SIZE ERROR NEXT SENTENCE
               NOT ON SIZE ERROR DISPLAY 'N1 N'
           END-ADD
           DISPLAY 'N1 REST'.
           DISPLAY 'N1 END ' A.
       N2.
           PERFORM SET-A
           ADD 10 TO A
               ON SIZE ERROR DISPLAY 'N2 S'
               NOT ON SIZE ERROR NEXT SENTENCE
           END-ADD
           DISPLAY 'N2 REST'.
           DISPLAY 'N2 END ' A.
       N3.
           PERFORM SET-A
           ADD 10 TO A
               ON SIZE ERROR NEXT SENTENCE
               NOT ON SIZE ERROR NEXT SENTENCE
           END-ADD
           DISPLAY 'N3 NEVER'.
           DISPLAY 'N3 END ' A.
       N4.
           PERFORM SET-A
           ADD 10 TO A ON SIZE ERROR NEXT SENTENCE END-ADD
           DISPLAY 'N4 REST'.
           DISPLAY 'N4 END ' A.
       N5.
           PERFORM SET-A
           ADD 10 TO A NOT ON SIZE ERROR NEXT SENTENCE END-ADD
           DISPLAY 'N5 REST'.
           DISPLAY 'N5 END ' A.
       N6.
           PERFORM SET-A
           PERFORM 3 TIMES
               DIVIDE 4 BY A GIVING A REMAINDER A
                   ON SIZE ERROR NEXT SENTENCE
                   NOT ON SIZE ERROR DISPLAY 'N6 LOOP ' A
               END-DIVIDE
           END-PERFORM
           DISPLAY 'N6 REST'.
           DISPLAY 'N6 END ' A.
       N7.
           PERFORM SET-A
           COMPUTE A = A + 10
               ON SIZE ERROR DISPLAY 'N7 S' NEXT SENTENCE
               NOT ON SIZE ERROR NEXT SENTENCE.
           DISPLAY 'N7 END ' A.
