       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S13.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 G.
          02.
             03 A PIC 9 VALUE 1.
          02 FILLER.
             03 B PIC 9 VALUE 2.
       01 PIC X VALUE 'Z'.
       01 FILLER PIC X VALUE 'N'.
          88 EOF VALUE 'Y'.
          88 NOT-EOF VALUE 'N'.
       77 K PIC 9 VALUE 3.
          88 K3 VALUE 3.
       01 X PIC X(3) VALUE '005'.
          88 X5 VALUE 5.
          88 X005 VALUE 005.
          88 XZ VALUE ZEROS.
          88 XH VALUE HIGH-VALUES.
          88 XL VALUE LOW-VALUES.
          88 XA VALUE ALL 'AB'.
          88 XQ VALUE QUOTE.
          88 XR VALUE LOW-VALUES THRU 'B'.
       01 N PIC S9(3)V9 VALUE -1.
          88 NR VALUES ARE -1.55 THRU ZERO, 7.25.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY A B
           IF NOT EOF DISPLAY 'NOT EOF' END-IF
           SET EOF TO TRUE
           IF EOF AND K3 DISPLAY 'EOF' END-IF
           IF (NOT-EOF) OR (K3 AND NOT NOT-EOF) DISPLAY 'P' END-IF
           PERFORM UNTIL K3 DISPLAY 'NO' END-PERFORM
           IF X5 DISPLAY 'X5' END-IF
           IF X005 DISPLAY 'X005' END-IF
           SET X5 TO TRUE DISPLAY '[' X ']'
           SET XZ TO TRUE DISPLAY '[' X ']'
           IF XZ AND XR DISPLAY 'XZ XR' END-IF
           SET XH TO TRUE
           IF X = HIGH-VALUES AND XH AND NOT XR DISPLAY 'XH' END-IF
           SET XL TO TRUE
           IF X = LOW-VALUES AND XL AND XR DISPLAY 'XL' END-IF
           SET XA TO TRUE DISPLAY '[' X ']'
           IF XA DISPLAY 'XA' END-IF
           SET XQ TO TRUE DISPLAY '[' X ']'
           IF XQ DISPLAY 'XQ' END-IF
           IF NR DISPLAY 'NR' END-IF
           SET NR TO TRUE DISPLAY N
           IF NR DISPLAY 'NR' END-IF
           STOP RUN.
