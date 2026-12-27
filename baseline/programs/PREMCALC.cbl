       IDENTIFICATION DIVISION.
       PROGRAM-ID. PREMCALC.
       AUTHOR. L FENWICK.
       DATE-WRITTEN. 09/20/91.
      ******************************************************************
      * PERSONAL AUTO - SIX MONTH PREMIUM CALCULATION                  *
      *                                                                *
      *   RATEFILE  TERRITORY BASE RATES, ASCENDING TERRITORY          *
      *   POLICYIN  POLICIES TO RATE                                   *
      *   PREMOUT   POLICY NUMBER AND PREMIUM FOR BILLING              *
      *   PREMRPT   RATING WORKSHEET                                   *
      *                                                                *
      * 91-09-20 LF  ORIGINAL                                          *
      * 93-02-11 LF  MULTI-CAR DISCOUNT                                *
      * 96-07-30 GW  MINIMUM PREMIUM                                   *
      ******************************************************************
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT RATE-FILE    ASSIGN TO RATEFILE
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT POLICY-FILE  ASSIGN TO POLICYIN
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT PREMIUM-FILE ASSIGN TO PREMOUT
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT WORKSHEET    ASSIGN TO PREMRPT
               ORGANIZATION IS LINE SEQUENTIAL.
       DATA DIVISION.
       FILE SECTION.
       FD  RATE-FILE.
       01  RATE-RECORD.
           05  RR-TERRITORY            PIC X(3).
           05  RR-LIABILITY-BASE       PIC 9(4)V99.
           05  RR-PHYSICAL-RATE        PIC 9V9(4).
       FD  POLICY-FILE.
       01  POLICY-RECORD.
           COPY POLREC.
       FD  PREMIUM-FILE.
       01  PREMIUM-RECORD.
           05  PM-POLICY-NO            PIC X(8).
           05  PM-PREMIUM              PIC 9(6)V99.
       FD  WORKSHEET.
       01  WORKSHEET-LINE              PIC X(100).
       WORKING-STORAGE SECTION.
       01  WS-SWITCHES.
           05  WS-RATE-EOF             PIC X       VALUE 'N'.
               88  NO-MORE-RATES                   VALUE 'Y'.
           05  WS-POLICY-EOF           PIC X       VALUE 'N'.
               88  NO-MORE-POLICIES                VALUE 'Y'.
           05  WS-RATED-SW             PIC X.
               88  POLICY-RATED                    VALUE 'Y'.
               88  POLICY-NOT-RATED                VALUE 'N'.
       01  WS-RATE-COUNT               PIC S9(4)   COMP VALUE ZERO.
       01  WS-TERRITORY-TABLE.
           05  WS-TERR-ENTRY OCCURS 1 TO 50 TIMES
                   DEPENDING ON WS-RATE-COUNT
                   ASCENDING KEY IS WT-TERRITORY
                   INDEXED BY TERR-IX.
               10  WT-TERRITORY        PIC X(3).
               10  WT-LIABILITY-BASE   PIC 9(4)V99  COMP-3.
               10  WT-PHYSICAL-RATE    PIC 9V9(4)   COMP-3.
      *    AGE BAND UPPER LIMIT AND FACTOR
       01  WS-AGE-VALUES.
           05  FILLER                  PIC X(5)    VALUE '20210'.
           05  FILLER                  PIC X(5)    VALUE '24165'.
           05  FILLER                  PIC X(5)    VALUE '29120'.
           05  FILLER                  PIC X(5)    VALUE '64100'.
           05  FILLER                  PIC X(5)    VALUE '74110'.
           05  FILLER                  PIC X(5)    VALUE '99135'.
       01  WS-AGE-TABLE REDEFINES WS-AGE-VALUES.
           05  WS-AGE-ENTRY OCCURS 6 TIMES INDEXED BY AGE-IX.
               10  WA-MAX-AGE          PIC 99.
               10  WA-FACTOR           PIC 9V99.
      *    VEHICLE CLASS AND FACTOR
       01  WS-CLASS-VALUES.
           05  FILLER                  PIC X(5)    VALUE 'CP095'.
           05  FILLER                  PIC X(5)    VALUE 'SD100'.
           05  FILLER                  PIC X(5)    VALUE 'SP160'.
           05  FILLER                  PIC X(5)    VALUE 'TR110'.
           05  FILLER                  PIC X(5)    VALUE 'VN105'.
       01  WS-CLASS-TABLE REDEFINES WS-CLASS-VALUES.
           05  WS-CLASS-ENTRY OCCURS 5 TIMES INDEXED BY CLASS-IX.
               10  WC-CLASS            PIC XX.
               10  WC-FACTOR           PIC 9V99.
       01  WS-RATING-WORK              COMP-3.
           05  WS-AGE-FACTOR           PIC 9V99.
           05  WS-CLASS-FACTOR         PIC 9V99.
           05  WS-RECORD-FACTOR        PIC 9V99.
           05  WS-LIABILITY-PREM       PIC S9(6)V99.
           05  WS-PHYSICAL-PREM        PIC S9(6)V99.
           05  WS-TOTAL-PREM           PIC S9(6)V99.
           05  WS-DISCOUNT             PIC S9(6)V99.
       01  WS-MINIMUM-PREMIUM          PIC 9(4)V99  VALUE 125.00.
       01  WS-TOTALS                   COMP-3.
           05  WS-POLICIES-READ        PIC S9(7)    VALUE ZERO.
           05  WS-POLICIES-RATED       PIC S9(7)    VALUE ZERO.
           05  WS-GRAND-PREMIUM        PIC S9(9)V99 VALUE ZERO.
       01  WS-REASON                   PIC X(24).
       01  WS-WORKSHEET-DETAIL.
           05  WD-POLICY-NO            PIC X(8).
           05  FILLER                  PIC XX      VALUE SPACES.
           05  WD-NAME                 PIC X(22).
           05  FILLER                  PIC XX      VALUE SPACES.
           05  WD-AMOUNTS.
               10  WD-LIABILITY        PIC ZZ,ZZ9.99.
               10  FILLER              PIC XX.
               10  WD-PHYSICAL         PIC ZZ,ZZ9.99.
               10  FILLER              PIC XX.
               10  WD-DISCOUNT         PIC ZZ,ZZ9.99-.
               10  FILLER              PIC XX.
               10  WD-TOTAL            PIC ZZ,ZZ9.99.
           05  WD-REASON-AREA REDEFINES WD-AMOUNTS.
               10  WD-REASON           PIC X(24).
               10  FILLER              PIC X(19).
       01  WS-COUNT-ED                 PIC ZZZ,ZZ9.
       01  WS-MONEY-ED                 PIC Z,ZZZ,ZZ9.99.

       PROCEDURE DIVISION.
       A000-MAIN.
           PERFORM B000-LOAD-RATES
           OPEN INPUT  POLICY-FILE
                OUTPUT PREMIUM-FILE WORKSHEET
           MOVE 'POLICY    INSURED                   LIABILITY   PHYSICA
      -        'L    DISCOUNT       TOTAL' TO WORKSHEET-LINE
           WRITE WORKSHEET-LINE
           PERFORM Z100-READ-POLICY
           PERFORM C000-RATE-POLICY
               UNTIL NO-MORE-POLICIES
           PERFORM D000-WRAP-UP
           STOP RUN.

       B000-LOAD-RATES.
           OPEN INPUT RATE-FILE
           PERFORM UNTIL NO-MORE-RATES
               READ RATE-FILE
                   AT END
                       SET NO-MORE-RATES TO TRUE
                   NOT AT END
                       ADD 1 TO WS-RATE-COUNT
                       SET TERR-IX TO WS-RATE-COUNT
                       MOVE RR-TERRITORY TO WT-TERRITORY (TERR-IX)
                       MOVE RR-LIABILITY-BASE
                                    TO WT-LIABILITY-BASE (TERR-IX)
                       MOVE RR-PHYSICAL-RATE
                                    TO WT-PHYSICAL-RATE (TERR-IX)
               END-READ
           END-PERFORM
           CLOSE RATE-FILE.

       C000-RATE-POLICY.
           SET POLICY-RATED TO TRUE
           PERFORM C100-FIND-FACTORS
           MOVE PR-POLICY-NO    TO WD-POLICY-NO
           MOVE PR-INSURED-NAME TO WD-NAME
           MOVE SPACES          TO WD-AMOUNTS
           IF POLICY-RATED
               PERFORM C200-COMPUTE-PREMIUM
               PERFORM C300-WRITE-PREMIUM
           ELSE
               MOVE WS-REASON TO WD-REASON
           END-IF
           WRITE WORKSHEET-LINE FROM WS-WORKSHEET-DETAIL
           PERFORM Z100-READ-POLICY.

       C100-FIND-FACTORS.
           SEARCH ALL WS-TERR-ENTRY
               AT END
                   SET POLICY-NOT-RATED TO TRUE
                   MOVE '** TERRITORY NOT FOUND' TO WS-REASON
               WHEN WT-TERRITORY (TERR-IX) = PR-TERRITORY
                   CONTINUE
           END-SEARCH
           SET CLASS-IX TO 1
           SEARCH WS-CLASS-ENTRY
               AT END
                   SET POLICY-NOT-RATED TO TRUE
                   MOVE '** VEHICLE CLASS UNKNOWN' TO WS-REASON
               WHEN WC-CLASS (CLASS-IX) = PR-VEHICLE-CLASS
                   MOVE WC-FACTOR (CLASS-IX) TO WS-CLASS-FACTOR
           END-SEARCH
           SET AGE-IX TO 1
           SEARCH WS-AGE-ENTRY
               WHEN PR-DRIVER-AGE NOT > WA-MAX-AGE (AGE-IX)
                   MOVE WA-FACTOR (AGE-IX) TO WS-AGE-FACTOR
           END-SEARCH
           COMPUTE WS-RECORD-FACTOR =
               1 + PR-ACCIDENTS * .30 + PR-VIOLATIONS * .15.

       C200-COMPUTE-PREMIUM.
           COMPUTE WS-LIABILITY-PREM ROUNDED =
               WT-LIABILITY-BASE (TERR-IX) * WS-AGE-FACTOR
               * WS-RECORD-FACTOR
           IF PR-FULL-COVERAGE
               COMPUTE WS-PHYSICAL-PREM ROUNDED =
                   PR-VEHICLE-VALUE * WT-PHYSICAL-RATE (TERR-IX)
                   * WS-CLASS-FACTOR * WS-RECORD-FACTOR
           ELSE
               MOVE ZERO TO WS-PHYSICAL-PREM
           END-IF
           ADD WS-LIABILITY-PREM WS-PHYSICAL-PREM GIVING WS-TOTAL-PREM
           MOVE ZERO TO WS-DISCOUNT
           IF PR-HAS-MULTI-CAR
               COMPUTE WS-DISCOUNT ROUNDED = WS-TOTAL-PREM * .10
               SUBTRACT WS-DISCOUNT FROM WS-TOTAL-PREM
           END-IF
           IF WS-TOTAL-PREM < WS-MINIMUM-PREMIUM
               MOVE WS-MINIMUM-PREMIUM TO WS-TOTAL-PREM
           END-IF.

       C300-WRITE-PREMIUM.
           MOVE PR-POLICY-NO      TO PM-POLICY-NO
           MOVE WS-TOTAL-PREM     TO PM-PREMIUM
           WRITE PREMIUM-RECORD
           MOVE WS-LIABILITY-PREM TO WD-LIABILITY
           MOVE WS-PHYSICAL-PREM  TO WD-PHYSICAL
           COMPUTE WD-DISCOUNT = 0 - WS-DISCOUNT
           MOVE WS-TOTAL-PREM     TO WD-TOTAL
           ADD 1                  TO WS-POLICIES-RATED
           ADD WS-TOTAL-PREM      TO WS-GRAND-PREMIUM.

       D000-WRAP-UP.
           CLOSE POLICY-FILE PREMIUM-FILE WORKSHEET
           MOVE WS-RATE-COUNT TO WS-COUNT-ED
           DISPLAY 'TERRITORY RATES LOADED ' WS-COUNT-ED
           MOVE WS-POLICIES-READ TO WS-COUNT-ED
           DISPLAY 'POLICIES READ          ' WS-COUNT-ED
           MOVE WS-POLICIES-RATED TO WS-COUNT-ED
           DISPLAY 'POLICIES RATED         ' WS-COUNT-ED
           MOVE WS-GRAND-PREMIUM TO WS-MONEY-ED
           DISPLAY 'TOTAL PREMIUM     ' WS-MONEY-ED.

       Z100-READ-POLICY.
           READ POLICY-FILE
               AT END
                   SET NO-MORE-POLICIES TO TRUE
               NOT AT END
                   ADD 1 TO WS-POLICIES-READ
           END-READ.
