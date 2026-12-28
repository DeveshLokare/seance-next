       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S7D.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 GRP.
          05 G-N PIC 9(4) VALUE 5.
          05 G-X PIC X(4) VALUE 'QQQQ'.
       PROCEDURE DIVISION.
       MAIN-PARA.
           INITIALIZE GRP REPLACING ALPHABETIC BY 'A' NUMERIC-EDITED BY
               1
           DISPLAY '[' G-N '][' G-X ']'
           INITIALIZE GRP REPLACING NUMERIC BY 7 THEN TO DEFAULT
           DISPLAY '[' G-N '][' G-X ']'
           INITIALIZE GRP ALL TO VALUE
           DISPLAY '[' G-N '][' G-X ']'
           INITIALIZE GRP TO DEFAULT
           DISPLAY '[' G-N '][' G-X ']'
           INITIALIZE GRP NUMERIC TO VALUE
           DISPLAY '[' G-N '][' G-X ']'
           INITIALIZE GRP THEN REPLACING ALPHANUMERIC BY 'T'
           DISPLAY '[' G-N '][' G-X ']'
           INITIALIZE GRP WITH FILLER
           DISPLAY '[' G-N '][' G-X ']'
           STOP RUN.
