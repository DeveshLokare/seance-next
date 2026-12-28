       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S7-INITIALIZE.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 N PIC 9(3) VALUE 5.
       01 X PIC X(3) VALUE 'ABC'.
       01 GRP.
          05 G-N PIC S9(3)V9 VALUE -5.
          05 FILLER PIC X(2) VALUE 'ZZ'.
          05 G-SUB.
             10 G-X PIC X(2) VALUE 'QQ'.
             10 G-M PIC 9(2) VALUE 12.
       PROCEDURE DIVISION.
       MAIN-PARA.
           INITIALIZE N X
           DISPLAY '[' N '][' X ']'
           INITIALIZE GRP
           DISPLAY '[' G-N '][' G-X '][' G-M ']'
           INITIALIZE GRP REPLACING NUMERIC DATA BY 7
           DISPLAY '[' G-N '][' G-X '][' G-M ']'
           INITIALIZE GRP REPLACING ALPHANUMERIC DATA BY 'KLM'
           DISPLAY '[' G-N '][' G-X '][' G-M ']'
           INITIALIZE GRP REPLACING NUMERIC BY 123 ALPHANUMERIC BY 'P'
           DISPLAY '[' G-N '][' G-X '][' G-M ']'
           INITIALIZE G-SUB
           DISPLAY '[' G-N '][' G-X '][' G-M ']'
           INITIALIZE X REPLACING NUMERIC BY 1
           DISPLAY '[' X ']'
           STOP RUN.
