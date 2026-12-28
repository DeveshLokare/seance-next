       IDENTIFICATION DIVISION.
       PROGRAM-ID. MENU.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-CODE      PIC 99.
       01 WS-LETTER    PIC X.
       01 WS-WEIGHT    PIC S9(3)V9.
       01 WS-ZONE      PIC X(3).
       PROCEDURE DIVISION.
       MAIN-PARA.
           ACCEPT WS-CODE.
           ACCEPT WS-LETTER.
           ACCEPT WS-WEIGHT.
           ACCEPT WS-ZONE.
           EVALUATE WS-CODE
               WHEN 1
                   DISPLAY 'ONE'
               WHEN 2
               WHEN 3
                   DISPLAY 'TWO OR THREE'
               WHEN 10 THRU 19
                   DISPLAY 'TEENS'
               WHEN 21 THRU 29
                   DISPLAY 'TWENTIES'
               WHEN NOT 0 THRU 80
                   DISPLAY 'HIGH'
               WHEN ZERO
                   DISPLAY 'NONE'
               WHEN OTHER
                   DISPLAY 'OTHER'
           END-EVALUATE.
           EVALUATE WS-LETTER ALSO TRUE
               WHEN 'A' ALSO WS-WEIGHT > 10
                   DISPLAY 'A, HEAVY'
               WHEN 'A' ALSO ANY
                   DISPLAY 'A'
               WHEN 'C' THRU 'F' ALSO WS-WEIGHT NOT = 0
                   DISPLAY 'C TO F'
               WHEN SPACE ALSO ANY
                   DISPLAY 'BLANK'
               WHEN OTHER
                   DISPLAY 'ANOTHER LETTER'
           END-EVALUATE.
           EVALUATE TRUE
               WHEN WS-WEIGHT < -20.5
                   DISPLAY 'VERY LOW'
               WHEN WS-WEIGHT = (.5 OR 1.5 OR 2.5)
                   DISPLAY 'A HALF'
               WHEN WS-WEIGHT > 0 AND < 30
                   DISPLAY 'LIGHT'
               WHEN WS-WEIGHT IS NEGATIVE
                   DISPLAY 'NEGATIVE'
               WHEN OTHER
                   DISPLAY 'HEAVY'
           END-EVALUATE.
           EVALUATE WS-ZONE
               WHEN 'EU'
                   DISPLAY 'EUROPE'
               WHEN 'NA' THRU 'NZ'
                   DISPLAY 'N ZONES'
               WHEN > 'US'
                   DISPLAY 'BEHIND US'
               WHEN OTHER
                   DISPLAY 'ELSEWHERE'
           END-EVALUATE.
           STOP RUN.
