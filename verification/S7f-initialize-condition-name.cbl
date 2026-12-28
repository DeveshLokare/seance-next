       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S7F.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 GRP.
          05 G-N PIC 9(4) VALUE 5.
          05 G-X PIC X(4) VALUE 'QQQQ'.
             88 IS-Q VALUE 'QQQQ'.
       PROCEDURE DIVISION.
       MAIN-PARA.
           INITIALIZE IS-Q
           DISPLAY '[' G-N '][' G-X ']'
           STOP RUN.
