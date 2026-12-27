       IDENTIFICATION DIVISION.
       PROGRAM-ID. LibOver.
      ******************************************************************
      * School library - overdue notices
      * Reads the open loans file and prints a notice line for every
      * book past its due date, with the fine owed to date.
      * Fine: 10 cents a school day for students (weekends are free),
      *       25 cents a day for staff, never more than the book price.
      ******************************************************************
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT Loan-File   ASSIGN TO "loans.txt"
                  ORGANIZATION IS LINE SEQUENTIAL
                  FILE STATUS  IS Loan-Status.
           SELECT Notice-File ASSIGN TO "notices.txt"
                  ORGANIZATION IS LINE SEQUENTIAL.

       DATA DIVISION.
       FILE SECTION.
       FD  Loan-File.
       01  Loan-Record.
           05  LN-Barcode              PIC X(8).
           05  LN-Title                PIC X(30).
           05  LN-Borrower             PIC X(20).
           05  LN-Borrower-Type        PIC X.
               88  Student-Loan        VALUE "S".
               88  Staff-Loan          VALUE "T".
           05  LN-Due-Date             PIC 9(8).
           05  LN-Price                PIC 9(3)V99.

       FD  Notice-File.
       01  Notice-Record               PIC X(100).

       WORKING-STORAGE SECTION.
       01  Loan-Status                 PIC XX.
       01  Loan-Eof                    PIC X      VALUE "N".
       01  Today                       PIC 9(8).
       01  Today-Parts REDEFINES Today.
           05  Today-Year              PIC 9(4).
           05  Today-Month             PIC 99.
           05  Today-Day               PIC 99.
       01  Today-Number                PIC 9(7)   COMP.
       01  Due-Number                  PIC 9(7)   COMP.
       01  Day-Number                  PIC 9(7)   COMP.
       01  Days-Late                   PIC 9(5)   COMP.
       01  Fine-Days                   PIC 9(5)   COMP.
       01  Weekday                     PIC 9      COMP.
       01  Fine                        PIC 9(3)V99.
       01  Totals.
           05  Loans-Read              PIC 9(5)   VALUE 0.
           05  Notices-Printed         PIC 9(5)   VALUE 0.
           05  Total-Fines             PIC 9(5)V99 VALUE 0.
       01  Total-Fines-Out             PIC $$,$$9.99.
       01  Notice-Line.
           05  NL-Borrower             PIC X(20).
           05  FILLER                  PIC X      VALUE SPACE.
           05  NL-Title                PIC X(30).
           05  FILLER                  PIC X(5)   VALUE " due ".
           05  NL-Due                  PIC 9999/99/99.
           05  NL-Days                 PIC ZZZ9.
           05  FILLER                  PIC X(10)  VALUE " days late".
           05  NL-Fine                 PIC $$$9.99.

       PROCEDURE DIVISION.
       Main-Section.
           ACCEPT Today FROM DATE YYYYMMDD
           COMPUTE Today-Number = FUNCTION INTEGER-OF-DATE (Today)
           OPEN INPUT Loan-File
           IF Loan-Status NOT = "00"
               DISPLAY "Cannot open loans.txt, status " Loan-Status
               STOP RUN
           END-IF
           OPEN OUTPUT Notice-File
           DISPLAY "Overdue notices for " Today-Month "/" Today-Day
                   "/" Today-Year
           PERFORM UNTIL Loan-Eof = "Y"
               READ Loan-File
                   AT END
                       MOVE "Y" TO Loan-Eof
                   NOT AT END
                       ADD 1 TO Loans-Read
                       IF LN-Due-Date < Today
                           PERFORM Write-Notice
                       END-IF
               END-READ
           END-PERFORM
           CLOSE Loan-File Notice-File
           MOVE Total-Fines TO Total-Fines-Out
           DISPLAY "Loans on file:   " Loans-Read
           DISPLAY "Notices printed: " Notices-Printed
           DISPLAY "Fines owed:      " Total-Fines-Out
           STOP RUN.

       Write-Notice.
           COMPUTE Due-Number = FUNCTION INTEGER-OF-DATE (LN-Due-Date)
           SUBTRACT Due-Number FROM Today-Number GIVING Days-Late
           IF Staff-Loan
               COMPUTE Fine = Days-Late * 0.25
           ELSE
               PERFORM Count-School-Days
               COMPUTE Fine = Fine-Days * 0.10
           END-IF
           IF Fine > LN-Price
               MOVE LN-Price TO Fine
           END-IF
           MOVE LN-Borrower TO NL-Borrower
           MOVE LN-Title    TO NL-Title
           MOVE LN-Due-Date TO NL-Due
           MOVE Days-Late   TO NL-Days
           MOVE Fine        TO NL-Fine
           WRITE Notice-Record FROM Notice-Line
           ADD 1    TO Notices-Printed
           ADD Fine TO Total-Fines.

      * Day 1 of the integer calendar (1 January 1601) was a Monday,
      * so MOD 7 gives 1-5 for weekdays, 6 Saturday, 0 Sunday.
       Count-School-Days.
           MOVE 0 TO Fine-Days
           COMPUTE Day-Number = Due-Number + 1
           PERFORM UNTIL Day-Number > Today-Number
               COMPUTE Weekday = FUNCTION MOD (Day-Number, 7)
               IF Weekday NOT = 0 AND Weekday NOT = 6
                   ADD 1 TO Fine-Days
               END-IF
               ADD 1 TO Day-Number
           END-PERFORM.
