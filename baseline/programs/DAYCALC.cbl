       IDENTIFICATION DIVISION.
       PROGRAM-ID. DAYCALC.
       AUTHOR. M LINDQVIST.
      ******************************************************************
      * SUBPROGRAM - CHECKS A DATE (CCYYMMDD) AND RETURNS A RUNNING    *
      * DAY NUMBER, SO THE CALLER CAN SUBTRACT ONE DATE FROM ANOTHER.  *
      * RETURN CODE  0 = DATE OK   1 = NOT NUMERIC   2 = NOT A DATE    *
      * CALLED BY ARAGING.                                             *
      ******************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-MONTH-TABLE.
           05  FILLER                  PIC X(24)
               VALUE '312831303130313130313031'.
       01  WS-MONTH-DAYS REDEFINES WS-MONTH-TABLE.
           05  WS-DAYS-IN              PIC 99   OCCURS 12 TIMES.
       01  WS-WORK.
           05  WS-QUOT                 PIC S9(5)  COMP.
           05  WS-REM-4                PIC S9(3)  COMP.
           05  WS-REM-100              PIC S9(3)  COMP.
           05  WS-REM-400              PIC S9(3)  COMP.
           05  WS-PRIOR-YEAR           PIC S9(5)  COMP.
           05  WS-SUB                  PIC S9(3)  COMP.
       LINKAGE SECTION.
       01  LK-DATE.
           05  LK-YEAR                 PIC 9(4).
           05  LK-MONTH                PIC 99.
           05  LK-DAY                  PIC 99.
       01  LK-DAY-NUMBER               PIC S9(7)  COMP-3.
       01  LK-RETURN-CODE              PIC 9.
       PROCEDURE DIVISION USING LK-DATE LK-DAY-NUMBER LK-RETURN-CODE.
       000-MAIN.
           MOVE ZERO TO LK-DAY-NUMBER LK-RETURN-CODE.
           IF LK-DATE NOT NUMERIC
               MOVE 1 TO LK-RETURN-CODE
               GO TO 000-EXIT.
           IF LK-MONTH < 1 OR LK-MONTH > 12 OR LK-YEAR < 1900
               MOVE 2 TO LK-RETURN-CODE
               GO TO 000-EXIT.
           PERFORM 100-SET-FEBRUARY.
           IF LK-DAY < 1 OR LK-DAY > WS-DAYS-IN (LK-MONTH)
               MOVE 2 TO LK-RETURN-CODE
               GO TO 000-EXIT.
           PERFORM 200-COMPUTE-DAY.
       000-EXIT.
           EXIT PROGRAM.

       100-SET-FEBRUARY.
           MOVE 28 TO WS-DAYS-IN (2).
           DIVIDE LK-YEAR BY 4   GIVING WS-QUOT REMAINDER WS-REM-4.
           DIVIDE LK-YEAR BY 100 GIVING WS-QUOT REMAINDER WS-REM-100.
           DIVIDE LK-YEAR BY 400 GIVING WS-QUOT REMAINDER WS-REM-400.
           IF (WS-REM-4 = 0 AND WS-REM-100 NOT = 0) OR WS-REM-400 = 0
               MOVE 29 TO WS-DAYS-IN (2).

       200-COMPUTE-DAY.
           SUBTRACT 1 FROM LK-YEAR GIVING WS-PRIOR-YEAR.
           COMPUTE LK-DAY-NUMBER = WS-PRIOR-YEAR * 365 + LK-DAY.
           DIVIDE WS-PRIOR-YEAR BY 4 GIVING WS-QUOT.
           ADD WS-QUOT TO LK-DAY-NUMBER.
           DIVIDE WS-PRIOR-YEAR BY 100 GIVING WS-QUOT.
           SUBTRACT WS-QUOT FROM LK-DAY-NUMBER.
           DIVIDE WS-PRIOR-YEAR BY 400 GIVING WS-QUOT.
           ADD WS-QUOT TO LK-DAY-NUMBER.
           PERFORM VARYING WS-SUB FROM 1 BY 1
                   UNTIL WS-SUB NOT < LK-MONTH
               ADD WS-DAYS-IN (WS-SUB) TO LK-DAY-NUMBER
           END-PERFORM.
