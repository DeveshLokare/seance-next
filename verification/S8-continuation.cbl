       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S8.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY '[AAAAAAAAAABBBBBBBBBBCCCCCCCCCCDDDDDDDDDDEEEEEE
      -    'TAIL]'
           DISPLAY '[SHORT
      -    'NEXT]'
           DISPLAY '[THREE
      -    'MIDDLE
      -    'LAST]'
           DIS
      -    PLAY '[WORD]'
           DISPLAY '[*> NOT A COMMENT]' *> A COMMENT 'X
           DISPLAY '[COMMENT BETWEEN
      * A COMMENT LINE
      -    'PARTS]'
           DISPLAY 12
      -    34
           STOP RUN.
