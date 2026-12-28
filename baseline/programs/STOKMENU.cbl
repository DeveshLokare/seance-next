       IDENTIFICATION DIVISION.
       PROGRAM-ID. STOKMENU.
       AUTHOR. V ARSENAULT.
       DATE-WRITTEN. JAN 1989.
      ******************************************************************
      *  PARTS COUNTER - PRICE AND STOCK ENQUIRY                       *
      *  RUNS AT THE COUNTER TERMINAL. PARTS ARE HELD IN MEMORY AND    *
      *  START FROM THE OPENING LIST BELOW EACH MORNING.               *
      ******************************************************************
       ENVIRONMENT DIVISION.
       CONFIGURATION SECTION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  W-OPENING-LIST.
           02  FILLER  PIC X(33)
               VALUE 'A100WIPER BLADE 18IN   0024000895'.
           02  FILLER  PIC X(33)
               VALUE 'A115WIPER BLADE 22IN   0011001050'.
           02  FILLER  PIC X(33)
               VALUE 'B200BRAKE PAD SET FRONT0006004275'.
           02  FILLER  PIC X(33)
               VALUE 'B210BRAKE PAD SET REAR 0004003990'.
           02  FILLER  PIC X(33)
               VALUE 'C310HEADLAMP BULB H4   0050000625'.
           02  FILLER  PIC X(33)
               VALUE 'D400BATTERY 60AH       0003011900'.
       01  W-PART-TABLE REDEFINES W-OPENING-LIST.
           02  W-PART                  OCCURS 6 TIMES.
               03  W-PART-NO           PIC X(4).
               03  W-PART-DESC         PIC X(19).
               03  W-PART-QTY          PIC 9(4).
               03  W-PART-PRICE        PIC 9(4)V99.
       77  W-MAX-PARTS                 PIC 99       VALUE 6.
       77  W-SUB                       PIC 99       COMP.
       77  W-FOUND                     PIC 99       COMP.
       77  W-OPTION                    PIC X        VALUE SPACE.
       77  W-KEY                       PIC X(4).
       77  W-QTY                       PIC 9(4).
       77  W-SALE-VALUE                PIC 9(6)V99.
       77  W-SALE-TAX                  PIC 9(5)V99.
       77  W-DAY-SALES                 PIC 9(7)V99  VALUE ZERO.
       77  W-SALE-COUNT                PIC 9(4)     VALUE ZERO.
       77  W-STOCK-VALUE               PIC 9(8)V99.
       77  W-PRICE-OUT                 PIC Z,ZZ9.99.
       77  W-QTY-OUT                   PIC Z,ZZ9.
       77  W-VALUE-OUT                 PIC Z,ZZZ,ZZ9.99.
       PROCEDURE DIVISION.
       MAIN-CONTROL.
           PERFORM SHOW-MENU THRU SHOW-MENU-EXIT
               UNTIL W-OPTION = '9'.
           MOVE W-DAY-SALES TO W-VALUE-OUT.
           DISPLAY 'SALES TODAY ' W-SALE-COUNT ' VALUE ' W-VALUE-OUT.
           DISPLAY 'END OF PARTS ENQUIRY'.
           STOP RUN.

       SHOW-MENU.
           DISPLAY ' '.
           DISPLAY '  DUNSFORD MOTOR PARTS'.
           DISPLAY '  1  PART ENQUIRY'.
           DISPLAY '  2  RECORD SALE'.
           DISPLAY '  3  RECEIVE STOCK'.
           DISPLAY '  4  LIST ALL PARTS'.
           DISPLAY '  9  FINISH'.
           DISPLAY '  OPTION? ' WITH NO ADVANCING.
           ACCEPT W-OPTION.
           IF W-OPTION = '1'
               PERFORM PART-ENQUIRY
               GO TO SHOW-MENU-EXIT.
           IF W-OPTION = '2'
               PERFORM RECORD-SALE THRU RECORD-SALE-EXIT
               GO TO SHOW-MENU-EXIT.
           IF W-OPTION = '3'
               PERFORM RECEIVE-STOCK
               GO TO SHOW-MENU-EXIT.
           IF W-OPTION = '4'
               PERFORM LIST-PARTS
               GO TO SHOW-MENU-EXIT.
           IF W-OPTION NOT = '9'
               DISPLAY '  *** ENTER 1, 2, 3, 4 OR 9'.
       SHOW-MENU-EXIT.
           EXIT.

       PART-ENQUIRY.
           PERFORM ASK-FOR-PART.
           IF W-FOUND > ZERO
               PERFORM SHOW-PART.

       RECORD-SALE.
           PERFORM ASK-FOR-PART.
           IF W-FOUND = ZERO
               GO TO RECORD-SALE-EXIT.
           DISPLAY '  QUANTITY SOLD? ' WITH NO ADVANCING.
           ACCEPT W-QTY.
           IF W-QTY > W-PART-QTY (W-FOUND)
               MOVE W-PART-QTY (W-FOUND) TO W-QTY-OUT
               DISPLAY '  *** ONLY ' W-QTY-OUT ' IN STOCK'
               GO TO RECORD-SALE-EXIT.
           SUBTRACT W-QTY FROM W-PART-QTY (W-FOUND).
           MULTIPLY W-QTY BY W-PART-PRICE (W-FOUND)
               GIVING W-SALE-VALUE.
           COMPUTE W-SALE-TAX ROUNDED = W-SALE-VALUE * 0.07.
           ADD W-SALE-TAX TO W-SALE-VALUE.
           ADD W-SALE-VALUE TO W-DAY-SALES.
           ADD 1 TO W-SALE-COUNT.
           MOVE W-SALE-VALUE TO W-VALUE-OUT.
           DISPLAY '  CUSTOMER PAYS (TAX INCLUDED) ' W-VALUE-OUT.
       RECORD-SALE-EXIT.
           EXIT.

       RECEIVE-STOCK.
           PERFORM ASK-FOR-PART.
           IF W-FOUND > ZERO
               DISPLAY '  QUANTITY RECEIVED? ' WITH NO ADVANCING
               ACCEPT W-QTY
               ADD W-QTY TO W-PART-QTY (W-FOUND)
                   ON SIZE ERROR
                       DISPLAY '  *** QUANTITY TOO LARGE'.
           IF W-FOUND > ZERO
               PERFORM SHOW-PART.

       LIST-PARTS.
           MOVE ZERO TO W-STOCK-VALUE.
           PERFORM LIST-ONE-PART
               VARYING W-FOUND FROM 1 BY 1
               UNTIL W-FOUND > W-MAX-PARTS.
           MOVE W-STOCK-VALUE TO W-VALUE-OUT.
           DISPLAY '  VALUE OF STOCK ' W-VALUE-OUT.

       LIST-ONE-PART.
           PERFORM SHOW-PART.
           COMPUTE W-STOCK-VALUE = W-STOCK-VALUE
               + W-PART-QTY (W-FOUND) * W-PART-PRICE (W-FOUND).

       ASK-FOR-PART.
           DISPLAY '  PART NUMBER? ' WITH NO ADVANCING.
           ACCEPT W-KEY.
           MOVE ZERO TO W-FOUND.
           PERFORM CHECK-ONE-PART
               VARYING W-SUB FROM 1 BY 1
               UNTIL W-SUB > W-MAX-PARTS OR W-FOUND > ZERO.
           IF W-FOUND = ZERO
               DISPLAY '  *** NO SUCH PART ' W-KEY.

       CHECK-ONE-PART.
           IF W-PART-NO (W-SUB) = W-KEY
               MOVE W-SUB TO W-FOUND.

       SHOW-PART.
           MOVE W-PART-PRICE (W-FOUND) TO W-PRICE-OUT.
           MOVE W-PART-QTY (W-FOUND) TO W-QTY-OUT.
           DISPLAY '  ' W-PART-NO (W-FOUND) ' ' W-PART-DESC (W-FOUND)
                   ' PRICE ' W-PRICE-OUT ' STOCK ' W-QTY-OUT.
