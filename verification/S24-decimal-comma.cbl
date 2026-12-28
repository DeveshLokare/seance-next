       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S24.
       ENVIRONMENT DIVISION.
       CONFIGURATION SECTION.
       SPECIAL-NAMES.
           DECIMAL-POINT IS COMMA.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 9(3)V99 VALUE 7.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY '[' A ']'
           COMPUTE A = (1,5 + 2,25)
           DISPLAY '[' A ']'
           DISPLAY '[' 1,5 ']'
           STOP RUN.
