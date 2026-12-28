      * LIKE S1G, BUT WITHOUT END-ADD. GNUCOBOL IS WRONG: THE FIRST
      * PASS ALSO RUNS WHEN OTHER, AND THE PROGRAM ENDS IN THE THIRD.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S1H-SIZE-ERROR-EMPTY-WHEN.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 99.
       01 C PIC 9.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM VARYING C FROM 1 BY 1 UNTIL C > 3
               MOVE 95 TO A
               EVALUATE C
                   WHEN 1
                   WHEN 2
                       ADD 10 TO A
                           ON SIZE ERROR
                               EVALUATE C
                                   WHEN 2 DISPLAY 'W2'
                                   WHEN 1
                               END-EVALUATE
                   WHEN OTHER DISPLAY 'OTHER'
               END-EVALUATE
               DISPLAY 'AFTER ' C A
           END-PERFORM
           STOP RUN.
