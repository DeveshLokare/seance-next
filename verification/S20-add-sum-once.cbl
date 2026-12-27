      * A SINGLE ADDEND IS READ AGAIN FOR EACH RECEIVER, BUT SEVERAL
      * ADDENDS ARE SUMMED ONCE. A LITERAL 0 BEHIND IT DOES NOT COUNT.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S20-ADD-SUM-ONCE.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 999.
       01 B PIC 999.
       01 C PIC 999.
       01 Q PIC 99.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM INIT-PARA
           ADD A TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD A 0 TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD A 0 0 TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD 0 A TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD 0 0 A TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD A 0.0 TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD A 00 TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD A -0 TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD A 1 -1 TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD A 1 TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD A B TO A B C
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD 1 B TO B B
           DISPLAY A ' ' B ' ' C
           PERFORM INIT-PARA
           ADD Q A TO Q A B
               ON SIZE ERROR DISPLAY 'S ' Q ' ' A ' ' B
           END-ADD
           STOP RUN.
       INIT-PARA.
           MOVE 3 TO A MOVE 5 TO B MOVE 7 TO C MOVE 98 TO Q.
