      *================================================================
      * TICKET-PRICING: a museum ticket counter. A menu adds tickets
      * to one order, with weekend prices and a group discount.
      *================================================================
       IDENTIFICATION DIVISION.
       PROGRAM-ID. TICKET-PRICING.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-ORDER.
           02  WS-DAY                PIC 9.
               88  WS-WEEKDAY        VALUES 1 THRU 5.
               88  WS-WEEKEND        VALUES 6 7.
           02  WS-REQUEST.
               05  WS-CHOICE         PIC 9.
               05  WS-QUANTITY       PIC 9(3).
               05  WS-PRICE          PIC 99V99.
           02  WS-TOTALS.
               05  WS-TICKETS        PIC 9(4)    VALUE ZERO.
               05  WS-AMOUNT         PIC 9(4)V99 VALUE ZERO.
               05  WS-DISCOUNT       PIC 9(4)V99 VALUE ZERO.
       77  WS-STATUS                 PIC X       VALUE 'O'.
           88  WS-ORDER-CLOSED       VALUE 'C'.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY 'DAY OF VISIT (1 = MONDAY): ' WITH NO ADVANCING
           ACCEPT WS-DAY
           IF NOT WS-WEEKDAY AND NOT WS-WEEKEND
               SET WS-WEEKEND TO TRUE
               DISPLAY 'NO SUCH DAY, USING DAY ' WS-DAY
           END-IF
           PERFORM SERVE-CUSTOMER UNTIL WS-ORDER-CLOSED
           PERFORM GROUP-DISCOUNT
           DISPLAY 'TICKETS:  ' WS-TICKETS
           DISPLAY 'DISCOUNT: ' WS-DISCOUNT
           DISPLAY 'TO PAY:   ' WS-AMOUNT
           STOP RUN.
       SERVE-CUSTOMER.
           DISPLAY '1 ADULT  2 CHILD  3 SENIOR  0 PAY: '
               WITH NO ADVANCING
           ACCEPT WS-CHOICE
           EVALUATE WS-CHOICE
               WHEN 0
                   SET WS-ORDER-CLOSED TO TRUE
               WHEN 1 THRU 3
                   PERFORM FIND-PRICE
                   PERFORM ADD-TICKETS
               WHEN OTHER
                   DISPLAY 'PLEASE CHOOSE 0 TO 3'
           END-EVALUATE.
      * At the weekend seniors pay what adults pay on a weekday.
       FIND-PRICE.
           EVALUATE WS-CHOICE ALSO TRUE
               WHEN 3 ALSO WS-WEEKDAY
                   MOVE 9.00 TO WS-PRICE
               WHEN 1 ALSO WS-WEEKEND
                   MOVE 14.50 TO WS-PRICE
               WHEN 1 ALSO ANY
               WHEN 3 ALSO ANY
                   MOVE 12.00 TO WS-PRICE
               WHEN OTHER
                   MOVE 6.50 TO WS-PRICE
           END-EVALUATE.
      * One order holds at most 9999.99.
       ADD-TICKETS.
           DISPLAY 'HOW MANY: ' WITH NO ADVANCING
           ACCEPT WS-QUANTITY
           COMPUTE WS-AMOUNT = WS-AMOUNT + WS-QUANTITY * WS-PRICE
               ON SIZE ERROR
                   DISPLAY 'ORDER TOO LARGE, TICKETS NOT ADDED'
               NOT ON SIZE ERROR
                   ADD WS-QUANTITY TO WS-TICKETS
                   DISPLAY 'PRICE EACH ' WS-PRICE ', SO FAR ' WS-AMOUNT
           END-COMPUTE.
       GROUP-DISCOUNT.
           EVALUATE TRUE
               WHEN WS-TICKETS = 0
                   DISPLAY 'NO TICKETS SOLD'
               WHEN WS-TICKETS >= 50
                   COMPUTE WS-DISCOUNT ROUNDED = WS-AMOUNT * 0.20
               WHEN WS-TICKETS >= 10
                   COMPUTE WS-DISCOUNT ROUNDED = WS-AMOUNT * 0.10
               WHEN OTHER
                   CONTINUE
           END-EVALUATE
           SUBTRACT WS-DISCOUNT FROM WS-AMOUNT.
