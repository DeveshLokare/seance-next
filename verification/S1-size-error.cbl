       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S1-SIZE-ERROR.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 99 VALUE 95.
       01 B PIC 999 VALUE 95.
       01 C PIC S99 VALUE -95.
       01 D PIC 99 VALUE 5.
       01 E PIC 9V9 VALUE 1.
       01 F PIC 99 VALUE 42.
       01 Z PIC 9 VALUE 0.
       PROCEDURE DIVISION.
       MAIN-PARA.
           ADD 10 TO A B
               ON SIZE ERROR DISPLAY 'ADD SE'
               NOT ON SIZE ERROR DISPLAY 'ADD OK'
           END-ADD
           DISPLAY '[' A '][' B ']'
           ADD 10 TO B A
               ON SIZE ERROR DISPLAY 'ADD2 SE'
               NOT ON SIZE ERROR DISPLAY 'ADD2 OK'
           END-ADD
           DISPLAY '[' A '][' B ']'
           ADD 1 TO A
               ON SIZE ERROR DISPLAY 'ADD3 SE'
               NOT ON SIZE ERROR DISPLAY 'ADD3 OK'
           END-ADD
           DISPLAY '[' A ']'
           ADD 60 60 GIVING F
               SIZE ERROR DISPLAY 'ADDG SE'
           END-ADD
           DISPLAY '[' F ']'
           SUBTRACT 10 FROM C
               ON SIZE ERROR DISPLAY 'SUB SE'
           END-SUBTRACT
           DISPLAY '[' C ']'
           SUBTRACT 9 FROM D
               ON SIZE ERROR DISPLAY 'SUBU SE'
               NOT ON SIZE ERROR DISPLAY 'SUBU OK'
           END-SUBTRACT
           DISPLAY '[' D ']'
           MULTIPLY 20 BY F
               ON SIZE ERROR DISPLAY 'MUL SE'
           END-MULTIPLY
           DISPLAY '[' F ']'
           DIVIDE 2 INTO 500 GIVING F
               ON SIZE ERROR DISPLAY 'DIV SE'
           END-DIVIDE
           DISPLAY '[' F ']'
           DIVIDE Z INTO F
               ON SIZE ERROR DISPLAY 'DIVZ SE'
               NOT ON SIZE ERROR DISPLAY 'DIVZ OK'
           END-DIVIDE
           DISPLAY '[' F ']'
           COMPUTE F = 7 / Z + 1
               ON SIZE ERROR DISPLAY 'COMZ SE'
           END-COMPUTE
           DISPLAY '[' F ']'
           COMPUTE E ROUNDED = 9.96
               ON SIZE ERROR DISPLAY 'RND SE'
           END-COMPUTE
           DISPLAY '[' E ']'
           COMPUTE E ROUNDED = 9.94
               ON SIZE ERROR DISPLAY 'RND2 SE'
           END-COMPUTE
           DISPLAY '[' E ']'
           COMPUTE E = 9.99
               ON SIZE ERROR DISPLAY 'TRUNC SE'
               NOT ON SIZE ERROR DISPLAY 'TRUNC OK'
           END-COMPUTE
           DISPLAY '[' E ']'
           STOP RUN.
