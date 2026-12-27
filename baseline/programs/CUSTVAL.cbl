       IDENTIFICATION DIVISION.
       PROGRAM-ID. CUSTVAL.
       AUTHOR. S MARCHETTI.
       DATE-WRITTEN. 06/12/94.
      ******************************************************************
      * EDIT RUN FOR NEW CUSTOMER RECORDS FROM THE BRANCH OFFICES.     *
      * GOOD RECORDS GO TO CUSTGOOD, BAD ONES ARE LISTED ON CUSTERR    *
      * WITH ONE LINE FOR EACH FIELD IN ERROR.                         *
      ******************************************************************
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT CUSTOMER-FILE ASSIGN TO 'custin.dat'
               ORGANIZATION IS LINE SEQUENTIAL
               FILE STATUS IS WS-CUST-STATUS.
           SELECT GOOD-FILE     ASSIGN TO 'custgood.dat'
               ORGANIZATION IS LINE SEQUENTIAL
               FILE STATUS IS WS-GOOD-STATUS.
           SELECT ERROR-REPORT  ASSIGN TO 'custerr.rpt'
               ORGANIZATION IS LINE SEQUENTIAL
               FILE STATUS IS WS-RPT-STATUS.
       DATA DIVISION.
       FILE SECTION.
       FD  CUSTOMER-FILE.
       01  CUSTOMER-RECORD.
           05  CR-BRANCH               PIC X(3).
           05  CR-CUST-NO              PIC X(6).
           05  CR-CUST-NO-N REDEFINES CR-CUST-NO
                                       PIC 9(6).
           05  CR-NAME                 PIC X(25).
           05  CR-TYPE                 PIC X.
               88  CR-PERSONAL                    VALUE 'P'.
               88  CR-BUSINESS                    VALUE 'B'.
               88  CR-GOVERNMENT                  VALUE 'G'.
               88  CR-TYPE-OK                     VALUE 'P' 'B' 'G'.
           05  CR-BIRTH-DATE.
               10  CR-BIRTH-YEAR       PIC 9(4).
               10  CR-BIRTH-MONTH      PIC 9(2).
                   88  CR-MONTH-OK                VALUE 1 THRU 12.
               10  CR-BIRTH-DAY        PIC 9(2).
           05  CR-CREDIT-LIMIT         PIC 9(7).
           05  CR-STATE                PIC XX.
           05  CR-PHONE                PIC X(12).
       FD  GOOD-FILE.
       01  GOOD-RECORD                 PIC X(64).
       FD  ERROR-REPORT.
       01  ERROR-LINE                  PIC X(80).

       WORKING-STORAGE SECTION.
       01  WS-FILE-STATUSES.
           05  WS-CUST-STATUS          PIC XX.
           05  WS-GOOD-STATUS          PIC XX.
           05  WS-RPT-STATUS           PIC XX.
       01  WS-SWITCHES.
           05  WS-EOF-SW               PIC X      VALUE 'N'.
               88  END-OF-CUSTOMERS               VALUE 'Y'.
           05  WS-ERROR-SW             PIC X      VALUE 'N'.
               88  RECORD-HAS-ERROR               VALUE 'Y'.
               88  RECORD-IS-CLEAN                VALUE 'N'.
       01  WS-COUNTERS                 COMP-3.
           05  WS-READ-CT              PIC S9(7)  VALUE +0.
           05  WS-GOOD-CT              PIC S9(7)  VALUE +0.
           05  WS-BAD-CT               PIC S9(7)  VALUE +0.
           05  WS-ERROR-CT             PIC S9(7)  VALUE +0.
       01  WS-MAX-DAY                  PIC 99.
       01  WS-ERROR-CODE               PIC 99.
       01  WS-DASH-COUNT               PIC 99.
       01  WS-MESSAGE-VALUES.
           05  FILLER  PIC X(30) VALUE 'CUSTOMER NUMBER NOT NUMERIC'.
           05  FILLER  PIC X(30) VALUE 'NAME MISSING'.
           05  FILLER  PIC X(30) VALUE 'CUSTOMER TYPE NOT P, B OR G'.
           05  FILLER  PIC X(30) VALUE 'BIRTH DATE INVALID'.
           05  FILLER  PIC X(30) VALUE 'CREDIT LIMIT NOT NUMERIC'.
           05  FILLER  PIC X(30) VALUE 'CREDIT LIMIT TOO HIGH FOR TYPE'.
           05  FILLER  PIC X(30) VALUE 'STATE CODE NOT ALPHABETIC'.
           05  FILLER  PIC X(30) VALUE 'PHONE NUMBER FORMAT'.
       01  WS-MESSAGE-TABLE REDEFINES WS-MESSAGE-VALUES.
           05  WS-MESSAGE              PIC X(30)  OCCURS 8 TIMES.
       01  WS-HEADING.
           05  FILLER                  PIC X(28)
               VALUE 'CUSTOMER EDIT RUN - ERRORS  '.
           05  FILLER                  PIC X(52)  VALUE SPACES.
       01  WS-ERR-DETAIL.
           05  ED-RECORD-NO            PIC ZZZ,ZZ9.
           05  FILLER                  PIC XX     VALUE SPACES.
           05  ED-BRANCH               PIC X(3).
           05  FILLER                  PIC XX     VALUE SPACES.
           05  ED-CUST-NO              PIC X(6).
           05  FILLER                  PIC XX     VALUE SPACES.
           05  ED-CODE                 PIC 99.
           05  FILLER                  PIC X      VALUE SPACE.
           05  ED-MESSAGE              PIC X(30).
           05  FILLER                  PIC X(25)  VALUE SPACES.
       01  WS-TOTAL-ED                 PIC ZZZ,ZZ9.

       PROCEDURE DIVISION.
       0000-MAINLINE.
           PERFORM 1000-INITIALIZE
           PERFORM 2000-EDIT-RECORD
               UNTIL END-OF-CUSTOMERS
           PERFORM 9000-TERMINATE
           STOP RUN.

       1000-INITIALIZE.
           OPEN INPUT CUSTOMER-FILE
           IF WS-CUST-STATUS NOT = '00'
               DISPLAY 'CUSTVAL: CANNOT OPEN INPUT, STATUS '
                       WS-CUST-STATUS
               MOVE 12 TO RETURN-CODE
               STOP RUN
           END-IF
           OPEN OUTPUT GOOD-FILE
           OPEN OUTPUT ERROR-REPORT
           WRITE ERROR-LINE FROM WS-HEADING
           MOVE SPACES TO ERROR-LINE
           WRITE ERROR-LINE
           PERFORM 8000-READ-CUSTOMER.

       2000-EDIT-RECORD.
           SET RECORD-IS-CLEAN TO TRUE
           IF CR-CUST-NO NOT NUMERIC
               MOVE 1 TO WS-ERROR-CODE
               PERFORM 7000-LOG-ERROR
           END-IF
           IF CR-NAME = SPACES
               MOVE 2 TO WS-ERROR-CODE
               PERFORM 7000-LOG-ERROR
           END-IF
           IF NOT CR-TYPE-OK
               MOVE 3 TO WS-ERROR-CODE
               PERFORM 7000-LOG-ERROR
           END-IF
           IF CR-PERSONAL
               PERFORM 2100-EDIT-BIRTH-DATE
           END-IF
           PERFORM 2200-EDIT-CREDIT-LIMIT
           IF CR-STATE NOT ALPHABETIC OR CR-STATE = SPACES
               MOVE 7 TO WS-ERROR-CODE
               PERFORM 7000-LOG-ERROR
           END-IF
           PERFORM 2300-EDIT-PHONE
           IF RECORD-HAS-ERROR
               ADD 1 TO WS-BAD-CT
           ELSE
               WRITE GOOD-RECORD FROM CUSTOMER-RECORD
               ADD 1 TO WS-GOOD-CT
           END-IF
           PERFORM 8000-READ-CUSTOMER.

       2100-EDIT-BIRTH-DATE.
           IF CR-BIRTH-DATE NOT NUMERIC
              OR NOT CR-MONTH-OK
              OR CR-BIRTH-YEAR < 1890
               MOVE 4 TO WS-ERROR-CODE
               PERFORM 7000-LOG-ERROR
           ELSE
               EVALUATE CR-BIRTH-MONTH
                   WHEN 2
                       MOVE 29 TO WS-MAX-DAY
                   WHEN 4
                   WHEN 6
                   WHEN 9
                   WHEN 11
                       MOVE 30 TO WS-MAX-DAY
                   WHEN OTHER
                       MOVE 31 TO WS-MAX-DAY
               END-EVALUATE
               IF CR-BIRTH-DAY = ZERO OR CR-BIRTH-DAY > WS-MAX-DAY
                   MOVE 4 TO WS-ERROR-CODE
                   PERFORM 7000-LOG-ERROR
               END-IF
           END-IF.

       2200-EDIT-CREDIT-LIMIT.
           IF CR-CREDIT-LIMIT NOT NUMERIC
               MOVE 5 TO WS-ERROR-CODE
               PERFORM 7000-LOG-ERROR
           ELSE
               EVALUATE TRUE
                   WHEN CR-PERSONAL AND CR-CREDIT-LIMIT > 50000
                   WHEN CR-BUSINESS AND CR-CREDIT-LIMIT > 1000000
                       MOVE 6 TO WS-ERROR-CODE
                       PERFORM 7000-LOG-ERROR
                   WHEN OTHER
                       CONTINUE
               END-EVALUATE
           END-IF.

      * PHONE IS OPTIONAL, BUT MUST BE 999-999-9999 WHEN GIVEN
       2300-EDIT-PHONE.
           IF CR-PHONE NOT = SPACES
               MOVE ZERO TO WS-DASH-COUNT
               INSPECT CR-PHONE TALLYING WS-DASH-COUNT FOR ALL '-'
               IF WS-DASH-COUNT NOT = 2
                  OR CR-PHONE (1:3) NOT NUMERIC
                  OR CR-PHONE (4:1) NOT = '-'
                  OR CR-PHONE (5:3) NOT NUMERIC
                  OR CR-PHONE (9:4) NOT NUMERIC
                   MOVE 8 TO WS-ERROR-CODE
                   PERFORM 7000-LOG-ERROR
               END-IF
           END-IF.

       7000-LOG-ERROR.
           SET RECORD-HAS-ERROR TO TRUE
           ADD 1 TO WS-ERROR-CT
           MOVE WS-READ-CT    TO ED-RECORD-NO
           MOVE CR-BRANCH     TO ED-BRANCH
           MOVE CR-CUST-NO    TO ED-CUST-NO
           MOVE WS-ERROR-CODE TO ED-CODE
           MOVE WS-MESSAGE (WS-ERROR-CODE) TO ED-MESSAGE
           WRITE ERROR-LINE FROM WS-ERR-DETAIL.

       8000-READ-CUSTOMER.
           READ CUSTOMER-FILE
               AT END
                   SET END-OF-CUSTOMERS TO TRUE
               NOT AT END
                   ADD 1 TO WS-READ-CT
           END-READ.

       9000-TERMINATE.
           CLOSE CUSTOMER-FILE GOOD-FILE ERROR-REPORT
           MOVE WS-READ-CT TO WS-TOTAL-ED
           DISPLAY 'CUSTVAL: RECORDS READ     ' WS-TOTAL-ED
           MOVE WS-GOOD-CT TO WS-TOTAL-ED
           DISPLAY 'CUSTVAL: RECORDS ACCEPTED ' WS-TOTAL-ED
           MOVE WS-BAD-CT TO WS-TOTAL-ED
           DISPLAY 'CUSTVAL: RECORDS REJECTED ' WS-TOTAL-ED
           MOVE WS-ERROR-CT TO WS-TOTAL-ED
           DISPLAY 'CUSTVAL: FIELD ERRORS     ' WS-TOTAL-ED
           IF WS-BAD-CT > ZERO
               MOVE 4 TO RETURN-CODE
           END-IF.
