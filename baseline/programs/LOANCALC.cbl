       IDENTIFICATION DIVISION.
       PROGRAM-ID. LOANCALC.
       AUTHOR. R HALVORSEN.
      *****************************************************************
      * LOAN PAYMENT CALCULATOR FOR THE BRANCH COUNTER.               *
      * CLERK KEYS AMOUNT, YEARLY RATE AND TERM IN MONTHS.            *
      * AN AMOUNT OF ZERO ENDS THE PROGRAM.                           *
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-INPUT-FIELDS.
           05  WS-LOAN-AMOUNT          PIC 9(7)V99.
           05  WS-ANNUAL-RATE          PIC 9(2)V999.
           05  WS-TERM-MONTHS          PIC 9(3).
       01  WS-WORK-FIELDS.
           05  WS-MONTHLY-RATE         PIC 9V9(9)      COMP-3.
           05  WS-FACTOR               PIC 9(5)V9(9)   COMP-3.
           05  WS-PAYMENT              PIC 9(7)V99     COMP-3.
           05  WS-TOTAL-PAID           PIC 9(9)V99     COMP-3.
           05  WS-TOTAL-INTEREST       PIC 9(9)V99     COMP-3.
           05  WS-LOAN-COUNT           PIC 9(3)        VALUE ZERO.
       01  WS-DISPLAY-FIELDS.
           05  WS-PAYMENT-ED           PIC $$,$$$,$$9.99.
           05  WS-TOTAL-ED             PIC $$$$,$$$,$$9.99.
           05  WS-INTEREST-ED          PIC $$$$,$$$,$$9.99.
       01  WS-VALID-SW                 PIC X           VALUE 'Y'.
           88  WS-INPUT-VALID                          VALUE 'Y'.
           88  WS-INPUT-INVALID                        VALUE 'N'.

       PROCEDURE DIVISION.
       0000-MAIN.
           DISPLAY 'TARN VALLEY SAVINGS - LOAN PAYMENT CALCULATOR'
           PERFORM 1000-GET-AMOUNT
           PERFORM UNTIL WS-LOAN-AMOUNT = ZERO
               PERFORM 2000-GET-TERMS
               IF WS-INPUT-VALID
                   PERFORM 3000-COMPUTE-PAYMENT
                   PERFORM 4000-SHOW-RESULT
               ELSE
                   DISPLAY 'TERM MUST BE 1 TO 480 MONTHS - REENTER'
               END-IF
               PERFORM 1000-GET-AMOUNT
           END-PERFORM
           DISPLAY 'LOANS QUOTED: ' WS-LOAN-COUNT
           STOP RUN.

       1000-GET-AMOUNT.
           DISPLAY 'LOAN AMOUNT (0 TO END): '
           ACCEPT WS-LOAN-AMOUNT.

       2000-GET-TERMS.
           DISPLAY 'YEARLY RATE IN PERCENT: '
           ACCEPT WS-ANNUAL-RATE
           DISPLAY 'TERM IN MONTHS: '
           ACCEPT WS-TERM-MONTHS
           SET WS-INPUT-VALID TO TRUE
           IF WS-TERM-MONTHS < 1 OR WS-TERM-MONTHS > 480
               SET WS-INPUT-INVALID TO TRUE
           END-IF.

       3000-COMPUTE-PAYMENT.
           IF WS-ANNUAL-RATE = ZERO
               COMPUTE WS-PAYMENT ROUNDED =
                   WS-LOAN-AMOUNT / WS-TERM-MONTHS
           ELSE
               COMPUTE WS-MONTHLY-RATE ROUNDED =
                   WS-ANNUAL-RATE / 1200
               COMPUTE WS-FACTOR ROUNDED =
                   (1 + WS-MONTHLY-RATE) ** WS-TERM-MONTHS
               COMPUTE WS-PAYMENT ROUNDED =
                   WS-LOAN-AMOUNT * WS-MONTHLY-RATE * WS-FACTOR
                   / (WS-FACTOR - 1)
           END-IF
           COMPUTE WS-TOTAL-PAID = WS-PAYMENT * WS-TERM-MONTHS
           SUBTRACT WS-LOAN-AMOUNT FROM WS-TOTAL-PAID
               GIVING WS-TOTAL-INTEREST.

       4000-SHOW-RESULT.
           ADD 1 TO WS-LOAN-COUNT
           MOVE WS-PAYMENT        TO WS-PAYMENT-ED
           MOVE WS-TOTAL-PAID     TO WS-TOTAL-ED
           MOVE WS-TOTAL-INTEREST TO WS-INTEREST-ED
           DISPLAY 'MONTHLY PAYMENT: ' WS-PAYMENT-ED
           DISPLAY 'TOTAL PAID:      ' WS-TOTAL-ED
           DISPLAY 'TOTAL INTEREST:  ' WS-INTEREST-ED
           DISPLAY ' '.
