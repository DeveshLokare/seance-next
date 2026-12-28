       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S21-POINT-LITERALS.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 N PIC S9(3)V9(3) VALUE .125.
       01 M PIC S9(3)V9(3) VALUE 2.
       01 V PIC SV99 VALUE -.25.
       01 P PIC 9V99 VALUE .50.
          88 P-HALF VALUES .5 .7 THRU .9.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY .5 ' ' .50 ' ' -.5 ' ' +.5 ' ' .000.
           DISPLAY .5,.6;.7.
           DISPLAY .123456789012345678.
           DISPLAY N ' ' M ' ' V ' ' P.
           MOVE -.1239 TO N.
           DISPLAY N.
           ADD .5 .25 TO N.
           DISPLAY N.
           COMPUTE N ROUNDED = (.5 + M - .25)*.33 / .7.
           DISPLAY N.
           MULTIPLY .5 BY M.
           DISPLAY M.
           IF P-HALF DISPLAY 'HALF'.
           IF P >.4 AND P=.5 DISPLAY 'BETWEEN'.
           IF P = (.4 OR .5) DISPLAY 'LIST'.
           EVALUATE P
               WHEN .4 THRU .6 DISPLAY 'RANGE'
           END-EVALUATE.
           STOP RUN.
