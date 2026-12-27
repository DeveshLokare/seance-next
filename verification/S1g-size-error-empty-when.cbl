       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S1G-SIZE-ERROR-EMPTY-WHEN.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 99.
       01 B PIC 99.
       01 C PIC 9.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM VARYING C FROM 1 BY 1 UNTIL C > 4
               MOVE 95 TO A
               MOVE 5 TO B
               EVALUATE C
                   WHEN 1
                   WHEN 2
                       ADD 10 TO A
                           ON SIZE ERROR
                               EVALUATE C
                                   WHEN 2 DISPLAY 'W2'
                                   WHEN 1
                               END-EVALUATE
                           NOT ON SIZE ERROR DISPLAY 'NEVER'
                       END-ADD
                   WHEN 3
                       ADD 10 TO B
                           ON SIZE ERROR DISPLAY 'NEVER'
                           NOT ON SIZE ERROR
                               EVALUATE C
                                   WHEN 2 DISPLAY 'W2'
                                   WHEN 3
                               END-EVALUATE
                       END-ADD
                   WHEN OTHER DISPLAY 'OTHER'
               END-EVALUATE
               DISPLAY 'AFTER ' C A B
           END-PERFORM
           STOP RUN.
