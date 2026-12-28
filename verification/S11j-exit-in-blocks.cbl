       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S11J.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 9 VALUE 0.
       01 B PIC 99 VALUE 0.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM VARYING A FROM 1 BY 1 UNTIL A > 3
               DISPLAY 'A = ' A
               PERFORM BLOCKS-PARA
               PERFORM SENTENCES-PARA
           END-PERFORM.
           EXIT.
           PERFORM LAST-PARA.
           STOP RUN.
       BLOCKS-PARA.
           EVALUATE A
               WHEN 1 EXIT DISPLAY 'ONE'
               WHEN 2 IF B = 0 EXIT ELSE DISPLAY 'B' END-IF
               WHEN OTHER EXIT
           END-EVALUATE
           IF A = 1 EXIT ELSE DISPLAY 'NOT ONE' EXIT END-IF
           PERFORM 2 TIMES EXIT END-PERFORM
           MOVE 98 TO B
           ADD A TO B
               ON SIZE ERROR EXIT
               NOT ON SIZE ERROR DISPLAY 'FITS' EXIT
           END-ADD
           EXIT
           DISPLAY 'B = ' B.
       SENTENCES-PARA.
           EXIT.
           IF A = 2 EXIT ELSE NEXT SENTENCE END-IF
           DISPLAY 'TWO'.
           EXIT. EXIT.
           DISPLAY 'END'.
       LAST-PARA.
           DISPLAY 'LAST'
           EXIT.
