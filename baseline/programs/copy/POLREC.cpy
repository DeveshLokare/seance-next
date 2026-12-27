      ******************************************************************
      * POLREC   - AUTO POLICY RATING RECORD, 60 BYTES                 *
      ******************************************************************
           05  PR-POLICY-NO            PIC X(8).
           05  PR-INSURED-NAME         PIC X(22).
           05  PR-DRIVER-AGE           PIC 99.
           05  PR-TERRITORY            PIC X(3).
           05  PR-VEHICLE-CLASS        PIC XX.
           05  PR-VEHICLE-VALUE        PIC 9(6).
           05  PR-ACCIDENTS            PIC 9.
           05  PR-VIOLATIONS           PIC 9.
           05  PR-COVERAGE-CODE        PIC X.
               88  PR-LIABILITY-ONLY              VALUE 'L'.
               88  PR-FULL-COVERAGE               VALUE 'F'.
           05  PR-MULTI-CAR            PIC X.
               88  PR-HAS-MULTI-CAR               VALUE 'Y'.
           05  FILLER                  PIC X(13).
