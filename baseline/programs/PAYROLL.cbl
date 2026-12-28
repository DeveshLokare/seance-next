       IDENTIFICATION DIVISION.
       PROGRAM-ID. PAYROLL.
       AUTHOR. D ABERNETHY.
       INSTALLATION. OAKRIDGE FURNITURE MFG CO.
       DATE-WRITTEN. 10/17/92.
      ******************************************************************
      * BIWEEKLY PAYROLL CALCULATION AND REGISTER                      *
      *                                                                *
      * FILES                                                          *
      *   PAYCTL    ONE RECORD: PERIOD END DATE, FIRST CHECK NUMBER    *
      *   EMPMAST   EMPLOYEE MASTER, DEPARTMENT / EMPLOYEE SEQUENCE    *
      *   TIMECARD  HOURS, SAME SEQUENCE, ONE CARD PER WEEK            *
      *   EMPNEW    MASTER WITH NEW YEAR-TO-DATE FIGURES               *
      *   PAYCHECK  CHECK WRITER INPUT                                 *
      *   PAYREG    PAYROLL REGISTER WITH DEPARTMENT TOTALS            *
      *                                                                *
      * CHANGES                                                        *
      *   92-10-17 DA  FIRST VERSION                                   *
      *   94-01-05 DA  NEW WITHHOLDING TABLES                          *
      *   95-06-22 MJ  SAVINGS PLAN DEDUCTION                          *
      *   98-11-30 MJ  YEAR 2000 DATES                                 *
      ******************************************************************
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT CONTROL-FILE    ASSIGN TO PAYCTL
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT EMPLOYEE-FILE   ASSIGN TO EMPMAST
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT TIME-FILE       ASSIGN TO TIMECARD
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT NEW-EMPLOYEE    ASSIGN TO EMPNEW
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT CHECK-FILE      ASSIGN TO PAYCHECK
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT REGISTER-FILE   ASSIGN TO PAYREG
               ORGANIZATION IS LINE SEQUENTIAL.
       DATA DIVISION.
       FILE SECTION.
       FD  CONTROL-FILE.
       01  CONTROL-REC.
           05  CTL-PERIOD-END.
               10  CTL-YEAR            PIC 9(4).
               10  CTL-MONTH           PIC 99.
               10  CTL-DAY             PIC 99.
           05  CTL-FIRST-CHECK         PIC 9(6).
       FD  EMPLOYEE-FILE.
       01  EMPLOYEE-REC.
           COPY EMPREC REPLACING ==:TAG:== BY ==EM==.
       FD  TIME-FILE.
       01  TIME-REC.
           05  TC-DEPT                 PIC X(3).
           05  TC-EMP-NO               PIC 9(5).
           05  TC-WEEK                 PIC 9.
           05  TC-HOURS                PIC 9(3)V99.
           05  TC-SICK-HOURS           PIC 9(3)V99.
       FD  NEW-EMPLOYEE.
       01  NEW-EMPLOYEE-REC.
           COPY EMPREC REPLACING ==:TAG:== BY ==NE==.
       FD  CHECK-FILE.
       01  CHECK-REC.
           05  CK-NUMBER               PIC 9(6).
           05  CK-EMP-NO               PIC 9(5).
           05  CK-NAME                 PIC X(22).
           05  CK-DATE                 PIC 9(8).
           05  CK-AMOUNT               PIC 9(5)V99.
       FD  REGISTER-FILE.
       01  REGISTER-LINE               PIC X(132).

       WORKING-STORAGE SECTION.
       01  WS-SWITCHES.
           05  WS-EMP-EOF              PIC X       VALUE 'N'.
               88  EMP-EOF                         VALUE 'Y'.
           05  WS-TIME-EOF             PIC X       VALUE 'N'.
               88  TIME-EOF                        VALUE 'Y'.
       01  WS-KEYS.
           05  WS-EMP-KEY.
               10  WS-EK-DEPT          PIC X(3).
               10  WS-EK-EMP-NO        PIC 9(5).
           05  WS-TIME-KEY.
               10  WS-TK-DEPT          PIC X(3).
               10  WS-TK-EMP-NO        PIC 9(5).
           05  WS-SAVE-DEPT            PIC X(3).
       01  WS-CONSTANTS.
           05  WC-PERIODS              PIC 99      VALUE 26.
           05  WC-ALLOWANCE            PIC 9(5)V99 VALUE 2700.00.
           05  WC-SOC-SEC-RATE         PIC V9(4)   VALUE .0620.
           05  WC-SOC-SEC-LIMIT        PIC 9(6)V99 VALUE 68400.00.
           05  WC-MEDICARE-RATE        PIC V9(4)   VALUE .0145.
           05  WC-STATE-RATE           PIC V9(4)   VALUE .0310.
      *    ANNUAL WITHHOLDING BRACKETS: OVER, BASE TAX, PERCENT
       01  WS-SINGLE-VALUES.
           05  FILLER          PIC X(16)   VALUE '0000000000000000'.
           05  FILLER          PIC X(16)   VALUE '0026500000000150'.
           05  FILLER          PIC X(16)   VALUE '0270500036600280'.
           05  FILLER          PIC X(16)   VALUE '0595000127460310'.
           05  FILLER          PIC X(16)   VALUE '1345000359960360'.
       01  WS-SINGLE-TABLE REDEFINES WS-SINGLE-VALUES.
           05  WS-S-BRACKET OCCURS 5 TIMES.
               10  WS-S-OVER           PIC 9(6)V9.
               10  WS-S-BASE           PIC 9(5)V9.
               10  WS-S-PCT            PIC V999.
       01  WS-MARRIED-VALUES.
           05  FILLER          PIC X(16)   VALUE '0000000000000000'.
           05  FILLER          PIC X(16)   VALUE '0064500000000150'.
           05  FILLER          PIC X(16)   VALUE '0467000060375280'.
           05  FILLER          PIC X(16)   VALUE '1005000211015310'.
           05  FILLER          PIC X(16)   VALUE '1639000407555360'.
       01  WS-MARRIED-TABLE REDEFINES WS-MARRIED-VALUES.
           05  WS-M-BRACKET OCCURS 5 TIMES.
               10  WS-M-OVER           PIC 9(6)V9.
               10  WS-M-BASE           PIC 9(5)V9.
               10  WS-M-PCT            PIC V999.
       01  WS-SUB                      PIC S9(4)   COMP.
       01  WS-HOURS                    COMP-3.
           05  WS-REGULAR-HOURS        PIC S9(3)V99.
           05  WS-OVERTIME-HOURS       PIC S9(3)V99.
           05  WS-SICK-HOURS           PIC S9(3)V99.
           05  WS-WEEK-OVERTIME        PIC S9(3)V99.
       01  WS-PAY-FIELDS               COMP-3.
           05  WS-GROSS                PIC S9(6)V99.
           05  WS-HEALTH               PIC S9(5)V99.
           05  WS-SAVINGS              PIC S9(5)V99.
           05  WS-TAXABLE              PIC S9(6)V99.
           05  WS-ANNUAL-WAGE          PIC S9(8)V99.
           05  WS-ANNUAL-TAX           PIC S9(8)V99.
           05  WS-FEDERAL              PIC S9(6)V99.
           05  WS-STATE                PIC S9(6)V99.
           05  WS-SOC-SEC-WAGE         PIC S9(6)V99.
           05  WS-FICA                 PIC S9(6)V99.
           05  WS-NET                  PIC S9(6)V99.
       01  WS-DEPT-TOTALS              COMP-3.
           05  WD-HEADS                PIC S9(5)     VALUE ZERO.
           05  WD-GROSS                PIC S9(8)V99  VALUE ZERO.
           05  WD-FEDERAL              PIC S9(8)V99  VALUE ZERO.
           05  WD-STATE                PIC S9(8)V99  VALUE ZERO.
           05  WD-FICA                 PIC S9(8)V99  VALUE ZERO.
           05  WD-DEDUCTIONS           PIC S9(8)V99  VALUE ZERO.
           05  WD-NET                  PIC S9(8)V99  VALUE ZERO.
       01  WS-COMPANY-TOTALS           COMP-3.
           05  WT-HEADS                PIC S9(5)     VALUE ZERO.
           05  WT-GROSS                PIC S9(8)V99  VALUE ZERO.
           05  WT-FEDERAL              PIC S9(8)V99  VALUE ZERO.
           05  WT-STATE                PIC S9(8)V99  VALUE ZERO.
           05  WT-FICA                 PIC S9(8)V99  VALUE ZERO.
           05  WT-DEDUCTIONS           PIC S9(8)V99  VALUE ZERO.
           05  WT-NET                  PIC S9(8)V99  VALUE ZERO.
       01  WS-MISC.
           05  WS-NEXT-CHECK           PIC 9(6).
           05  WS-LINES                PIC S9(3)   COMP-3 VALUE +99.
           05  WS-PAGE                 PIC S9(3)   COMP-3 VALUE ZERO.
           05  WS-UNMATCHED            PIC 9(4)    VALUE ZERO.
           05  WS-NO-PAY               PIC 9(4)    VALUE ZERO.
       01  RH-1.
           05  FILLER                  PIC X(50)
               VALUE 'OAKRIDGE FURNITURE MFG CO    PAYROLL REGISTER'.
           05  FILLER                  PIC X(14)
               VALUE 'PERIOD ENDING '.
           05  RH-MONTH                PIC 99.
           05  FILLER                  PIC X       VALUE '/'.
           05  RH-DAY                  PIC 99.
           05  FILLER                  PIC X       VALUE '/'.
           05  RH-YEAR                 PIC 9(4).
           05  FILLER                  PIC X(10)   VALUE SPACES.
           05  FILLER                  PIC X(5)    VALUE 'PAGE '.
           05  RH-PAGE                 PIC ZZ9.
           05  FILLER                  PIC X(40)   VALUE SPACES.
       01  RH-2.
           05  FILLER                  PIC X(47)
               VALUE 'DEPT EMP NO  NAME                     REG    OT'.
           05  FILLER                  PIC X(44)
               VALUE '      GROSS    FEDERAL      STATE       FICA'.
           05  FILLER                  PIC X(41)
               VALUE '     DEDUCT         NET   CHECK'.
       01  RL-DETAIL.
           05  RL-DEPT                 PIC X(3).
           05  FILLER                  PIC XX      VALUE SPACES.
           05  RL-EMP-NO               PIC 9(5).
           05  FILLER                  PIC X(3)    VALUE SPACES.
           05  RL-NAME                 PIC X(22).
           05  RL-REGULAR              PIC ZZ9.99.
           05  RL-OVERTIME             PIC ZZ9.99
                                       BLANK WHEN ZERO.
           05  RL-MONEY.
               10  RL-GROSS            PIC ZZZZ,ZZ9.99.
               10  RL-FEDERAL          PIC ZZZZ,ZZ9.99.
               10  RL-STATE            PIC ZZZZ,ZZ9.99.
               10  RL-FICA             PIC ZZZZ,ZZ9.99.
               10  RL-DEDUCTIONS       PIC ZZZZ,ZZ9.99.
               10  RL-NET              PIC ZZZZZ,ZZ9.99.
           05  FILLER                  PIC XX      VALUE SPACES.
           05  RL-CHECK                PIC Z(6).
           05  FILLER                  PIC X(11)   VALUE SPACES.
       01  RL-TOTAL REDEFINES RL-DETAIL.
           05  RT-CAPTION              PIC X(35).
           05  RT-HEADS                PIC ZZ,ZZ9.
           05  FILLER                  PIC X(91).

       PROCEDURE DIVISION.
       0000-PAYROLL.
           PERFORM 1000-INITIALIZATION
           PERFORM 2000-PROCESS-EMPLOYEE
               UNTIL EMP-EOF
           PERFORM 2900-SKIP-UNMATCHED-TIME
               UNTIL TIME-EOF
           PERFORM 9000-END-OF-JOB
           STOP RUN.

       1000-INITIALIZATION.
           OPEN INPUT  CONTROL-FILE EMPLOYEE-FILE TIME-FILE
                OUTPUT NEW-EMPLOYEE CHECK-FILE REGISTER-FILE
           READ CONTROL-FILE
               AT END
                   DISPLAY 'PAYROLL: CONTROL RECORD MISSING'
                   MOVE 16 TO RETURN-CODE
                   STOP RUN
           END-READ
           CLOSE CONTROL-FILE
           MOVE CTL-MONTH       TO RH-MONTH
           MOVE CTL-DAY         TO RH-DAY
           MOVE CTL-YEAR        TO RH-YEAR
           MOVE CTL-FIRST-CHECK TO WS-NEXT-CHECK
           PERFORM 8000-READ-EMPLOYEE
           PERFORM 8100-READ-TIME
           MOVE EM-DEPT TO WS-SAVE-DEPT.

       2000-PROCESS-EMPLOYEE.
           IF EM-DEPT NOT = WS-SAVE-DEPT
               PERFORM 5000-DEPARTMENT-BREAK
           END-IF
           PERFORM 2900-SKIP-UNMATCHED-TIME
               UNTIL WS-TIME-KEY NOT < WS-EMP-KEY
           PERFORM 2100-COLLECT-HOURS
           PERFORM 3000-GROSS-PAY
           IF WS-GROSS > ZERO
               PERFORM 3100-DEDUCTIONS
               PERFORM 3200-FEDERAL-TAX
               PERFORM 3300-OTHER-TAXES
               COMPUTE WS-NET = WS-GROSS - WS-HEALTH - WS-SAVINGS
                   - WS-FEDERAL - WS-STATE - WS-FICA
               PERFORM 4000-WRITE-CHECK
               PERFORM 4100-PRINT-DETAIL
               PERFORM 4200-ADD-TO-TOTALS
           ELSE
               DISPLAY 'PAYROLL: NO PAY FOR ' EM-EMP-NO ' ' EM-NAME
               ADD 1 TO WS-NO-PAY
               INITIALIZE WS-PAY-FIELDS
           END-IF
           PERFORM 4300-WRITE-NEW-MASTER
           PERFORM 8000-READ-EMPLOYEE.

      * OVERTIME IS WORKED OUT WEEK BY WEEK, OVER 40 HOURS
       2100-COLLECT-HOURS.
           INITIALIZE WS-HOURS
           PERFORM UNTIL WS-TIME-KEY NOT = WS-EMP-KEY
               IF TC-HOURS > 40
                   COMPUTE WS-WEEK-OVERTIME = TC-HOURS - 40
                   ADD WS-WEEK-OVERTIME TO WS-OVERTIME-HOURS
                   ADD 40 TO WS-REGULAR-HOURS
               ELSE
                   ADD TC-HOURS TO WS-REGULAR-HOURS
               END-IF
               ADD TC-SICK-HOURS TO WS-SICK-HOURS
               PERFORM 8100-READ-TIME
           END-PERFORM.

       2900-SKIP-UNMATCHED-TIME.
           DISPLAY 'PAYROLL: TIME CARD WITHOUT EMPLOYEE ' WS-TIME-KEY
           ADD 1 TO WS-UNMATCHED
           PERFORM 8100-READ-TIME.

       3000-GROSS-PAY.
           EVALUATE TRUE
               WHEN EM-HOURLY
                   COMPUTE WS-GROSS ROUNDED =
                       EM-RATE * (WS-REGULAR-HOURS + WS-SICK-HOURS)
                       + EM-RATE * 1.5 * WS-OVERTIME-HOURS
               WHEN EM-SALARIED
                   MOVE EM-RATE TO WS-GROSS
                   MOVE 80 TO WS-REGULAR-HOURS
                   MOVE ZERO TO WS-OVERTIME-HOURS
               WHEN OTHER
                   DISPLAY 'PAYROLL: PAY TYPE ' EM-PAY-TYPE
                           ' INVALID FOR ' EM-EMP-NO
                   MOVE ZERO TO WS-GROSS
           END-EVALUATE.

       3100-DEDUCTIONS.
           EVALUATE EM-HEALTH-PLAN
               WHEN '1'    MOVE 24.50 TO WS-HEALTH
               WHEN '2'    MOVE 51.75 TO WS-HEALTH
               WHEN '3'    MOVE 78.20 TO WS-HEALTH
               WHEN OTHER  MOVE ZERO  TO WS-HEALTH
           END-EVALUATE
           COMPUTE WS-SAVINGS ROUNDED =
               WS-GROSS * EM-SAVINGS-PCT / 100
           SUBTRACT WS-HEALTH WS-SAVINGS FROM WS-GROSS
               GIVING WS-TAXABLE.

       3200-FEDERAL-TAX.
           COMPUTE WS-ANNUAL-WAGE = WS-TAXABLE * WC-PERIODS
               - EM-ALLOWANCES * WC-ALLOWANCE
           IF WS-ANNUAL-WAGE < ZERO
               MOVE ZERO TO WS-ANNUAL-WAGE
           END-IF
           IF EM-MARRIED
               PERFORM VARYING WS-SUB FROM 5 BY -1
                   UNTIL WS-SUB = 1
                      OR WS-ANNUAL-WAGE > WS-M-OVER (WS-SUB)
                   CONTINUE
               END-PERFORM
               COMPUTE WS-ANNUAL-TAX ROUNDED = WS-M-BASE (WS-SUB)
                   + (WS-ANNUAL-WAGE - WS-M-OVER (WS-SUB))
                   * WS-M-PCT (WS-SUB)
           ELSE
               PERFORM VARYING WS-SUB FROM 5 BY -1
                   UNTIL WS-SUB = 1
                      OR WS-ANNUAL-WAGE > WS-S-OVER (WS-SUB)
                   CONTINUE
               END-PERFORM
               COMPUTE WS-ANNUAL-TAX ROUNDED = WS-S-BASE (WS-SUB)
                   + (WS-ANNUAL-WAGE - WS-S-OVER (WS-SUB))
                   * WS-S-PCT (WS-SUB)
           END-IF
           DIVIDE WS-ANNUAL-TAX BY WC-PERIODS
               GIVING WS-FEDERAL ROUNDED.

       3300-OTHER-TAXES.
           COMPUTE WS-STATE ROUNDED = WS-TAXABLE * WC-STATE-RATE
           SUBTRACT WS-HEALTH FROM WS-GROSS GIVING WS-SOC-SEC-WAGE
           IF EM-YTD-GROSS NOT < WC-SOC-SEC-LIMIT
               MOVE ZERO TO WS-SOC-SEC-WAGE
           ELSE
               IF EM-YTD-GROSS + WS-SOC-SEC-WAGE > WC-SOC-SEC-LIMIT
                   COMPUTE WS-SOC-SEC-WAGE =
                       WC-SOC-SEC-LIMIT - EM-YTD-GROSS
               END-IF
           END-IF
           COMPUTE WS-FICA ROUNDED =
               WS-SOC-SEC-WAGE * WC-SOC-SEC-RATE
               + (WS-GROSS - WS-HEALTH) * WC-MEDICARE-RATE.

       4000-WRITE-CHECK.
           MOVE WS-NEXT-CHECK  TO CK-NUMBER
           MOVE EM-EMP-NO      TO CK-EMP-NO
           MOVE EM-NAME        TO CK-NAME
           MOVE CTL-PERIOD-END TO CK-DATE
           MOVE WS-NET         TO CK-AMOUNT
           WRITE CHECK-REC.

       4100-PRINT-DETAIL.
           IF WS-LINES > 55
               PERFORM 4900-PAGE-HEADINGS
           END-IF
           MOVE SPACES            TO RL-DETAIL
           MOVE EM-DEPT           TO RL-DEPT
           MOVE EM-EMP-NO         TO RL-EMP-NO
           MOVE EM-NAME           TO RL-NAME
           ADD WS-REGULAR-HOURS WS-SICK-HOURS GIVING RL-REGULAR
           MOVE WS-OVERTIME-HOURS TO RL-OVERTIME
           MOVE WS-GROSS          TO RL-GROSS
           MOVE WS-FEDERAL        TO RL-FEDERAL
           MOVE WS-STATE          TO RL-STATE
           MOVE WS-FICA           TO RL-FICA
           ADD WS-HEALTH WS-SAVINGS GIVING RL-DEDUCTIONS
           MOVE WS-NET            TO RL-NET
           MOVE WS-NEXT-CHECK     TO RL-CHECK
           WRITE REGISTER-LINE FROM RL-DETAIL
           ADD 1 TO WS-LINES
           ADD 1 TO WS-NEXT-CHECK.

       4200-ADD-TO-TOTALS.
           ADD 1          TO WD-HEADS
           ADD WS-GROSS   TO WD-GROSS
           ADD WS-FEDERAL TO WD-FEDERAL
           ADD WS-STATE   TO WD-STATE
           ADD WS-FICA    TO WD-FICA
           ADD WS-HEALTH WS-SAVINGS TO WD-DEDUCTIONS
           ADD WS-NET     TO WD-NET.

       4300-WRITE-NEW-MASTER.
           MOVE EMPLOYEE-REC TO NEW-EMPLOYEE-REC
           ADD WS-GROSS   TO NE-YTD-GROSS
           ADD WS-FEDERAL TO NE-YTD-FEDERAL
           ADD WS-FICA    TO NE-YTD-FICA
           ADD WS-NET     TO NE-YTD-NET
           WRITE NEW-EMPLOYEE-REC.

       4900-PAGE-HEADINGS.
           ADD 1 TO WS-PAGE
           MOVE WS-PAGE TO RH-PAGE
           IF WS-PAGE > 1
               MOVE SPACES TO REGISTER-LINE
               WRITE REGISTER-LINE AFTER ADVANCING PAGE
           END-IF
           WRITE REGISTER-LINE FROM RH-1
           WRITE REGISTER-LINE FROM RH-2
           MOVE SPACES TO REGISTER-LINE
           WRITE REGISTER-LINE
           MOVE 3 TO WS-LINES.

       5000-DEPARTMENT-BREAK.
           MOVE SPACES TO RL-DETAIL
           STRING 'DEPARTMENT ' WS-SAVE-DEPT ' TOTAL'
               DELIMITED BY SIZE INTO RT-CAPTION
           MOVE WD-HEADS      TO RT-HEADS
           MOVE WD-GROSS      TO RL-GROSS
           MOVE WD-FEDERAL    TO RL-FEDERAL
           MOVE WD-STATE      TO RL-STATE
           MOVE WD-FICA       TO RL-FICA
           MOVE WD-DEDUCTIONS TO RL-DEDUCTIONS
           MOVE WD-NET        TO RL-NET
           WRITE REGISTER-LINE FROM RL-DETAIL
           MOVE SPACES TO REGISTER-LINE
           WRITE REGISTER-LINE
           ADD 2 TO WS-LINES
           ADD WD-HEADS      TO WT-HEADS
           ADD WD-GROSS      TO WT-GROSS
           ADD WD-FEDERAL    TO WT-FEDERAL
           ADD WD-STATE      TO WT-STATE
           ADD WD-FICA       TO WT-FICA
           ADD WD-DEDUCTIONS TO WT-DEDUCTIONS
           ADD WD-NET        TO WT-NET
           INITIALIZE WS-DEPT-TOTALS
           MOVE EM-DEPT TO WS-SAVE-DEPT.

       8000-READ-EMPLOYEE.
           READ EMPLOYEE-FILE
               AT END
                   SET EMP-EOF TO TRUE
                   MOVE HIGH-VALUES TO WS-EMP-KEY
               NOT AT END
                   MOVE EM-DEPT   TO WS-EK-DEPT
                   MOVE EM-EMP-NO TO WS-EK-EMP-NO
           END-READ.

       8100-READ-TIME.
           READ TIME-FILE
               AT END
                   SET TIME-EOF TO TRUE
                   MOVE HIGH-VALUES TO WS-TIME-KEY
               NOT AT END
                   MOVE TC-DEPT   TO WS-TK-DEPT
                   MOVE TC-EMP-NO TO WS-TK-EMP-NO
           END-READ.

       9000-END-OF-JOB.
           PERFORM 5000-DEPARTMENT-BREAK
           MOVE SPACES        TO RL-DETAIL
           MOVE 'COMPANY TOTAL' TO RT-CAPTION
           MOVE WT-HEADS      TO RT-HEADS
           MOVE WT-GROSS      TO RL-GROSS
           MOVE WT-FEDERAL    TO RL-FEDERAL
           MOVE WT-STATE      TO RL-STATE
           MOVE WT-FICA       TO RL-FICA
           MOVE WT-DEDUCTIONS TO RL-DEDUCTIONS
           MOVE WT-NET        TO RL-NET
           WRITE REGISTER-LINE FROM RL-DETAIL
           CLOSE EMPLOYEE-FILE TIME-FILE NEW-EMPLOYEE
                 CHECK-FILE REGISTER-FILE
           DISPLAY 'PAYROLL: EMPLOYEES PAID       ' WT-HEADS
           DISPLAY 'PAYROLL: EMPLOYEES WITHOUT PAY ' WS-NO-PAY
           DISPLAY 'PAYROLL: UNMATCHED TIME CARDS  ' WS-UNMATCHED
           MOVE WT-GROSS TO RL-GROSS
           DISPLAY 'PAYROLL: TOTAL GROSS ' RL-GROSS
           MOVE WT-NET TO RL-NET
           DISPLAY 'PAYROLL: TOTAL NET  ' RL-NET.
