       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S6-ABBREVIATED.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 9 VALUE 1.
       01 B PIC 9 VALUE 2.
       01 T PIC 9.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM CHECK-ALL VARYING A FROM 0 BY 1 UNTIL A > 4
           STOP RUN.
       CHECK-ALL.
           DISPLAY 'A=' A WITH NO ADVANCING
           IF A = 1 OR 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A = 1 OR 2 OR 3
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A > 1 AND < 4
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A NOT = 1 AND 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A NOT = 1 OR 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A = 1 OR NOT 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A = 1 OR NOT = 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A > 1 AND NOT > 3
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF NOT A = 1 OR 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF NOT (A = 1 OR 2)
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A = B OR 3 AND > 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A = 1 OR B = 2 AND 3
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A < 1 OR = 2 OR > 3
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A IS GREATER THAN OR EQUAL TO 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A IS LESS THAN OR EQUAL TO 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A <> 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A NOT < 1 AND NOT > 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A NOT = 1 AND NOT 2
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           IF A NOT > 1 OR NOT 3
               MOVE 1 TO T ELSE MOVE 0 TO T END-IF
           DISPLAY ' ' T WITH NO ADVANCING
           DISPLAY '.'.
