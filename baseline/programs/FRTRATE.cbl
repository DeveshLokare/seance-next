       IDENTIFICATION DIVISION.
       PROGRAM-ID.    FRTRATE.
       AUTHOR.        W C DUPREE.
       INSTALLATION.  BLUE HERON MOTOR FREIGHT.
       DATE-WRITTEN.  AUGUST 1986.
      ******************************************************************
      *  LTL FREIGHT RATING AND TRAILER MANIFEST                       *
      *                                                                *
      *  SHIPMENT CARDS ARRIVE IN TRAILER ORDER. EACH SHIPMENT IS      *
      *  RATED FROM THE ZONE / WEIGHT BREAK MATRIX. WHEN THE NEXT      *
      *  HIGHER BREAK GIVES A LOWER CHARGE THE SHIPMENT IS RATED       *
      *  'AS' THE HIGHER WEIGHT (DEFICIT WEIGHT RULE).                 *
      *                                                                *
      *  PARAMETER CARD COLUMN 11 = M PRINTS THE RATE MATRIX FIRST     *
      *                                                                *
      *  09/88  WCD  FUEL SURCHARGE FROM PARAMETER CARD                *
      *  03/91  TJN  RESIDENTIAL AND LIFTGATE CHARGES                  *
      ******************************************************************
       ENVIRONMENT DIVISION.
       CONFIGURATION SECTION.
       SOURCE-COMPUTER. NCR-9300.
       OBJECT-COMPUTER. NCR-9300.
       SPECIAL-NAMES.
           C01 IS NEXT-PAGE.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT PARM-FILE      ASSIGN TO 'FRTPARM'
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT SHIPMENT-FILE  ASSIGN TO 'SHIPMENT'
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT MANIFEST-FILE  ASSIGN TO 'MANIFEST'
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT FREIGHT-BILLS  ASSIGN TO 'FRTBILLS'
               ORGANIZATION IS LINE SEQUENTIAL.
       DATA DIVISION.
       FILE SECTION.
       FD  PARM-FILE
           LABEL RECORDS ARE STANDARD.
       01  PARM-REC.
           05  PR-SHIP-DATE            PIC 9(6).
           05  PR-FUEL-PERCENT         PIC 99V99.
           05  PR-MATRIX-OPTION        PIC X.
               88  PRINT-MATRIX-WANTED             VALUE 'M'.
       FD  SHIPMENT-FILE
           LABEL RECORDS ARE STANDARD.
       01  SHIPMENT-REC.
           05  SH-TRAILER              PIC X(5).
           05  SH-PRO-NUMBER           PIC 9(7).
           05  SH-CONSIGNEE            PIC X(22).
           05  SH-DEST-ZIP             PIC 9(5).
           05  SH-DEST-ZIP-X REDEFINES SH-DEST-ZIP.
               10  SH-ZIP-3            PIC 9(3).
               10  FILLER              PIC 99.
           05  SH-PIECES               PIC 9(4).
           05  SH-WEIGHT               PIC 9(5).
           05  SH-CLASS                PIC 9(3).
           05  SH-ACCESSORIAL          PIC X(3).
           05  SH-TERMS                PIC X.
               88  SH-PREPAID                      VALUE 'P'.
               88  SH-COLLECT                      VALUE 'C'.
       FD  MANIFEST-FILE
           LABEL RECORDS ARE OMITTED.
       01  MANIFEST-LINE               PIC X(120).
       FD  FREIGHT-BILLS
           LABEL RECORDS ARE STANDARD.
       01  FREIGHT-BILL-REC.
           05  FB-PRO-NUMBER           PIC 9(7).
           05  FB-TERMS                PIC X.
           05  FB-CHARGE               PIC 9(6)V99.
       WORKING-STORAGE SECTION.
       77  EOF-FLAG                    PIC 9        VALUE 0.
           88  NO-MORE-SHIPMENTS                    VALUE 1.
       77  ERROR-FLAG                  PIC 9        VALUE 0.
       77  ZONE-SUB                    PIC 99       COMP.
       77  BREAK-SUB                   PIC 99       COMP.
       77  RANGE-SUB                   PIC 99       COMP.
       77  ACC-SUB                     PIC 9        COMP.
       77  NEXT-BREAK                  PIC 99       COMP.
       77  LINE-COUNT                  PIC 99       COMP VALUE 99.
       77  PAGE-NO                     PIC 999      COMP VALUE 0.
       77  ERROR-COUNT                 PIC 9(4)     COMP VALUE 0.
       77  SAVE-TRAILER                PIC X(5)     VALUE SPACES.
       77  TRAILER-CAPACITY            PIC 9(5)     VALUE 44000.
      *
      *    DESTINATION ZIP RANGES (FIRST THREE DIGITS) AND ZONE
      *
       01  ZONE-RANGE-VALUES.
           05  FILLER                  PIC X(7)     VALUE '0101991'.
           05  FILLER                  PIC X(7)     VALUE '2002682'.
           05  FILLER                  PIC X(7)     VALUE '2703991'.
           05  FILLER                  PIC X(7)     VALUE '4005492'.
           05  FILLER                  PIC X(7)     VALUE '5506993'.
           05  FILLER                  PIC X(7)     VALUE '7008994'.
           05  FILLER                  PIC X(7)     VALUE '9009615'.
       01  ZONE-RANGES REDEFINES ZONE-RANGE-VALUES.
           05  ZONE-RANGE              OCCURS 7 TIMES.
               10  ZR-LOW              PIC 9(3).
               10  ZR-HIGH             PIC 9(3).
               10  ZR-ZONE             PIC 9.
      *
      *    RATE PER HUNDREDWEIGHT, ZONE BY WEIGHT BREAK
      *    UNDER 500, 500, 1000, 2000, 5000, 10000
      *
       01  RATE-VALUES.
           05  FILLER  PIC X(24)  VALUE '185015201260104008450610'.
           05  FILLER  PIC X(24)  VALUE '224018601540129010200755'.
           05  FILLER  PIC X(24)  VALUE '279023401950163013100980'.
           05  FILLER  PIC X(24)  VALUE '342028802415202016451240'.
           05  FILLER  PIC X(24)  VALUE '415035202960248020501575'.
       01  RATE-MATRIX REDEFINES RATE-VALUES.
           05  RATE-ZONE               OCCURS 5 TIMES.
               10  RATE-CWT            PIC 99V99    OCCURS 6 TIMES.
       01  BREAK-VALUES.
           05  FILLER                  PIC X(15)
               VALUE '000000050001000'.
           05  FILLER                  PIC X(15)
               VALUE '020000500010000'.
       01  BREAK-TABLE REDEFINES BREAK-VALUES.
           05  BREAK-WEIGHT            PIC 9(5)     OCCURS 6 TIMES.
       01  ZONE-MINIMUMS.
           05  FILLER                  PIC X(20)
               VALUE '04500525061507200880'.
       01  ZONE-MIN-TABLE REDEFINES ZONE-MINIMUMS.
           05  ZONE-MINIMUM            PIC 99V99    OCCURS 5 TIMES.
       01  RATING-WORK                 COMP-3.
           05  RATED-WEIGHT            PIC S9(5).
           05  APPLIED-RATE            PIC S9(3)V99.
           05  LINE-HAUL               PIC S9(6)V99.
           05  TRIAL-CHARGE            PIC S9(6)V99.
           05  CLASS-FACTOR            PIC S9V999.
           05  FUEL-CHARGE             PIC S9(5)V99.
           05  EXTRA-CHARGE            PIC S9(5)V99.
           05  TOTAL-CHARGE            PIC S9(6)V99.
       01  TRAILER-TOTALS              COMP-3.
           05  TT-SHIPMENTS            PIC S9(4)    VALUE ZERO.
           05  TT-PIECES               PIC S9(6)    VALUE ZERO.
           05  TT-WEIGHT               PIC S9(7)    VALUE ZERO.
           05  TT-CHARGES              PIC S9(7)V99 VALUE ZERO.
       01  RUN-TOTALS                  COMP-3.
           05  RT-SHIPMENTS            PIC S9(5)    VALUE ZERO.
           05  RT-WEIGHT               PIC S9(8)    VALUE ZERO.
           05  RT-PREPAID              PIC S9(8)V99 VALUE ZERO.
           05  RT-COLLECT              PIC S9(8)V99 VALUE ZERO.
       01  ZONE-TOTALS.
           05  ZT-ENTRY                OCCURS 5 TIMES.
               10  ZT-COUNT            PIC S9(5)    COMP-3.
               10  ZT-REVENUE          PIC S9(8)V99 COMP-3.
       01  TITLE-LINE.
           05  FILLER                  PIC X(30)
               VALUE 'BLUE HERON MOTOR FREIGHT      '.
           05  FILLER                  PIC X(17)
               VALUE 'MANIFEST TRAILER '.
           05  TI-TRAILER              PIC X(5).
           05  FILLER                  PIC X(10)    VALUE '   SHIPPED'.
           05  TI-DATE                 PIC Z9/99/99.
           05  FILLER                  PIC X(8)     VALUE '   PAGE '.
           05  TI-PAGE                 PIC ZZ9.
       01  CAPTION-LINE.
           05  FILLER                  PIC X(43)
               VALUE 'PRO NO   CONSIGNEE             ZIP   Z  PCS'.
           05  FILLER                  PIC X(31)
               VALUE ' WEIGHT  RATED   RATE LINE HAUL'.
           05  FILLER                  PIC X(24)
               VALUE '   FUEL   EXTRA    TOTAL'.
       01  SHIPMENT-LINE.
           05  SL-PRO-NUMBER           PIC 9(7).
           05  FILLER                  PIC XX       VALUE SPACES.
           05  SL-CONSIGNEE            PIC X(22).
           05  SL-ZIP                  PIC 9(5).
           05  FILLER                  PIC X        VALUE SPACE.
           05  SL-ZONE                 PIC 9.
           05  SL-PIECES               PIC Z,ZZ9.
           05  SL-WEIGHT               PIC ZZZ,ZZ9.
           05  SL-RATED-WEIGHT         PIC ZZZ,ZZ9.
           05  SL-RATE                 PIC ZZZ9.99.
           05  SL-LINE-HAUL            PIC ZZZ,ZZ9.99.
           05  SL-FUEL                 PIC ZZZ9.99.
           05  SL-EXTRA                PIC ZZZZ9.99.
           05  SL-TOTAL                PIC ZZ,ZZ9.99.
           05  SL-TERMS                PIC BX.
       01  TRAILER-LINE.
           05  FILLER                  PIC X(9)     VALUE SPACES.
           05  FILLER                  PIC X(14)
               VALUE 'TRAILER TOTAL '.
           05  TR-SHIPMENTS            PIC ZZZ9.
           05  FILLER                  PIC X(10)    VALUE ' SHIPMENTS'.
           05  TR-PIECES               PIC ZZ,ZZ9.
           05  TR-WEIGHT               PIC ZZZ,ZZ9.
           05  FILLER                  PIC X(32)    VALUE SPACES.
           05  TR-CHARGES              PIC ZZZZ,ZZ9.99.
           05  TR-NOTE                 PIC X(20).
       01  MATRIX-LINE.
           05  ML-CAPTION              PIC X(6)     VALUE '  ZONE'.
           05  ML-ZONE                 PIC Z9.
           05  ML-RATE                 PIC ZZZZ9.99 OCCURS 6 TIMES.
       01  ZONE-LINE.
           05  FILLER                  PIC X(6)     VALUE '  ZONE'.
           05  ZL-ZONE                 PIC Z9.
           05  ZL-COUNT                PIC ZZ,ZZ9.
           05  FILLER                  PIC X(12)
               VALUE ' SHIPMENTS  '.
           05  ZL-REVENUE              PIC Z,ZZZ,ZZ9.99.
       PROCEDURE DIVISION.
       MAIN-ROUTINE SECTION.
       START-RUN.
           OPEN INPUT PARM-FILE SHIPMENT-FILE.
           OPEN OUTPUT MANIFEST-FILE FREIGHT-BILLS.
           READ PARM-FILE
               AT END DISPLAY 'FRTRATE - NO PARAMETER CARD'
                      GO TO STOP-RUN.
           MOVE PR-SHIP-DATE TO TI-DATE.
           PERFORM CLEAR-ZONE-TOTAL
               VARYING ZONE-SUB FROM 1 BY 1 UNTIL ZONE-SUB > 5.
           IF PRINT-MATRIX-WANTED
               PERFORM PRINT-MATRIX.
           PERFORM READ-SHIPMENT.
           MOVE SH-TRAILER TO SAVE-TRAILER.
           PERFORM RATE-AND-PRINT UNTIL NO-MORE-SHIPMENTS.
           IF TT-SHIPMENTS > ZERO
               PERFORM TRAILER-BREAK.
           PERFORM RUN-SUMMARY.
       STOP-RUN.
           CLOSE PARM-FILE SHIPMENT-FILE MANIFEST-FILE FREIGHT-BILLS.
           STOP RUN.
      *
       RATE-AND-PRINT SECTION.
       NEXT-SHIPMENT.
           IF SH-TRAILER NOT = SAVE-TRAILER
               PERFORM TRAILER-BREAK
               MOVE SH-TRAILER TO SAVE-TRAILER.
           MOVE 0 TO ERROR-FLAG.
           PERFORM FIND-ZONE.
           IF ERROR-FLAG = 1
               DISPLAY 'FRTRATE - NO SERVICE TO ZIP ' SH-DEST-ZIP
                       ' PRO ' SH-PRO-NUMBER
               ADD 1 TO ERROR-COUNT
               GO TO GET-NEXT.
           IF SH-WEIGHT = ZERO OR SH-WEIGHT > TRAILER-CAPACITY
               DISPLAY 'FRTRATE - WEIGHT ' SH-WEIGHT
                       ' NOT ACCEPTED PRO ' SH-PRO-NUMBER
               ADD 1 TO ERROR-COUNT
               GO TO GET-NEXT.
           PERFORM COMPUTE-CHARGES.
           PERFORM PRINT-SHIPMENT.
       GET-NEXT.
           PERFORM READ-SHIPMENT.
      *
       FIND-ZONE SECTION.
       FIND-ZONE-START.
           MOVE 1 TO RANGE-SUB.
       FIND-ZONE-LOOP.
           IF RANGE-SUB > 7
               MOVE 1 TO ERROR-FLAG
               GO TO FIND-ZONE-EXIT.
           IF SH-ZIP-3 NOT < ZR-LOW (RANGE-SUB)
              AND SH-ZIP-3 NOT > ZR-HIGH (RANGE-SUB)
               MOVE ZR-ZONE (RANGE-SUB) TO ZONE-SUB
               GO TO FIND-ZONE-EXIT.
           ADD 1 TO RANGE-SUB.
           GO TO FIND-ZONE-LOOP.
       FIND-ZONE-EXIT.
           EXIT.
      *
       COMPUTE-CHARGES SECTION.
       FIND-BREAK.
           MOVE 6 TO BREAK-SUB.
       FIND-BREAK-LOOP.
           IF SH-WEIGHT < BREAK-WEIGHT (BREAK-SUB)
               SUBTRACT 1 FROM BREAK-SUB
               GO TO FIND-BREAK-LOOP.
           MOVE SH-WEIGHT TO RATED-WEIGHT.
           MOVE RATE-CWT (ZONE-SUB, BREAK-SUB) TO APPLIED-RATE.
           COMPUTE LINE-HAUL ROUNDED =
               RATED-WEIGHT * APPLIED-RATE / 100.
       CHECK-DEFICIT.
           IF BREAK-SUB = 6
               GO TO CLASS-ADJUST.
           ADD 1 BREAK-SUB GIVING NEXT-BREAK.
           COMPUTE TRIAL-CHARGE ROUNDED = BREAK-WEIGHT (NEXT-BREAK)
               * RATE-CWT (ZONE-SUB, NEXT-BREAK) / 100.
           IF TRIAL-CHARGE < LINE-HAUL
               MOVE BREAK-WEIGHT (NEXT-BREAK) TO RATED-WEIGHT
               MOVE RATE-CWT (ZONE-SUB, NEXT-BREAK) TO APPLIED-RATE
               MOVE TRIAL-CHARGE TO LINE-HAUL.
       CLASS-ADJUST.
           MOVE 1.000 TO CLASS-FACTOR.
           IF SH-CLASS < 70
               MOVE .850 TO CLASS-FACTOR.
           IF SH-CLASS > 100
               MOVE 1.250 TO CLASS-FACTOR.
           IF SH-CLASS > 200
               MOVE 1.900 TO CLASS-FACTOR.
           MULTIPLY CLASS-FACTOR BY LINE-HAUL ROUNDED.
           IF LINE-HAUL < ZONE-MINIMUM (ZONE-SUB)
               MOVE ZONE-MINIMUM (ZONE-SUB) TO LINE-HAUL.
       ADD-EXTRAS.
           COMPUTE FUEL-CHARGE ROUNDED =
               LINE-HAUL * PR-FUEL-PERCENT / 100.
           MOVE ZERO TO EXTRA-CHARGE.
      *    ACCESSORIAL CODES - R RESIDENTIAL, L LIFTGATE, A APPOINTMENT
           MOVE ZERO TO ACC-SUB.
           INSPECT SH-ACCESSORIAL TALLYING ACC-SUB FOR ALL 'R'.
           IF ACC-SUB > 0
               ADD 35.00 TO EXTRA-CHARGE.
           MOVE ZERO TO ACC-SUB.
           INSPECT SH-ACCESSORIAL TALLYING ACC-SUB FOR ALL 'L'.
           IF ACC-SUB > 0
               ADD 42.50 TO EXTRA-CHARGE.
           MOVE ZERO TO ACC-SUB.
           INSPECT SH-ACCESSORIAL TALLYING ACC-SUB FOR ALL 'A'.
           IF ACC-SUB > 0
               ADD 18.00 TO EXTRA-CHARGE.
           ADD LINE-HAUL FUEL-CHARGE EXTRA-CHARGE GIVING TOTAL-CHARGE.
      *
       PRINT-SHIPMENT SECTION.
       PRINT-SHIPMENT-START.
           IF LINE-COUNT > 50
               PERFORM MANIFEST-HEADINGS.
           MOVE SH-PRO-NUMBER TO SL-PRO-NUMBER FB-PRO-NUMBER.
           MOVE SH-CONSIGNEE TO SL-CONSIGNEE.
           MOVE SH-DEST-ZIP TO SL-ZIP.
           MOVE ZONE-SUB TO SL-ZONE.
           MOVE SH-PIECES TO SL-PIECES.
           MOVE SH-WEIGHT TO SL-WEIGHT.
           MOVE RATED-WEIGHT TO SL-RATED-WEIGHT.
           MOVE APPLIED-RATE TO SL-RATE.
           MOVE LINE-HAUL TO SL-LINE-HAUL.
           MOVE FUEL-CHARGE TO SL-FUEL.
           MOVE EXTRA-CHARGE TO SL-EXTRA.
           MOVE TOTAL-CHARGE TO SL-TOTAL FB-CHARGE.
           MOVE SH-TERMS TO SL-TERMS FB-TERMS.
           WRITE MANIFEST-LINE FROM SHIPMENT-LINE
               AFTER ADVANCING 1 LINE.
           ADD 1 TO LINE-COUNT.
           WRITE FREIGHT-BILL-REC.
           ADD 1 TO TT-SHIPMENTS ZT-COUNT (ZONE-SUB).
           ADD SH-PIECES TO TT-PIECES.
           ADD SH-WEIGHT TO TT-WEIGHT.
           ADD TOTAL-CHARGE TO TT-CHARGES ZT-REVENUE (ZONE-SUB).
           IF SH-COLLECT
               ADD TOTAL-CHARGE TO RT-COLLECT
           ELSE
               ADD TOTAL-CHARGE TO RT-PREPAID.
      *
       SUPPORT-ROUTINES SECTION.
       READ-SHIPMENT.
           READ SHIPMENT-FILE
               AT END MOVE 1 TO EOF-FLAG.
       CLEAR-ZONE-TOTAL.
           MOVE ZERO TO ZT-COUNT (ZONE-SUB) ZT-REVENUE (ZONE-SUB).
       MANIFEST-HEADINGS.
           ADD 1 TO PAGE-NO.
           MOVE PAGE-NO TO TI-PAGE.
           MOVE SAVE-TRAILER TO TI-TRAILER.
           WRITE MANIFEST-LINE FROM TITLE-LINE
               AFTER ADVANCING NEXT-PAGE.
           WRITE MANIFEST-LINE FROM CAPTION-LINE
               AFTER ADVANCING 2 LINES.
           MOVE 3 TO LINE-COUNT.
       TRAILER-BREAK.
           MOVE TT-SHIPMENTS TO TR-SHIPMENTS.
           MOVE TT-PIECES TO TR-PIECES.
           MOVE TT-WEIGHT TO TR-WEIGHT.
           MOVE TT-CHARGES TO TR-CHARGES.
           MOVE SPACES TO TR-NOTE.
           IF TT-WEIGHT > TRAILER-CAPACITY
               MOVE '  *** OVERWEIGHT' TO TR-NOTE
               DISPLAY 'FRTRATE - TRAILER OVERWEIGHT ' SAVE-TRAILER.
           WRITE MANIFEST-LINE FROM TRAILER-LINE
               AFTER ADVANCING 2 LINES.
           ADD TT-SHIPMENTS TO RT-SHIPMENTS.
           ADD TT-WEIGHT TO RT-WEIGHT.
           MOVE ZERO TO TT-SHIPMENTS TT-PIECES TT-WEIGHT TT-CHARGES.
           MOVE 99 TO LINE-COUNT.
       PRINT-MATRIX.
           PERFORM PRINT-MATRIX-ROW
               VARYING ZONE-SUB FROM 1 BY 1 UNTIL ZONE-SUB > 5.
       PRINT-MATRIX-ROW.
           MOVE ZONE-SUB TO ML-ZONE.
           PERFORM MOVE-MATRIX-RATE
               VARYING BREAK-SUB FROM 1 BY 1 UNTIL BREAK-SUB > 6.
           WRITE MANIFEST-LINE FROM MATRIX-LINE
               AFTER ADVANCING 1 LINE.
       MOVE-MATRIX-RATE.
           MOVE RATE-CWT (ZONE-SUB, BREAK-SUB) TO ML-RATE (BREAK-SUB).
       RUN-SUMMARY.
           MOVE SPACES TO MANIFEST-LINE.
           WRITE MANIFEST-LINE AFTER ADVANCING NEXT-PAGE.
           PERFORM PRINT-ZONE-TOTAL
               VARYING ZONE-SUB FROM 1 BY 1 UNTIL ZONE-SUB > 5.
           DISPLAY 'FRTRATE - SHIPMENTS RATED ' RT-SHIPMENTS.
           DISPLAY 'FRTRATE - TOTAL WEIGHT    ' RT-WEIGHT.
           DISPLAY 'FRTRATE - ERRORS          ' ERROR-COUNT.
           MOVE RT-PREPAID TO ZL-REVENUE.
           DISPLAY 'FRTRATE - PREPAID CHARGES ' ZL-REVENUE.
           MOVE RT-COLLECT TO ZL-REVENUE.
           DISPLAY 'FRTRATE - COLLECT CHARGES ' ZL-REVENUE.
       PRINT-ZONE-TOTAL.
           MOVE ZONE-SUB TO ZL-ZONE.
           MOVE ZT-COUNT (ZONE-SUB) TO ZL-COUNT.
           MOVE ZT-REVENUE (ZONE-SUB) TO ZL-REVENUE.
           WRITE MANIFEST-LINE FROM ZONE-LINE
               AFTER ADVANCING 1 LINE.
