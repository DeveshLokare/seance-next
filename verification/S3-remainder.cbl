       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S3-REMAINDER.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 Q PIC S99 VALUE 77.
       01 R PIC S99 VALUE 66.
       01 QD PIC 9V9.
       01 QR PIC 9.
       01 RM PIC S9V999.
       01 S PIC S9 VALUE 7.
       01 Z PIC 9 VALUE 0.
       01 N PIC S99 VALUE -17.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DIVIDE 17 BY 5 GIVING Q REMAINDER R
           DISPLAY 'INT [' Q '][' R ']'
           DIVIDE 5 INTO 17 GIVING Q REMAINDER R
           DISPLAY 'INTO [' Q '][' R ']'
           DIVIDE N BY 5 GIVING Q REMAINDER R
           DISPLAY 'NEG [' Q '][' R ']'
           DIVIDE 17 BY -5 GIVING Q REMAINDER R
           DISPLAY 'NEGD [' Q '][' R ']'
           DIVIDE 17 BY 7 GIVING QD REMAINDER RM
           DISPLAY 'DEC [' QD '][' RM ']'
           DIVIDE 17 BY 7 GIVING QD ROUNDED REMAINDER RM
           DISPLAY 'DECR [' QD '][' RM ']'
           DIVIDE 8 BY 3 GIVING QR ROUNDED REMAINDER R
           DISPLAY 'RND [' QR '][' R ']'
           MOVE 77 TO Q
           MOVE 66 TO R
           DIVIDE 17 BY Z GIVING Q REMAINDER R
               ON SIZE ERROR DISPLAY 'ZERO SE'
           END-DIVIDE
           DISPLAY 'ZERO [' Q '][' R ']'
           DIVIDE 17 BY Z GIVING Q REMAINDER R
           DISPLAY 'ZERON [' Q '][' R ']'
           DIVIDE 1000 BY 3 GIVING Q REMAINDER R
               ON SIZE ERROR DISPLAY 'QUO SE'
           END-DIVIDE
           DISPLAY 'QUO [' Q '][' R ']'
           DIVIDE 1000 BY 3 GIVING Q REMAINDER R
           DISPLAY 'QUON [' Q '][' R ']'
           DIVIDE 59 BY 30 GIVING Q REMAINDER S
               ON SIZE ERROR DISPLAY 'REM SE'
               NOT ON SIZE ERROR DISPLAY 'REM OK'
           END-DIVIDE
           DISPLAY 'REM [' Q '][' S ']'
           MOVE 5 TO Q
           DIVIDE 17 BY Q GIVING Q REMAINDER R
           DISPLAY 'SAME [' Q '][' R ']'
           STOP RUN.
