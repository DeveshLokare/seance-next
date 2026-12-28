       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S11-STRUCTURE.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 FILLER PIC X(3) VALUE 'AAA'.
       01 GRP.
         02 G-A PIC X VALUE 'A'.
         02 PIC X VALUE 'B'.
         02 FILLER PIC X VALUE 'C'.
         02 G-SUB.
           03 G-B PIC X VALUE 'D'.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM EXIT-PARA
           DISPLAY '[' G-A '][' G-B ']' *> inline comment
           STOP RUN.
       EXIT-PARA.
           EXIT.
       END PROGRAM P-S11-STRUCTURE.
