       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S2-NOT-SIZE-ERROR.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 99 VALUE 95.
       01 F PIC 99 VALUE 42.
       01 Z PIC 9 VALUE 0.
       PROCEDURE DIVISION.
       MAIN-PARA.
           ADD 10 TO A
               NOT ON SIZE ERROR DISPLAY 'ADD OK'
           END-ADD
           DISPLAY '[' A ']'
           COMPUTE A = 250
               NOT ON SIZE ERROR DISPLAY 'COM OK'
           END-COMPUTE
           DISPLAY '[' A ']'
           DIVIDE Z INTO F
               NOT ON SIZE ERROR DISPLAY 'DIV OK'
           END-DIVIDE
           DISPLAY '[' F ']'
           ADD 1 TO F
               NOT ON SIZE ERROR DISPLAY 'ONE OK'
           END-ADD
           DISPLAY '[' F ']'
           ADD 90 TO F
           END-ADD
           DISPLAY '[' F ']'
           STOP RUN.
