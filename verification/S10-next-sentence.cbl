       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S10-NEXT-SENTENCE.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 9 VALUE 1.
       PROCEDURE DIVISION.
       MAIN-PARA.
           IF A = 1
               IF A = 1 NEXT SENTENCE ELSE DISPLAY 'NO' END-IF
               DISPLAY 'S1 INNER'
           END-IF
           DISPLAY 'S1 AFTER'.
           DISPLAY 'S2'.
           IF A = 1
               IF A = 1 CONTINUE ELSE DISPLAY 'NO' END-IF
               DISPLAY 'S3 INNER'
           END-IF
           DISPLAY 'S3 AFTER'.
           IF A = 2 DISPLAY 'NO' ELSE NEXT SENTENCE.
           DISPLAY 'S4'.
           PERFORM VARYING A FROM 1 BY 1 UNTIL A > 3
               IF A = 2 NEXT SENTENCE END-IF
               DISPLAY 'LOOP ' A
           END-PERFORM
           DISPLAY 'S5 AFTER'.
           DISPLAY 'S6 ' A.
           STOP RUN.
