       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S12.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC, 9(3), VALUE 5.
       01 B PIC 9; VALUE 7.
       01 X PIC X(9), VALUE 'x'.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY A, B; X
           DISPLAY A,B
           DISPLAY A;B
           DISPLAY 'A','B'
           DISPLAY 1,5
           DISPLAY A , , B ; ;
           DISPLAY A,
              ,B;
           DISPLAY 'a, b; c'
           MOVE 1 TO A , B
           ADD 1, 2 TO A
           IF A = 4, AND B = 1; DISPLAY 'Y', ELSE, DISPLAY 'N'.
           DISPLAY A., DISPLAY B.DISPLAY X.
           STOP RUN.
