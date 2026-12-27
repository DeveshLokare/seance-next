      * WHICH STATEMENT A SIZE ERROR PHRASE AND AN END- WORD BELONG TO.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. P-S1B-SIZE-ERROR-FORMS.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 A PIC 99 VALUE 95.
       01 B PIC 999 VALUE 95.
       01 C PIC 9 VALUE 1.
       PROCEDURE DIVISION.
       MAIN-PARA.
           PERFORM VARYING C FROM 1 BY 1 UNTIL C > 3
               PERFORM INIT-PARA
               PERFORM ORDER-PARA
               PERFORM NESTED-PARA
               PERFORM BLOCK-PARA
               DISPLAY '[' A '][' B ']'
           END-PERFORM
           STOP RUN.
       INIT-PARA.
           MOVE 95 TO B
           EVALUATE C
               WHEN 1 MOVE 95 TO A
               WHEN 2 MOVE 5 TO A
               WHEN 3 MOVE 95 TO A MOVE 995 TO B
           END-EVALUATE.
       ORDER-PARA.
           ADD 10 TO A
               NOT ON SIZE ERROR DISPLAY 'O1 N'
               ON SIZE ERROR DISPLAY 'O1 S'
           END-ADD
           ADD 10 TO A
               SIZE ERROR DISPLAY 'O2 S'
               NOT SIZE ERROR DISPLAY 'O2 N'.
           ADD 10 TO A
               NOT
               ON
      * A COMMENT BETWEEN THE WORDS

               SIZE
               ERROR DISPLAY 'O3 N'.
           COMPUTE A = A + 1 NOT ON SIZE ERROR DISPLAY 'O4 N'.
           COMPUTE A = A + 1 NOT SIZE ERROR DISPLAY 'O5 N'
               SIZE ERROR DISPLAY 'O5 S'.
           SUBTRACT 1 FROM A END-SUBTRACT
           MULTIPLY 1 BY A END-MULTIPLY
           DIVIDE 1 INTO A END-DIVIDE
           COMPUTE A = A END-COMPUTE.
       NESTED-PARA.
      * THE INNERMOST OPEN STATEMENT TAKES THE PHRASE.
           ADD 10 TO A
               ON SIZE ERROR
                   ADD 10 TO B
                   NOT ON SIZE ERROR DISPLAY 'N1 INNER'
               END-ADD
               DISPLAY 'N1 OUTER'
           END-ADD.
           ADD 1 TO B
               ON SIZE ERROR
                   ADD 10 TO A
                       ON SIZE ERROR DISPLAY 'N2 A S'
                       NOT ON SIZE ERROR DISPLAY 'N2 A N'
               NOT ON SIZE ERROR DISPLAY 'N2 B N'
           END-ADD.
      * END-ADD CLOSES THE SUBTRACT IN IT TOO.
           ADD 10 TO A
               ON SIZE ERROR SUBTRACT 1 FROM B
                   ON SIZE ERROR DISPLAY 'N3 NEVER'
           END-ADD
           DISPLAY 'N3 END'.
           ADD 10 TO B
               NOT ON SIZE ERROR ADD 10 TO A
                   ON SIZE ERROR DISPLAY 'N4 A S'
           END-ADD
           DISPLAY 'N4 STILL IN THE NOT BRANCH OF B'.
       BLOCK-PARA.
           IF C = 1
               ADD 10 TO A ON SIZE ERROR DISPLAY 'B1 S'
           ELSE
               ADD 10 TO B ON SIZE ERROR DISPLAY 'B1 T'
           END-IF
           PERFORM 2 TIMES
               ADD 4 TO A ON SIZE ERROR DISPLAY 'B2 S'
           END-PERFORM
           EVALUATE C
               WHEN 1 ADD 10 TO A ON SIZE ERROR DISPLAY 'B3 S'
               WHEN 2 ADD 10 TO B ON SIZE ERROR DISPLAY 'B3 T'
               WHEN OTHER ADD 10 TO B NOT SIZE ERROR DISPLAY 'B3 U'
           END-EVALUATE
           ADD 10 TO A
               ON SIZE ERROR IF C = 1 DISPLAY 'B4 C1'
                   ELSE DISPLAY 'B4 C'
               NOT ON SIZE ERROR DISPLAY 'B4 N'
           END-ADD
           ADD 10 TO A
               ON SIZE ERROR
                   EVALUATE C WHEN 1 DISPLAY 'B5 W1'
                       WHEN 2 DISPLAY 'B5 W2'
               NOT ON SIZE ERROR DISPLAY 'B5 N'
           END-ADD.
