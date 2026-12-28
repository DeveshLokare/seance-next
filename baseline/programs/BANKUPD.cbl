       IDENTIFICATION DIVISION.
       PROGRAM-ID.    BANKUPD.
       AUTHOR.        E F STANHOPE.
       INSTALLATION.  FIRST COLTER SAVINGS BANK.
       DATE-WRITTEN.  JUNE 1984.
       DATE-COMPILED.
       SECURITY.      INTERNAL USE ONLY.
      ******************************************************************
      *                                                                *
      *    SAVINGS SYSTEM - NIGHTLY MASTER UPDATE                      *
      *                                                                *
      *    INPUT    OLDMAST   ACCOUNT MASTER, ACCOUNT SEQUENCE         *
      *             TRANSIN   DAYS TRANSACTIONS, ACCOUNT SEQUENCE,     *
      *                       TRANSACTION CODE WITHIN ACCOUNT          *
      *    OUTPUT   NEWMAST   UPDATED MASTER                           *
      *             AUDITRPT  TRANSACTION REGISTER AND CONTROL TOTALS  *
      *                                                                *
      *    TRANSACTION CODES                                           *
      *        10  OPEN ACCOUNT          40  WITHDRAWAL                *
      *        20  CHANGE NAME           50  SERVICE CHARGE            *
      *        30  DEPOSIT               90  CLOSE ACCOUNT             *
      *                                                                *
      *    MAINTENANCE                                                 *
      *    84-06  EFS  ORIGINAL PROGRAM                                *
      *    85-01  EFS  HOLD CODE STOPS WITHDRAWALS                     *
      *    87-09  RBT  SERVICE CHARGE NEVER OVERDRAWS                  *
      *    98-10  KLM  FOUR DIGIT YEAR IN ALL DATES                    *
      ******************************************************************
       ENVIRONMENT DIVISION.
       CONFIGURATION SECTION.
       SOURCE-COMPUTER. IBM-3083.
       OBJECT-COMPUTER. IBM-3083.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT OLD-MASTER        ASSIGN TO OLDMAST.
           SELECT TRANSACTION-FILE  ASSIGN TO TRANSIN.
           SELECT NEW-MASTER        ASSIGN TO NEWMAST.
           SELECT AUDIT-REPORT      ASSIGN TO AUDITRPT.
       DATA DIVISION.
       FILE SECTION.
       FD  OLD-MASTER
           LABEL RECORDS ARE STANDARD
           BLOCK CONTAINS 0 RECORDS
           RECORD CONTAINS 80 CHARACTERS
           DATA RECORD IS OLD-MASTER-REC.
       01  OLD-MASTER-REC              PIC X(80).
       FD  TRANSACTION-FILE
           LABEL RECORDS ARE STANDARD
           BLOCK CONTAINS 0 RECORDS
           RECORD CONTAINS 50 CHARACTERS
           DATA RECORD IS TRANSACTION-REC.
       01  TRANSACTION-REC.
           05  TR-ACCOUNT              PIC X(8).
           05  TR-CODE                 PIC 99.
           05  TR-DATE                 PIC 9(8).
           05  TR-DATA                 PIC X(24).
           05  TR-MONEY REDEFINES TR-DATA.
               10  TR-AMOUNT           PIC 9(7)V99.
               10  TR-TELLER           PIC X(3).
               10  FILLER              PIC X(12).
           05  FILLER                  PIC X(8).
       FD  NEW-MASTER
           LABEL RECORDS ARE STANDARD
           BLOCK CONTAINS 0 RECORDS
           RECORD CONTAINS 80 CHARACTERS
           DATA RECORD IS NEW-MASTER-REC.
       01  NEW-MASTER-REC              PIC X(80).
       FD  AUDIT-REPORT
           LABEL RECORDS ARE OMITTED
           RECORD CONTAINS 133 CHARACTERS
           DATA RECORD IS AUDIT-LINE.
       01  AUDIT-LINE.
           05  AUDIT-CC                PIC X.
           05  AUDIT-DATA              PIC X(132).
       WORKING-STORAGE SECTION.
       01  FILLER                      PIC X(27)
           VALUE 'BANKUPD WORKING STORAGE    '.
      *
      *    MASTER RECORD WORK AREA
      *
       01  MASTER-AREA.
           05  MA-ACCOUNT              PIC X(8).
           05  MA-NAME                 PIC X(24).
           05  MA-STATUS               PIC X.
               88  ACCOUNT-ACTIVE                VALUE 'A'.
               88  ACCOUNT-ON-HOLD               VALUE 'H'.
           05  MA-BALANCE              PIC S9(9)V99 COMP-3.
           05  MA-YTD-INTEREST         PIC S9(7)V99 COMP-3.
           05  MA-DATE-OPENED          PIC 9(8).
           05  MA-LAST-ACTIVITY        PIC 9(8).
           05  MA-TRANS-COUNT          PIC S9(5)    COMP-3.
           05  FILLER                  PIC X(17).
       01  SWITCHES.
           05  MASTER-IN-AREA-SW       PIC X        VALUE 'N'.
               88  MASTER-IN-AREA                   VALUE 'Y'.
           05  REJECT-SW               PIC X        VALUE 'N'.
               88  TRANSACTION-REJECTED             VALUE 'Y'.
       01  KEY-AREA.
           05  OLD-KEY                 PIC X(8)     VALUE LOW-VALUES.
           05  TRANS-KEY               PIC X(8)     VALUE LOW-VALUES.
           05  CURRENT-KEY             PIC X(8)     VALUE LOW-VALUES.
           05  PRIOR-TRANS-KEY         PIC X(8)     VALUE LOW-VALUES.
           05  PRIOR-OLD-KEY           PIC X(8)     VALUE LOW-VALUES.
       01  OLD-WORK.
           05  OW-ACCOUNT              PIC X(8).
           05  FILLER                  PIC X(72).
       01  COUNTERS                    COMP-3.
           05  OLD-COUNT               PIC S9(7)    VALUE +0.
           05  NEW-COUNT               PIC S9(7)    VALUE +0.
           05  TRANS-COUNT             PIC S9(7)    VALUE +0.
           05  REJECT-COUNT            PIC S9(7)    VALUE +0.
           05  OPENED-COUNT            PIC S9(7)    VALUE +0.
           05  CLOSED-COUNT            PIC S9(7)    VALUE +0.
           05  LINE-COUNT              PIC S9(3)    VALUE +99.
           05  PAGE-COUNT              PIC S9(3)    VALUE +0.
       01  CONTROL-AMOUNTS             COMP-3.
           05  OLD-BALANCE-TOTAL       PIC S9(11)V99 VALUE +0.
           05  DEPOSIT-TOTAL           PIC S9(11)V99 VALUE +0.
           05  WITHDRAWAL-TOTAL        PIC S9(11)V99 VALUE +0.
           05  CHARGE-TOTAL            PIC S9(11)V99 VALUE +0.
           05  NEW-BALANCE-TOTAL       PIC S9(11)V99 VALUE +0.
           05  PROOF-TOTAL             PIC S9(11)V99 VALUE +0.
           05  CHARGE-WORK             PIC S9(7)V99  VALUE +0.
       01  REJECT-MESSAGE              PIC X(30)    VALUE SPACES.
       01  HEADING-1.
           05  FILLER                  PIC X(40)
               VALUE 'FIRST COLTER SAVINGS BANK               '.
           05  FILLER                  PIC X(40)
               VALUE 'SAVINGS TRANSACTION REGISTER            '.
           05  FILLER                  PIC X(5)     VALUE 'PAGE '.
           05  H1-PAGE                 PIC ZZ9.
           05  FILLER                  PIC X(44)    VALUE SPACES.
       01  HEADING-2.
           05  FILLER                  PIC X(34)
               VALUE ' ACCOUNT  CODE  DATE              '.
           05  FILLER                  PIC X(40)
               VALUE '    AMOUNT          BALANCE  REMARKS    '.
           05  FILLER                  PIC X(58)    VALUE SPACES.
       01  REGISTER-LINE.
           05  FILLER                  PIC X        VALUE SPACE.
           05  RL-ACCOUNT              PIC X(8).
           05  FILLER                  PIC XX       VALUE SPACES.
           05  RL-CODE                 PIC 99.
           05  FILLER                  PIC XX       VALUE SPACES.
           05  RL-DATE                 PIC 9999/99/99.
           05  FILLER                  PIC X(3)     VALUE SPACES.
           05  RL-AMOUNT               PIC ZZZZ,ZZZ,ZZ9.99
                                       BLANK WHEN ZERO.
           05  FILLER                  PIC XX       VALUE SPACES.
           05  RL-BALANCE              PIC ZZZ,ZZZ,ZZ9.99-.
           05  FILLER                  PIC X        VALUE SPACE.
           05  RL-REMARKS              PIC X(40).
           05  FILLER                  PIC X(31)    VALUE SPACES.
       01  TOTAL-LINE.
           05  FILLER                  PIC X(5)     VALUE SPACES.
           05  TL-CAPTION              PIC X(30).
           05  TL-COUNT                PIC ZZZ,ZZ9.
           05  TL-COUNT-X REDEFINES TL-COUNT
                                       PIC X(7).
           05  FILLER                  PIC X(3)     VALUE SPACES.
           05  TL-AMOUNT               PIC ZZ,ZZZ,ZZZ,ZZ9.99-.
           05  TL-AMOUNT-X REDEFINES TL-AMOUNT
                                       PIC X(18).
           05  FILLER                  PIC X(69)    VALUE SPACES.
       PROCEDURE DIVISION.
      ******************************************************************
      *    MAIN CONTROL                                                *
      ******************************************************************
       0000-MAIN-CONTROL.
           OPEN INPUT  OLD-MASTER
                       TRANSACTION-FILE
                OUTPUT NEW-MASTER
                       AUDIT-REPORT.
           PERFORM 8000-READ-OLD THRU 8000-EXIT.
           PERFORM 8100-READ-TRANS THRU 8100-EXIT.
           PERFORM 1000-PROCESS-KEY THRU 1000-EXIT
               UNTIL OLD-KEY = HIGH-VALUES
                 AND TRANS-KEY = HIGH-VALUES.
           PERFORM 7000-CONTROL-TOTALS THRU 7000-EXIT.
           CLOSE OLD-MASTER TRANSACTION-FILE NEW-MASTER AUDIT-REPORT.
           STOP RUN.
      ******************************************************************
      *    ONE ACCOUNT - LOWEST KEY OF THE TWO FILES                   *
      ******************************************************************
       1000-PROCESS-KEY.
           IF OLD-KEY < TRANS-KEY
               MOVE OLD-KEY TO CURRENT-KEY
           ELSE
               MOVE TRANS-KEY TO CURRENT-KEY.
           MOVE 'N' TO MASTER-IN-AREA-SW.
           IF OLD-KEY = CURRENT-KEY
               MOVE OLD-WORK TO MASTER-AREA
               ADD MA-BALANCE TO OLD-BALANCE-TOTAL
               MOVE 'Y' TO MASTER-IN-AREA-SW
               PERFORM 8000-READ-OLD THRU 8000-EXIT.
           PERFORM 2000-APPLY-TRANS THRU 2000-EXIT
               UNTIL TRANS-KEY NOT = CURRENT-KEY.
           IF MASTER-IN-AREA
               PERFORM 8200-WRITE-NEW THRU 8200-EXIT.
       1000-EXIT.
           EXIT.
      ******************************************************************
      *    APPLY ONE TRANSACTION TO THE MASTER AREA                    *
      ******************************************************************
       2000-APPLY-TRANS.
           MOVE 'N' TO REJECT-SW.
           MOVE SPACES TO REJECT-MESSAGE.
           MOVE ZERO TO RL-AMOUNT.
           MOVE SPACES TO RL-REMARKS.
           IF TR-CODE = 10
               PERFORM 2100-OPEN-ACCOUNT THRU 2100-EXIT
               GO TO 2000-PRINT.
           IF NOT MASTER-IN-AREA
               MOVE 'NO SUCH ACCOUNT' TO REJECT-MESSAGE
               MOVE 'Y' TO REJECT-SW
               GO TO 2000-PRINT.
           IF TR-CODE = 20
               MOVE TR-DATA TO MA-NAME
               MOVE 'NAME CHANGED' TO RL-REMARKS
               GO TO 2000-STAMP.
           IF TR-CODE = 90
               PERFORM 2500-CLOSE-ACCOUNT THRU 2500-EXIT
               GO TO 2000-PRINT.
           IF TR-AMOUNT NOT NUMERIC
               MOVE 'AMOUNT NOT NUMERIC' TO REJECT-MESSAGE
               MOVE 'Y' TO REJECT-SW
               GO TO 2000-PRINT.
           MOVE TR-AMOUNT TO RL-AMOUNT.
           IF TR-CODE = 30
               ADD TR-AMOUNT TO MA-BALANCE
               ADD TR-AMOUNT TO DEPOSIT-TOTAL
               GO TO 2000-STAMP.
           IF TR-CODE = 40
               PERFORM 2300-WITHDRAWAL THRU 2300-EXIT
               GO TO 2000-STAMP.
           IF TR-CODE = 50
               PERFORM 2400-SERVICE-CHARGE THRU 2400-EXIT
               GO TO 2000-STAMP.
           MOVE 'INVALID TRANSACTION CODE' TO REJECT-MESSAGE.
           MOVE 'Y' TO REJECT-SW.
           GO TO 2000-PRINT.
       2000-STAMP.
           IF NOT TRANSACTION-REJECTED
               MOVE TR-DATE TO MA-LAST-ACTIVITY
               ADD 1 TO MA-TRANS-COUNT.
       2000-PRINT.
           PERFORM 6000-PRINT-REGISTER THRU 6000-EXIT.
           PERFORM 8100-READ-TRANS THRU 8100-EXIT.
       2000-EXIT.
           EXIT.
      *
       2100-OPEN-ACCOUNT.
           IF MASTER-IN-AREA
               MOVE 'ACCOUNT ALREADY OPEN' TO REJECT-MESSAGE
               MOVE 'Y' TO REJECT-SW
               GO TO 2100-EXIT.
           MOVE SPACES TO MASTER-AREA.
           MOVE TR-ACCOUNT TO MA-ACCOUNT.
           MOVE TR-DATA TO MA-NAME.
           MOVE 'A' TO MA-STATUS.
           MOVE ZERO TO MA-BALANCE MA-YTD-INTEREST.
           MOVE TR-DATE TO MA-DATE-OPENED MA-LAST-ACTIVITY.
           MOVE 1 TO MA-TRANS-COUNT.
           MOVE 'Y' TO MASTER-IN-AREA-SW.
           ADD 1 TO OPENED-COUNT.
           MOVE 'ACCOUNT OPENED' TO RL-REMARKS.
       2100-EXIT.
           EXIT.
      *
       2300-WITHDRAWAL.
           IF ACCOUNT-ON-HOLD
               MOVE 'ACCOUNT ON HOLD' TO REJECT-MESSAGE
               MOVE 'Y' TO REJECT-SW
               GO TO 2300-EXIT.
           IF TR-AMOUNT > MA-BALANCE
               MOVE 'INSUFFICIENT FUNDS' TO REJECT-MESSAGE
               MOVE 'Y' TO REJECT-SW
               GO TO 2300-EXIT.
           SUBTRACT TR-AMOUNT FROM MA-BALANCE.
           ADD TR-AMOUNT TO WITHDRAWAL-TOTAL.
       2300-EXIT.
           EXIT.
      *
       2400-SERVICE-CHARGE.
           MOVE TR-AMOUNT TO CHARGE-WORK.
           IF CHARGE-WORK > MA-BALANCE
               MOVE MA-BALANCE TO CHARGE-WORK
               MOVE 'CHARGE REDUCED TO BALANCE' TO RL-REMARKS.
           SUBTRACT CHARGE-WORK FROM MA-BALANCE.
           ADD CHARGE-WORK TO CHARGE-TOTAL.
           MOVE CHARGE-WORK TO RL-AMOUNT.
       2400-EXIT.
           EXIT.
      *
       2500-CLOSE-ACCOUNT.
           IF MA-BALANCE NOT = ZERO
               MOVE 'BALANCE NOT ZERO' TO REJECT-MESSAGE
               MOVE 'Y' TO REJECT-SW
               GO TO 2500-EXIT.
           MOVE 'N' TO MASTER-IN-AREA-SW.
           ADD 1 TO CLOSED-COUNT.
           MOVE 'ACCOUNT CLOSED' TO RL-REMARKS.
       2500-EXIT.
           EXIT.
      ******************************************************************
      *    REGISTER PRINTING                                           *
      ******************************************************************
       6000-PRINT-REGISTER.
           IF LINE-COUNT > 50
               PERFORM 6100-HEADINGS THRU 6100-EXIT.
           MOVE TR-ACCOUNT TO RL-ACCOUNT.
           MOVE TR-CODE TO RL-CODE.
           MOVE TR-DATE TO RL-DATE.
           IF TRANSACTION-REJECTED
               ADD 1 TO REJECT-COUNT
               STRING '*** REJECTED ' DELIMITED BY SIZE
                      REJECT-MESSAGE  DELIMITED BY '  '
                   INTO RL-REMARKS.
           IF CURRENT-KEY = MA-ACCOUNT
               MOVE MA-BALANCE TO RL-BALANCE
           ELSE
               MOVE ZERO TO RL-BALANCE.
           MOVE ' ' TO AUDIT-CC.
           MOVE REGISTER-LINE TO AUDIT-DATA.
           WRITE AUDIT-LINE.
           ADD 1 TO LINE-COUNT.
       6000-EXIT.
           EXIT.
      *
       6100-HEADINGS.
           ADD 1 TO PAGE-COUNT.
           MOVE PAGE-COUNT TO H1-PAGE.
           MOVE '1' TO AUDIT-CC.
           MOVE HEADING-1 TO AUDIT-DATA.
           WRITE AUDIT-LINE.
           MOVE '0' TO AUDIT-CC.
           MOVE HEADING-2 TO AUDIT-DATA.
           WRITE AUDIT-LINE.
           MOVE 3 TO LINE-COUNT.
       6100-EXIT.
           EXIT.
      ******************************************************************
      *    CONTROL TOTALS AND PROOF                                    *
      ******************************************************************
       7000-CONTROL-TOTALS.
           PERFORM 6100-HEADINGS THRU 6100-EXIT.
           MOVE 'OLD MASTER RECORDS' TO TL-CAPTION.
           MOVE OLD-COUNT TO TL-COUNT.
           MOVE OLD-BALANCE-TOTAL TO TL-AMOUNT.
           PERFORM 7100-PRINT-TOTAL THRU 7100-EXIT.
           MOVE 'DEPOSITS' TO TL-CAPTION.
           MOVE SPACES TO TL-COUNT-X.
           MOVE DEPOSIT-TOTAL TO TL-AMOUNT.
           PERFORM 7100-PRINT-TOTAL THRU 7100-EXIT.
           MOVE 'WITHDRAWALS' TO TL-CAPTION.
           MOVE WITHDRAWAL-TOTAL TO TL-AMOUNT.
           PERFORM 7100-PRINT-TOTAL THRU 7100-EXIT.
           MOVE 'SERVICE CHARGES' TO TL-CAPTION.
           MOVE CHARGE-TOTAL TO TL-AMOUNT.
           PERFORM 7100-PRINT-TOTAL THRU 7100-EXIT.
           MOVE 'NEW MASTER RECORDS' TO TL-CAPTION.
           MOVE NEW-COUNT TO TL-COUNT.
           MOVE NEW-BALANCE-TOTAL TO TL-AMOUNT.
           PERFORM 7100-PRINT-TOTAL THRU 7100-EXIT.
           MOVE SPACES TO TL-AMOUNT-X.
           MOVE 'ACCOUNTS OPENED' TO TL-CAPTION.
           MOVE OPENED-COUNT TO TL-COUNT.
           PERFORM 7100-PRINT-TOTAL THRU 7100-EXIT.
           MOVE 'ACCOUNTS CLOSED' TO TL-CAPTION.
           MOVE CLOSED-COUNT TO TL-COUNT.
           PERFORM 7100-PRINT-TOTAL THRU 7100-EXIT.
           MOVE 'TRANSACTIONS READ' TO TL-CAPTION.
           MOVE TRANS-COUNT TO TL-COUNT.
           PERFORM 7100-PRINT-TOTAL THRU 7100-EXIT.
           MOVE 'TRANSACTIONS REJECTED' TO TL-CAPTION.
           MOVE REJECT-COUNT TO TL-COUNT.
           PERFORM 7100-PRINT-TOTAL THRU 7100-EXIT.
           COMPUTE PROOF-TOTAL = OLD-BALANCE-TOTAL + DEPOSIT-TOTAL
               - WITHDRAWAL-TOTAL - CHARGE-TOTAL.
           DISPLAY 'BANKUPD OLD MASTERS   ' OLD-COUNT.
           DISPLAY 'BANKUPD TRANSACTIONS  ' TRANS-COUNT.
           DISPLAY 'BANKUPD REJECTED      ' REJECT-COUNT.
           DISPLAY 'BANKUPD NEW MASTERS   ' NEW-COUNT.
           IF PROOF-TOTAL = NEW-BALANCE-TOTAL
               DISPLAY 'BANKUPD FILE IS IN PROOF'
           ELSE
               DISPLAY 'BANKUPD *** OUT OF PROOF - CALL SUPERVISOR'
               MOVE 16 TO RETURN-CODE.
       7000-EXIT.
           EXIT.
      *
       7100-PRINT-TOTAL.
           MOVE '0' TO AUDIT-CC.
           MOVE TOTAL-LINE TO AUDIT-DATA.
           WRITE AUDIT-LINE.
       7100-EXIT.
           EXIT.
      ******************************************************************
      *    INPUT AND OUTPUT                                            *
      ******************************************************************
       8000-READ-OLD.
           READ OLD-MASTER INTO OLD-WORK
               AT END
                   MOVE HIGH-VALUES TO OLD-KEY
                   GO TO 8000-EXIT.
           MOVE OW-ACCOUNT TO OLD-KEY.
           IF OLD-KEY NOT > PRIOR-OLD-KEY
               DISPLAY 'BANKUPD MASTER SEQUENCE ERROR ' OLD-KEY
               GO TO 9900-ABORT.
           MOVE OLD-KEY TO PRIOR-OLD-KEY.
           ADD 1 TO OLD-COUNT.
       8000-EXIT.
           EXIT.
      *
       8100-READ-TRANS.
           READ TRANSACTION-FILE
               AT END
                   MOVE HIGH-VALUES TO TRANS-KEY
                   GO TO 8100-EXIT.
           MOVE TR-ACCOUNT TO TRANS-KEY.
           IF TRANS-KEY < PRIOR-TRANS-KEY
               DISPLAY 'BANKUPD TRANSACTION SEQUENCE ERROR ' TRANS-KEY
               GO TO 9900-ABORT.
           MOVE TRANS-KEY TO PRIOR-TRANS-KEY.
           ADD 1 TO TRANS-COUNT.
       8100-EXIT.
           EXIT.
      *
       8200-WRITE-NEW.
           WRITE NEW-MASTER-REC FROM MASTER-AREA.
           ADD 1 TO NEW-COUNT.
           ADD MA-BALANCE TO NEW-BALANCE-TOTAL.
       8200-EXIT.
           EXIT.
      *
       9900-ABORT.
           DISPLAY 'BANKUPD RUN TERMINATED'.
           CLOSE OLD-MASTER TRANSACTION-FILE NEW-MASTER AUDIT-REPORT.
           MOVE 16 TO RETURN-CODE.
           STOP RUN.
