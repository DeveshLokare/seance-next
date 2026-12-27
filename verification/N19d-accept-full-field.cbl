       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-N19D-ACCEPT-FULL-FIELD.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 N1 PIC 9.
       01 N3 PIC 9(3).
       01 N5 PIC 9(5).
       01 D1 PIC S9(3)V9.
       01 F2 PIC V99.
       PROCEDURE DIVISION.
       MAIN-PARA.
           ACCEPT N1
           DISPLAY '7x [' N1 ']'
           ACCEPT N3
           DISPLAY '5- [' N3 ']'
           ACCEPT N3
           DISPLAY '4e [' N3 ']'
           ACCEPT N3
           DISPLAY 'x4 [' N3 ']'
           ACCEPT N3
           DISPLAY '2.+ [' N3 ']'
           ACCEPT N3
           DISPLAY '1 2 [' N3 ']'
           ACCEPT N5
           DISPLAY '8cx!E [' N5 ']'
           ACCEPT N5
           DISPLAY '12.x [' N5 ']'
           ACCEPT N5
           DISPLAY '1..5 [' N5 ']'
           ACCEPT D1
           DISPLAY '3.5- [' D1 ']'
           ACCEPT D1
           DISPLAY '-5- [' D1 ']'
           ACCEPT D1
           DISPLAY '5- [' D1 ']'
           ACCEPT D1
           DISPLAY '1.2. [' D1 ']'
           ACCEPT F2
           DISPLAY '.x1 [' F2 ']'
           ACCEPT F2
           DISPLAY '.12 [' F2 ']'
           STOP RUN.
