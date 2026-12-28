       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S25d.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 N PIC S9(3) VALUE 5.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM 10
           PERFORM 010
           ADD N ZERO 1 GIVING N
           DISPLAY '[' N ']'
           SUBTRACT N FROM ZERO GIVING N
           DISPLAY '[' N ']'
           STOP RUN.
       10.
           DISPLAY '[TEN]'.
       010.
           DISPLAY '[OH-TEN]'.
