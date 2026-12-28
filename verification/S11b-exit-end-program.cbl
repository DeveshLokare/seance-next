       IDENTIFICATION DIVISION.
       PROGRAM-ID. p-S11b.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 I PIC 9 VALUE 0.
       PROCEDURE DIVISION.
       START-PARA.
           PERFORM EXIT-1
           PERFORM EXIT-2 3 TIMES
           PERFORM EXIT-3 UNTIL I = 0
           PERFORM EXIT-3 VARYING I FROM 1 BY 1 UNTIL I > 3
           DISPLAY 'I ' I.
       EXIT-1.
           EXIT.
       NEXT-PARA.
           DISPLAY 'NEXT'.
       EXIT-2.
           . EXIT
           .
           .
       LAST-PARA.
           DISPLAY 'LAST'.
       EXIT-3. EXIT.
       end  program
           "p-S11b" .
       .

      * A COMMENT
           *> ANOTHER ONE
