       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S4-CONDITION-NAMES.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 G PIC 99 VALUE 15.
          88 G-LOW VALUE 1 THRU 10.
          88 G-MID VALUES ARE 11 THRU 20 30 40.
          88 G-ZERO VALUE ZERO.
       01 X PIC X(4) VALUE 'AB'.
          88 X-SET VALUE 'AB' 'CD'.
          88 X-RANGE VALUE 'B' THRU 'D'.
          88 X-BLANK VALUE SPACES.
       01 V PIC S9V9 VALUE -1.5.
          88 V-NEG VALUE -9.9 THRU -0.1.
          88 V-HALF VALUE 0.5.
       01 W PIC 9 VALUE 0.
          88 W-ON VALUE 1.
       PROCEDURE DIVISION.
       MAIN-PARA.
           IF G-MID DISPLAY 'G15 MID' END-IF
           IF NOT G-LOW DISPLAY 'G15 NOT LOW' END-IF
           MOVE 10 TO G
           IF G-LOW DISPLAY 'G10 LOW' END-IF
           MOVE 21 TO G
           IF G-MID DISPLAY 'G21 MID' ELSE DISPLAY 'G21 NONE' END-IF
           MOVE 40 TO G
           IF G-MID AND NOT G-ZERO DISPLAY 'G40 MID' END-IF
           SET G-MID TO TRUE
           DISPLAY '[' G ']'
           SET G-ZERO TO TRUE
           DISPLAY '[' G ']'
           IF X-SET DISPLAY 'X SET' END-IF
           MOVE 'CZZZ' TO X
           IF X-RANGE DISPLAY 'CZZZ RANGE' END-IF
           MOVE 'DA' TO X
           IF X-RANGE DISPLAY 'DA RANGE' ELSE DISPLAY 'DA NONE' END-IF
           SET X-SET TO TRUE
           DISPLAY '[' X ']'
           SET X-RANGE TO TRUE
           DISPLAY '[' X ']'
           SET X-BLANK TO TRUE
           DISPLAY '[' X ']'
           IF X-BLANK DISPLAY 'X BLANK' END-IF
           IF V-NEG DISPLAY 'V NEG' END-IF
           SET V-HALF W-ON G-LOW TO TRUE
           DISPLAY '[' V '][' W '][' G ']'
           SET V-NEG TO TRUE
           DISPLAY '[' V ']'
           STOP RUN.
