       IDENTIFICATION DIVISION.
       PROGRAM-ID.    SALESRPT.
       AUTHOR.        J T KOWALCZYK.
       INSTALLATION.  GRANGER WHOLESALE HARDWARE.
       DATE-WRITTEN.  OCTOBER 1981.
       DATE-COMPILED.
      ******************************************************************
      *    MONTHLY SALES REPORT BY REGION AND SALESMAN                 *
      *    INPUT   SALESIN   SORTED BY REGION, SALESMAN                *
      *    OUTPUT  SALESRPT  132 CHARACTER PRINT FILE                  *
      *                                                                *
      *    CHANGE LOG                                                  *
      *    02/82 JTK  ADDED AVERAGE SALE TO SALESMAN TOTAL             *
      *    11/86 PLM  SEQUENCE CHECK                                   *
      ******************************************************************
       ENVIRONMENT DIVISION.
       CONFIGURATION SECTION.
       SOURCE-COMPUTER. IBM-4341.
       OBJECT-COMPUTER. IBM-4341.
       SPECIAL-NAMES.
           C01 IS TOP-OF-PAGE.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT SALES-FILE   ASSIGN TO UT-S-SALESIN.
           SELECT PRINT-FILE   ASSIGN TO UT-S-SALESRPT.
       DATA DIVISION.
       FILE SECTION.
       FD  SALES-FILE
           LABEL RECORDS ARE STANDARD
           BLOCK CONTAINS 0 RECORDS
           RECORD CONTAINS 80 CHARACTERS
           DATA RECORD IS SALES-RECORD.
       01  SALES-RECORD.
           05  SR-REGION               PIC XX.
           05  SR-SALESMAN             PIC 9(4).
           05  SR-NAME                 PIC X(20).
           05  SR-PRODUCT              PIC X(6).
           05  SR-QUANTITY             PIC S9(5).
           05  SR-AMOUNT               PIC S9(7)V99.
           05  SR-DATE                 PIC 9(6).
           05  FILLER                  PIC X(28).
       FD  PRINT-FILE
           LABEL RECORDS ARE OMITTED
           RECORD CONTAINS 132 CHARACTERS
           DATA RECORD IS PRINT-LINE.
       01  PRINT-LINE                  PIC X(132).
       WORKING-STORAGE SECTION.
       77  EOF-SWITCH                  PIC X         VALUE 'N'.
       77  FIRST-SWITCH                PIC X         VALUE 'Y'.
       77  LINE-COUNT                  PIC S99       COMP VALUE +60.
       77  PAGE-NUMBER                 PIC S9(3)     COMP-3 VALUE ZERO.
       77  RECORDS-READ                PIC S9(7)     COMP-3 VALUE ZERO.
       77  SALE-COUNT                  PIC S9(5)     COMP-3 VALUE ZERO.
       77  SALESMAN-TOTAL              PIC S9(8)V99  COMP-3 VALUE ZERO.
       77  REGION-TOTAL                PIC S9(8)V99  COMP-3 VALUE ZERO.
       77  GRAND-TOTAL                 PIC S9(9)V99  COMP-3 VALUE ZERO.
       77  AVERAGE-SALE                PIC S9(7)V99  COMP-3 VALUE ZERO.
       01  CONTROL-FIELDS.
           05  HOLD-KEY.
               10  HOLD-REGION         PIC XX        VALUE SPACES.
               10  HOLD-SALESMAN       PIC 9(4)      VALUE ZERO.
           05  NEW-KEY.
               10  NEW-REGION          PIC XX.
               10  NEW-SALESMAN        PIC 9(4).
       01  TODAYS-DATE.
           05  TODAY-YY                PIC 99.
           05  TODAY-MM                PIC 99.
           05  TODAY-DD                PIC 99.
       01  HEADING-1.
           05  FILLER                  PIC X(5)      VALUE 'DATE '.
           05  H1-MM                   PIC 99.
           05  FILLER                  PIC X         VALUE '/'.
           05  H1-DD                   PIC 99.
           05  FILLER                  PIC X         VALUE '/'.
           05  H1-YY                   PIC 99.
           05  FILLER                  PIC X(17)     VALUE SPACES.
           05  FILLER                  PIC X(40)
               VALUE 'GRANGER WHOLESALE HARDWARE - SALES BY RE'.
           05  FILLER                  PIC X(4)      VALUE 'GION'.
           05  FILLER                  PIC X(16)     VALUE SPACES.
           05  FILLER                  PIC X(5)      VALUE 'PAGE '.
           05  H1-PAGE                 PIC ZZ9.
           05  FILLER                  PIC X(34)     VALUE SPACES.
       01  HEADING-2.
           05  FILLER                  PIC X(33)
               VALUE 'REGION  SALESMAN                 '.
           05  FILLER                  PIC X(36)
               VALUE 'PRODUCT   QUANTITY            AMOUNT'.
           05  FILLER                  PIC X(63)     VALUE SPACES.
       01  DETAIL-LINE.
           05  FILLER                  PIC X(2)      VALUE SPACES.
           05  DL-REGION               PIC XX.
           05  FILLER                  PIC X(4)      VALUE SPACES.
           05  DL-SALESMAN             PIC 9(4).
           05  FILLER                  PIC X         VALUE SPACE.
           05  DL-NAME                 PIC X(20).
           05  DL-PRODUCT              PIC X(6).
           05  FILLER                  PIC X(5)      VALUE SPACES.
           05  DL-QUANTITY             PIC ZZ,ZZ9-.
           05  FILLER                  PIC X(4)      VALUE SPACES.
           05  DL-AMOUNT               PIC Z,ZZZ,ZZ9.99CR.
           05  FILLER                  PIC X(63)     VALUE SPACES.
       01  TOTAL-LINE.
           05  FILLER                  PIC X(13)     VALUE SPACES.
           05  TL-CAPTION              PIC X(22).
           05  TL-AVERAGE-AREA.
               10  TL-AVG-CAPTION      PIC X(4).
               10  TL-AVERAGE          PIC ZZZ,ZZ9.99.
           05  TL-AMOUNT               PIC ZZZ,ZZZ,ZZ9.99CR.
           05  TL-STARS                PIC XXX.
           05  FILLER                  PIC X(64)     VALUE SPACES.
       PROCEDURE DIVISION.
       0000-CONTROL SECTION.
       0010-START.
           OPEN INPUT SALES-FILE OUTPUT PRINT-FILE.
           ACCEPT TODAYS-DATE FROM DATE.
           MOVE TODAY-MM TO H1-MM.
           MOVE TODAY-DD TO H1-DD.
           MOVE TODAY-YY TO H1-YY.
           PERFORM 1000-READ-SALES THRU 1000-EXIT.
           IF EOF-SWITCH = 'Y'
               DISPLAY 'SALESRPT - NO INPUT RECORDS'
               GO TO 0090-FINISH.
           MOVE NEW-KEY TO HOLD-KEY.
           PERFORM 2000-PROCESS THRU 2000-EXIT
               UNTIL EOF-SWITCH = 'Y'.
           PERFORM 3000-SALESMAN-BREAK THRU 3000-EXIT.
           PERFORM 3500-REGION-BREAK THRU 3500-EXIT.
           MOVE SPACES TO TL-AVERAGE-AREA.
           MOVE 'COMPANY TOTAL' TO TL-CAPTION.
           MOVE GRAND-TOTAL TO TL-AMOUNT.
           MOVE '***' TO TL-STARS.
           WRITE PRINT-LINE FROM TOTAL-LINE AFTER ADVANCING 2 LINES.
       0090-FINISH.
           DISPLAY 'SALESRPT - RECORDS READ ' RECORDS-READ.
           DISPLAY 'SALESRPT - PAGES        ' PAGE-NUMBER.
           CLOSE SALES-FILE PRINT-FILE.
           STOP RUN.
       1000-INPUT SECTION.
       1000-READ-SALES.
           READ SALES-FILE
               AT END MOVE 'Y' TO EOF-SWITCH
               GO TO 1000-EXIT.
           ADD 1 TO RECORDS-READ.
           MOVE SR-REGION TO NEW-REGION.
           MOVE SR-SALESMAN TO NEW-SALESMAN.
           IF NEW-KEY < HOLD-KEY
               DISPLAY 'SALESRPT - FILE OUT OF SEQUENCE AT ' NEW-KEY
               MOVE 16 TO RETURN-CODE
               CLOSE SALES-FILE PRINT-FILE
               STOP RUN.
       1000-EXIT.
           EXIT.
       2000-DETAIL SECTION.
       2000-PROCESS.
           IF NEW-REGION NOT = HOLD-REGION
               PERFORM 3000-SALESMAN-BREAK THRU 3000-EXIT
               PERFORM 3500-REGION-BREAK THRU 3500-EXIT
           ELSE
               IF NEW-SALESMAN NOT = HOLD-SALESMAN
                   PERFORM 3000-SALESMAN-BREAK THRU 3000-EXIT.
           MOVE NEW-KEY TO HOLD-KEY.
           IF LINE-COUNT > 54
               PERFORM 4000-HEADINGS THRU 4000-EXIT.
           IF FIRST-SWITCH = 'Y'
               MOVE SR-REGION TO DL-REGION
               MOVE SR-SALESMAN TO DL-SALESMAN
               MOVE SR-NAME TO DL-NAME
               MOVE 'N' TO FIRST-SWITCH
           ELSE
               MOVE SPACES TO DETAIL-LINE.
           MOVE SR-PRODUCT TO DL-PRODUCT.
           MOVE SR-QUANTITY TO DL-QUANTITY.
           MOVE SR-AMOUNT TO DL-AMOUNT.
           WRITE PRINT-LINE FROM DETAIL-LINE AFTER ADVANCING 1 LINES.
           ADD 1 TO LINE-COUNT.
           ADD 1 TO SALE-COUNT.
           ADD SR-AMOUNT TO SALESMAN-TOTAL.
           PERFORM 1000-READ-SALES THRU 1000-EXIT.
       2000-EXIT.
           EXIT.
       3000-TOTALS SECTION.
       3000-SALESMAN-BREAK.
           DIVIDE SALESMAN-TOTAL BY SALE-COUNT
               GIVING AVERAGE-SALE ROUNDED.
           MOVE 'SALESMAN TOTAL' TO TL-CAPTION.
           MOVE 'AVG ' TO TL-AVG-CAPTION.
           MOVE AVERAGE-SALE TO TL-AVERAGE.
           MOVE SALESMAN-TOTAL TO TL-AMOUNT.
           MOVE '*' TO TL-STARS.
           WRITE PRINT-LINE FROM TOTAL-LINE AFTER ADVANCING 1 LINES.
           ADD 1 TO LINE-COUNT.
           ADD SALESMAN-TOTAL TO REGION-TOTAL.
           MOVE ZERO TO SALESMAN-TOTAL SALE-COUNT.
           MOVE 'Y' TO FIRST-SWITCH.
       3000-EXIT.
           EXIT.
       3500-REGION-BREAK.
           MOVE SPACES TO TL-AVERAGE-AREA.
           MOVE 'REGION TOTAL' TO TL-CAPTION.
           MOVE REGION-TOTAL TO TL-AMOUNT.
           MOVE '**' TO TL-STARS.
           WRITE PRINT-LINE FROM TOTAL-LINE AFTER ADVANCING 1 LINES.
           MOVE SPACES TO PRINT-LINE.
           WRITE PRINT-LINE AFTER ADVANCING 1 LINES.
           ADD 2 TO LINE-COUNT.
           ADD REGION-TOTAL TO GRAND-TOTAL.
           MOVE ZERO TO REGION-TOTAL.
       3500-EXIT.
           EXIT.
       4000-HEADING SECTION.
       4000-HEADINGS.
           ADD 1 TO PAGE-NUMBER.
           MOVE PAGE-NUMBER TO H1-PAGE.
           WRITE PRINT-LINE FROM HEADING-1
               AFTER ADVANCING TOP-OF-PAGE.
           WRITE PRINT-LINE FROM HEADING-2 AFTER ADVANCING 2 LINES.
           MOVE SPACES TO PRINT-LINE.
           WRITE PRINT-LINE AFTER ADVANCING 1 LINES.
           MOVE 4 TO LINE-COUNT.
       4000-EXIT.
           EXIT.
