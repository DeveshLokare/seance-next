      * EXIT is no statement for cobc, which then forgets the WHEN in
      * front of it. With CONTINUE, both lines would end with only -.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S11I.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 9 VALUE 1.
       PROCEDURE DIVISION.
       MAIN-PARA.
           DISPLAY 'C1 ' WITH NO ADVANCING
           EVALUATE A
               WHEN 1 EXIT
               WHEN OTHER DISPLAY 'WRONG ' WITH NO ADVANCING
           END-EVALUATE
           DISPLAY '-'
           DISPLAY 'C2 ' WITH NO ADVANCING
           EVALUATE A
               WHEN 1
                   EVALUATE A
                       WHEN 5 DISPLAY 'FIVE'
                       WHEN OTHER CONTINUE
                   END-EVALUATE
                   EXIT
               WHEN OTHER DISPLAY 'WRONG ' WITH NO ADVANCING
           END-EVALUATE
           DISPLAY '-'
           STOP RUN.
