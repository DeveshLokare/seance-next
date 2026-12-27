      * LIMITS, SIGNS, LARGE INTERMEDIATE RESULTS AND ZERO DIVISORS.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S1F-SIZE-ERROR-VALUES.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 99 VALUE 95.
       01 P PIC 99 VALUE 60.
       01 Q PIC 999 VALUE 60.
       01 S PIC S99 VALUE -95.
       01 V PIC V99 VALUE 0.50.
       01 SV PIC SV99 VALUE -0.50.
       01 W PIC S9V99 VALUE -9.50.
       01 X9 PIC 9(18) VALUE 999999999999999999.
       01 Y9 PIC S9(18) VALUE -999999999999999999.
       01 F9 PIC V9(17) VALUE 0.00000000000000001.
       01 L PIC 9(18) VALUE 7.
       01 Z PIC 9 VALUE 0.
       01 T1 PIC 9.
       01 T5 PIC 9(5).
       01 T10 PIC 9(10).
       PROCEDURE DIVISION.
       MAIN-PARA.
           ADD 5 TO P P
               ON SIZE ERROR DISPLAY 'S ' P
               NOT ON SIZE ERROR DISPLAY 'N ' P.
           ADD P TO P Q
               ON SIZE ERROR DISPLAY 'S ' P ' ' Q
               NOT ON SIZE ERROR DISPLAY 'N ' P ' ' Q.
           ADD P TO P Q
               ON SIZE ERROR DISPLAY 'S ' P ' ' Q
               NOT ON SIZE ERROR DISPLAY 'N ' P ' ' Q.
           ADD 200 TO P Q P
               ON SIZE ERROR DISPLAY 'S ' P ' ' Q
               NOT ON SIZE ERROR DISPLAY 'N ' P ' ' Q.
           ADD Q TO Q Q
               ON SIZE ERROR DISPLAY 'S ' Q
               NOT ON SIZE ERROR DISPLAY 'N ' Q.
           ADD 1 TO A A A A A A
               ON SIZE ERROR DISPLAY 'S ' A
               NOT ON SIZE ERROR DISPLAY 'N ' A.
           SUBTRACT 105 FROM A
               ON SIZE ERROR DISPLAY 'S ' A
               NOT ON SIZE ERROR DISPLAY 'N ' A.
           SUBTRACT 200 FROM A
               ON SIZE ERROR DISPLAY 'S ' A
               NOT ON SIZE ERROR DISPLAY 'N ' A.
           SUBTRACT 5 FROM S
               ON SIZE ERROR DISPLAY 'S ' S
               NOT ON SIZE ERROR DISPLAY 'N ' S.
           ADD -4 TO S
               ON SIZE ERROR DISPLAY 'S ' S
               NOT ON SIZE ERROR DISPLAY 'N ' S.
           ADD -1 TO S
               ON SIZE ERROR DISPLAY 'S ' S
               NOT ON SIZE ERROR DISPLAY 'N ' S.
           ADD 0.50 TO V
               ON SIZE ERROR DISPLAY 'S ' V
               NOT ON SIZE ERROR DISPLAY 'N ' V.
           ADD 0.49 TO V
               ON SIZE ERROR DISPLAY 'S ' V
               NOT ON SIZE ERROR DISPLAY 'N ' V.
           ADD 0.009 TO V ROUNDED
               ON SIZE ERROR DISPLAY 'S ' V
               NOT ON SIZE ERROR DISPLAY 'N ' V.
           SUBTRACT 0.50 FROM SV
               ON SIZE ERROR DISPLAY 'S ' SV
               NOT ON SIZE ERROR DISPLAY 'N ' SV.
           SUBTRACT 1 FROM V
               ON SIZE ERROR DISPLAY 'S ' V
               NOT ON SIZE ERROR DISPLAY 'N ' V.
           SUBTRACT 0.49 FROM W
               ON SIZE ERROR DISPLAY 'S ' W
               NOT ON SIZE ERROR DISPLAY 'N ' W.
           SUBTRACT 0.005 FROM W ROUNDED
               ON SIZE ERROR DISPLAY 'S ' W
               NOT ON SIZE ERROR DISPLAY 'N ' W.
           ADD 1 TO X9
               ON SIZE ERROR DISPLAY 'S ' X9
               NOT ON SIZE ERROR DISPLAY 'N ' X9.
           SUBTRACT 1 FROM Y9
               ON SIZE ERROR DISPLAY 'S ' Y9
               NOT ON SIZE ERROR DISPLAY 'N ' Y9.
           MULTIPLY X9 BY X9
               ON SIZE ERROR DISPLAY 'S ' X9
               NOT ON SIZE ERROR DISPLAY 'N ' X9.
           COMPUTE L = X9 ** 50
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = X9 ** 50 / X9 ** 49
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = (X9 ** 20) * 0
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = 1 / F9
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = 1 / F9 / 10
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = F9 ** 20
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = 7 ** 21
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = 7 ** 22
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = 2 ** 64
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = 5 - (3 + (2 - 1 / (Z * 7)))
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = 1 / (1 / Z)
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = 0 * (1 / Z)
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           COMPUTE L = 5 / 0
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           DIVIDE 0 INTO L
               ON SIZE ERROR DISPLAY 'S ' L
               NOT ON SIZE ERROR DISPLAY 'N ' L.
           DIVIDE Z INTO Z
               ON SIZE ERROR DISPLAY 'S ' Z
               NOT ON SIZE ERROR DISPLAY 'N ' Z.
           COMPUTE A = 100
               ON SIZE ERROR DISPLAY 'S ' A
               NOT ON SIZE ERROR DISPLAY 'N ' A.
           COMPUTE A ROUNDED = 99.5
               ON SIZE ERROR DISPLAY 'S ' A
               NOT ON SIZE ERROR DISPLAY 'N ' A.
           COMPUTE A = -5
               ON SIZE ERROR DISPLAY 'S ' A
               NOT ON SIZE ERROR DISPLAY 'N ' A.
           COMPUTE A = X9
               ON SIZE ERROR DISPLAY 'S ' A
               NOT ON SIZE ERROR DISPLAY 'N ' A.
           COMPUTE A = 100 / 3 * 3
               ON SIZE ERROR DISPLAY 'S ' A
               NOT ON SIZE ERROR DISPLAY 'N ' A.
           COMPUTE T1 = 10 - 1
               ON SIZE ERROR DISPLAY 'S ' T1
               NOT ON SIZE ERROR DISPLAY 'N ' T1.
           ADD 1 TO T1
               ON SIZE ERROR DISPLAY 'S ' T1
               NOT ON SIZE ERROR DISPLAY 'N ' T1.
           COMPUTE T5 = 10 ** 5 - 1
               ON SIZE ERROR DISPLAY 'S ' T5
               NOT ON SIZE ERROR DISPLAY 'N ' T5.
           ADD 1 TO T5
               ON SIZE ERROR DISPLAY 'S ' T5
               NOT ON SIZE ERROR DISPLAY 'N ' T5.
           COMPUTE T10 = 10 ** 10 - 1
               ON SIZE ERROR DISPLAY 'S ' T10
               NOT ON SIZE ERROR DISPLAY 'N ' T10.
           ADD 1 TO T10
               ON SIZE ERROR DISPLAY 'S ' T10
               NOT ON SIZE ERROR DISPLAY 'N ' T10.
           STOP RUN.
