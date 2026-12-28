       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S11F.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 I PIC 9 VALUE 0.
       PROCEDURE DIVISION.
           DISPLAY '1'
           EXIT
           DISPLAY '2'.
       MAIN-PARA.
           IF I = 0 EXIT END-IF
           DISPLAY '3'.
           EXIT.
           DISPLAY '4'.
           PERFORM 2 TIMES
               DISPLAY '5'
               EXIT
               DISPLAY '6'
           END-PERFORM
           STOP RUN.
