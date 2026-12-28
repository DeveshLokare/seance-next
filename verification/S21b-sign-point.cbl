      * +.5 is one literal, as +5 is.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S21B-SIGN-POINT.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 N PIC S9(3)V9(3) VALUE 1.
       PROCEDURE DIVISION.
       MAIN-PARA.
           COMPUTE N = 1 +.5.
           DISPLAY N.
           STOP RUN.
