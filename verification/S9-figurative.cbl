       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S9-FIGURATIVE.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 X PIC X(5).
       01 Y PIC X(3) VALUE ALL 'AB'.
       01 H PIC X(2) VALUE HIGH-VALUES.
       01 L PIC X(2) VALUE LOW-VALUES.
       01 Q PIC X(2) VALUE QUOTES.
       01 N PIC 9(4).
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY '[' Y '][' H '][' L '][' Q ']'
           MOVE ALL 'XY' TO X
           DISPLAY '[' X ']'
           IF X = ALL 'XY' DISPLAY 'ALL EQ' ELSE DISPLAY 'ALL NE' END-IF
           MOVE HIGH-VALUES TO X
           IF X = HIGH-VALUES DISPLAY 'HI EQ' END-IF
           IF X > 'ZZZZZ' DISPLAY 'HI GT' END-IF
           MOVE LOW-VALUES TO X
           IF X = LOW-VALUES DISPLAY 'LO EQ' END-IF
           IF X < SPACES DISPLAY 'LO LT' END-IF
           MOVE QUOTES TO X
           DISPLAY '[' X ']'
           DISPLAY '[' QUOTE '][' HIGH-VALUE ']'
           DISPLAY '[' LOW-VALUE '][' ALL 'AB' ']'
           MOVE ALL '7' TO N
           DISPLAY '[' N ']'
           MOVE ALL '12' TO N
           DISPLAY '[' N ']'
           STOP RUN.
