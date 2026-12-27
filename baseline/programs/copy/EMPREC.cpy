      *-----------------------------------------------------------------
      * EMPREC   EMPLOYEE MASTER RECORD (100 BYTES)
      *          COPY WITH REPLACING ==:TAG:== BY ==XX==
      *-----------------------------------------------------------------
           05  :TAG:-EMP-NO            PIC 9(5).
           05  :TAG:-NAME              PIC X(22).
           05  :TAG:-DEPT              PIC X(3).
           05  :TAG:-PAY-TYPE          PIC X.
               88  :TAG:-HOURLY                   VALUE 'H'.
               88  :TAG:-SALARIED                 VALUE 'S'.
           05  :TAG:-RATE              PIC 9(5)V99.
           05  :TAG:-FILING            PIC X.
               88  :TAG:-SINGLE                   VALUE 'S'.
               88  :TAG:-MARRIED                  VALUE 'M'.
           05  :TAG:-ALLOWANCES        PIC 99.
           05  :TAG:-HEALTH-PLAN       PIC X.
           05  :TAG:-SAVINGS-PCT       PIC 99.
           05  :TAG:-YTD-GROSS         PIC 9(7)V99.
           05  :TAG:-YTD-FEDERAL       PIC 9(7)V99.
           05  :TAG:-YTD-FICA          PIC 9(6)V99.
           05  :TAG:-YTD-NET           PIC 9(7)V99.
           05  FILLER                  PIC X(21).
