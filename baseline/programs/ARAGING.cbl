       IDENTIFICATION DIVISION.
       PROGRAM-ID. ARAGING.
       AUTHOR. M LINDQVIST.
       DATE-WRITTEN. 04/02/97.
      ******************************************************************
      * ACCOUNTS RECEIVABLE - AGED TRIAL BALANCE                       *
      *                                                                *
      * THE FIRST RECORD OF THE CONTROL FILE HOLDS THE AS-OF DATE.     *
      * OPEN ITEMS ARE IN CUSTOMER NUMBER SEQUENCE. EACH ITEM GOES TO  *
      * ONE OF FIVE COLUMNS BY DAYS PAST DUE.                          *
      * CALLS DAYCALC FOR DATE CHECKING AND DAY NUMBERS.               *
      *                                                                *
      * 04/97 ML  NEW                                                  *
      * 08/98 ML  YEAR 2000 - FOUR DIGIT YEARS THROUGHOUT              *
      ******************************************************************
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT CONTROL-FILE   ASSIGN TO 'CONTROL.DAT'
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT OPEN-ITEM-FILE ASSIGN TO 'OPENITEM.DAT'
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT AGING-REPORT   ASSIGN TO 'AGING.RPT'
               ORGANIZATION IS LINE SEQUENTIAL.
       DATA DIVISION.
       FILE SECTION.
       FD  CONTROL-FILE.
       01  CONTROL-RECORD.
           05  CT-AS-OF-DATE           PIC X(8).
       FD  OPEN-ITEM-FILE.
       01  OPEN-ITEM.
           05  OI-CUSTOMER             PIC 9(5).
           05  OI-CUST-NAME            PIC X(22).
           05  OI-INVOICE              PIC X(7).
           05  OI-DUE-DATE             PIC X(8).
           05  OI-AMOUNT               PIC S9(7)V99.
       FD  AGING-REPORT.
       01  REPORT-LINE                 PIC X(120).
       WORKING-STORAGE SECTION.
       01  WS-FLAGS.
           05  WS-ITEM-EOF             PIC X        VALUE 'N'.
               88  ITEM-EOF                         VALUE 'Y'.
       01  WS-CALL-AREA.
           05  WS-CALL-DATE            PIC X(8).
           05  WS-DAY-NUMBER           PIC S9(7)    COMP-3.
           05  WS-DATE-RC              PIC 9.
       01  WS-AS-OF-DAY                PIC S9(7)    COMP-3.
       01  WS-DAYS-PAST                PIC S9(7)    COMP-3.
       01  WS-COL                      PIC S9(4)    COMP.
       01  WS-SAVE-CUSTOMER            PIC 9(5).
       01  WS-SAVE-NAME                PIC X(22).
       01  WS-CUST-AMOUNTS.
           05  WS-CUST-BUCKET          PIC S9(8)V99 COMP-3
                                       OCCURS 5 TIMES.
       01  WS-GRAND-AMOUNTS.
           05  WS-GRAND-BUCKET         PIC S9(8)V99 COMP-3
                                       OCCURS 5 TIMES.
       01  WS-CUST-TOTAL               PIC S9(9)V99 COMP-3.
       01  WS-GRAND-TOTAL              PIC S9(9)V99 COMP-3 VALUE ZERO.
       01  WS-PERCENT                  PIC S9(3)V9  COMP-3.
       01  WS-ITEM-COUNT               PIC 9(6)     VALUE ZERO.
       01  WS-BAD-DATE-COUNT           PIC 9(6)     VALUE ZERO.
       01  WS-CUSTOMER-COUNT           PIC 9(6)     VALUE ZERO.
       01  WS-TITLE.
           05  FILLER                  PIC X(33)
               VALUE 'AGED TRIAL BALANCE         AS OF '.
           05  WS-TITLE-DATE           PIC XXXX/XX/XX.
       01  WS-COLUMN-HEADS.
           05  FILLER                  PIC X(28)
               VALUE 'CUSTOMER'.
           05  FILLER                  PIC X(14) VALUE '       CURRENT'.
           05  FILLER                  PIC X(14) VALUE '          1-30'.
           05  FILLER                  PIC X(14) VALUE '         31-60'.
           05  FILLER                  PIC X(14) VALUE '         61-90'.
           05  FILLER                  PIC X(14) VALUE '       OVER 90'.
           05  FILLER                  PIC X(14) VALUE '         TOTAL'.
       01  WS-AMOUNT-LINE.
           05  AL-CUSTOMER             PIC X(5).
           05  FILLER                  PIC X        VALUE SPACE.
           05  AL-NAME                 PIC X(22).
           05  AL-AMOUNT               PIC ZZ,ZZZ,ZZ9.99- OCCURS 5.
           05  AL-TOTAL                PIC ZZ,ZZZ,ZZ9.99-.
       01  WS-PERCENT-LINE.
           05  FILLER                  PIC X(28)
               VALUE '      PERCENT OF TOTAL'.
           05  PL-GROUP OCCURS 5 TIMES.
               10  FILLER              PIC X(8).
               10  PL-PERCENT          PIC ZZ9.9-.

       PROCEDURE DIVISION.
       000-MAIN.
           PERFORM 100-START-UP
           PERFORM UNTIL ITEM-EOF
               IF OI-CUSTOMER NOT = WS-SAVE-CUSTOMER
                   PERFORM 300-CUSTOMER-BREAK
               END-IF
               PERFORM 200-AGE-ITEM
               PERFORM 800-READ-ITEM
           END-PERFORM
           IF WS-ITEM-COUNT > ZERO
               PERFORM 300-CUSTOMER-BREAK
           END-IF
           PERFORM 400-GRAND-TOTALS
           CLOSE OPEN-ITEM-FILE AGING-REPORT
           DISPLAY 'ARAGING - OPEN ITEMS     ' WS-ITEM-COUNT
           DISPLAY 'ARAGING - CUSTOMERS      ' WS-CUSTOMER-COUNT
           DISPLAY 'ARAGING - BAD DUE DATES  ' WS-BAD-DATE-COUNT
           STOP RUN.

       100-START-UP.
           OPEN INPUT CONTROL-FILE
           READ CONTROL-FILE
               AT END MOVE SPACES TO CT-AS-OF-DATE
           END-READ
           MOVE CT-AS-OF-DATE TO WS-CALL-DATE WS-TITLE-DATE
           CLOSE CONTROL-FILE
           CALL 'DAYCALC' USING WS-CALL-DATE WS-DAY-NUMBER WS-DATE-RC
           IF WS-DATE-RC NOT = ZERO
               DISPLAY 'ARAGING - AS-OF DATE IN ERROR ' WS-CALL-DATE
               MOVE 16 TO RETURN-CODE
               STOP RUN
           END-IF
           MOVE WS-DAY-NUMBER TO WS-AS-OF-DAY
           OPEN INPUT  OPEN-ITEM-FILE
                OUTPUT AGING-REPORT
           WRITE REPORT-LINE FROM WS-TITLE
           WRITE REPORT-LINE FROM WS-COLUMN-HEADS
           INITIALIZE WS-CUST-AMOUNTS WS-GRAND-AMOUNTS
           PERFORM 800-READ-ITEM
           MOVE OI-CUSTOMER  TO WS-SAVE-CUSTOMER
           MOVE OI-CUST-NAME TO WS-SAVE-NAME.

      * AN ITEM WITH A BAD DUE DATE IS CARRIED AS CURRENT AND LISTED
       200-AGE-ITEM.
           MOVE OI-DUE-DATE TO WS-CALL-DATE
           CALL 'DAYCALC' USING WS-CALL-DATE WS-DAY-NUMBER WS-DATE-RC
           IF WS-DATE-RC = ZERO
               COMPUTE WS-DAYS-PAST = WS-AS-OF-DAY - WS-DAY-NUMBER
           ELSE
               DISPLAY 'ARAGING - BAD DUE DATE ' OI-DUE-DATE
                       ' INVOICE ' OI-INVOICE
               ADD 1 TO WS-BAD-DATE-COUNT
               MOVE ZERO TO WS-DAYS-PAST
           END-IF
           EVALUATE TRUE
               WHEN WS-DAYS-PAST NOT > 0   MOVE 1 TO WS-COL
               WHEN WS-DAYS-PAST NOT > 30  MOVE 2 TO WS-COL
               WHEN WS-DAYS-PAST NOT > 60  MOVE 3 TO WS-COL
               WHEN WS-DAYS-PAST NOT > 90  MOVE 4 TO WS-COL
               WHEN OTHER                  MOVE 5 TO WS-COL
           END-EVALUATE
           ADD OI-AMOUNT TO WS-CUST-BUCKET (WS-COL).

       300-CUSTOMER-BREAK.
           MOVE ZERO TO WS-CUST-TOTAL
           PERFORM VARYING WS-COL FROM 1 BY 1 UNTIL WS-COL > 5
               MOVE WS-CUST-BUCKET (WS-COL) TO AL-AMOUNT (WS-COL)
               ADD WS-CUST-BUCKET (WS-COL)  TO WS-CUST-TOTAL
                                          WS-GRAND-BUCKET (WS-COL)
           END-PERFORM
           MOVE WS-SAVE-CUSTOMER TO AL-CUSTOMER
           MOVE WS-SAVE-NAME     TO AL-NAME
           MOVE WS-CUST-TOTAL    TO AL-TOTAL
           WRITE REPORT-LINE FROM WS-AMOUNT-LINE
           ADD WS-CUST-TOTAL TO WS-GRAND-TOTAL
           ADD 1 TO WS-CUSTOMER-COUNT
           INITIALIZE WS-CUST-AMOUNTS
           MOVE OI-CUSTOMER  TO WS-SAVE-CUSTOMER
           MOVE OI-CUST-NAME TO WS-SAVE-NAME.

       400-GRAND-TOTALS.
           MOVE SPACES TO WS-AMOUNT-LINE
           MOVE 'TOTAL ALL CUSTOMERS' TO AL-NAME
           PERFORM VARYING WS-COL FROM 1 BY 1 UNTIL WS-COL > 5
               MOVE WS-GRAND-BUCKET (WS-COL) TO AL-AMOUNT (WS-COL)
               IF WS-GRAND-TOTAL NOT = ZERO
                   COMPUTE WS-PERCENT ROUNDED =
                       WS-GRAND-BUCKET (WS-COL) * 100 / WS-GRAND-TOTAL
               ELSE
                   MOVE ZERO TO WS-PERCENT
               END-IF
               MOVE SPACES TO PL-GROUP (WS-COL)
               MOVE WS-PERCENT TO PL-PERCENT (WS-COL)
           END-PERFORM
           MOVE WS-GRAND-TOTAL TO AL-TOTAL
           WRITE REPORT-LINE FROM WS-AMOUNT-LINE
           WRITE REPORT-LINE FROM WS-PERCENT-LINE.

       800-READ-ITEM.
           READ OPEN-ITEM-FILE
               AT END
                   SET ITEM-EOF TO TRUE
               NOT AT END
                   ADD 1 TO WS-ITEM-COUNT
           END-READ.
