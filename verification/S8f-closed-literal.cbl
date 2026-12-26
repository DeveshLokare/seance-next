       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S8F.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 X PIC X(9).
       PROCEDURE DIVISION.
       MAIN-PARA.
           MOVE 'ABC'
      -    'TAIL' TO X.
           DISPLAY X.
           STOP RUN.
