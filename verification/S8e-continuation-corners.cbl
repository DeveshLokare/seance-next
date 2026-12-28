       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S8E.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 9(3) VALUE 5.
       01 B PIC 9(
      -    2) VALUE 7.
       01 AB PIC 9 VALUE 3.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY '[BLANK

      -
      D    DISPLAY 'DEBUG'
      -    'BETWEEN]'.
           DISPLAY '[*> OPEN
      -    '*> STILL OPEN]'.
           DISPLAY A *> COMMENT
      -    B.
           IF A >
      -    = 5 DISPLAY '[GE]'.
           DISPLAY '['
      -    A ']'.
      -    DISPLAY '[' B ']'.
           DISPLAY '[CLOSED'
      -    'NEW]'.
           DISPLAY '[LEAD
      -    '    SPACES
      -    ' KEPT]'.
           STOP RUN.
