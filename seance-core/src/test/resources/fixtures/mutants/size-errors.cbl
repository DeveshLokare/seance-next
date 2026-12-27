       IDENTIFICATION DIVISION.
       PROGRAM-ID. SIZE-ERRORS.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-A         PIC 99.
       01 WS-B         PIC 9(3).
       01 WS-C         PIC 9.
       01 WS-Q         PIC 99V9.
       01 WS-R         PIC 9V9.
       01 WS-T         PIC S9(2).
       PROCEDURE DIVISION.
       MAIN-PARA.
           ACCEPT WS-A.
           ACCEPT WS-B.
           ACCEPT WS-C.
           COMPUTE WS-T ROUNDED = WS-A * 1.5
               ON SIZE ERROR DISPLAY 'T TOO LARGE'
               NOT ON SIZE ERROR DISPLAY 'T FITS'
           END-COMPUTE.
           ADD WS-B TO WS-T ON SIZE ERROR DISPLAY 'SUM TOO LARGE'.
           SUBTRACT WS-C FROM WS-B NOT ON SIZE ERROR DISPLAY 'LESS'.
           DIVIDE WS-B BY WS-C GIVING WS-Q ROUNDED REMAINDER WS-R
               ON SIZE ERROR DISPLAY 'NO QUOTIENT'
               NOT ON SIZE ERROR DISPLAY 'QUOTIENT'
           END-DIVIDE.
           DISPLAY WS-A ' ' WS-B ' ' WS-C ' ' WS-Q ' ' WS-R ' ' WS-T.
           ADD 60 TO WS-A WS-B WS-T
               ON SIZE ERROR DISPLAY 'ONE IS FULL'
               NOT ON SIZE ERROR DISPLAY 'ALL FIT'
           END-ADD.
           DIVIDE WS-C INTO WS-B NOT ON SIZE ERROR DISPLAY 'DIVIDED'.
           DISPLAY WS-A ' ' WS-B ' ' WS-T.
           STOP RUN.
