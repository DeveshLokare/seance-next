       IDENTIFICATION DIVISION.
       PROGRAM-ID. PARTSUPD.
       AUTHOR. H NAKAGAWA.
       DATE-WRITTEN. 11/05/87.
      ******************************************************************
      *  PARTS MASTER - DAILY STOCK MOVEMENTS                          *
      *                                                                *
      *  STEP 1  REBUILD THE INDEXED PARTS MASTER FROM LAST NIGHTS     *
      *          SEQUENTIAL UNLOAD                                     *
      *  STEP 2  APPLY ISSUES (I), RECEIPTS (R), ADJUSTMENTS (A) AND   *
      *          PRICE CHANGES (P) BY PART NUMBER                      *
      *  STEP 3  READ THE MASTER IN KEY ORDER, LIST ALL PARTS AND      *
      *          MARK THOSE BELOW MINIMUM                              *
      ******************************************************************
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT UNLOAD-FILE   ASSIGN TO 'PARTUNLD'
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT MOVEMENT-FILE ASSIGN TO 'MOVEMENT'
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT PARTS-MASTER  ASSIGN TO 'PARTMAST'
               ORGANIZATION IS INDEXED
               ACCESS MODE IS DYNAMIC
               RECORD KEY IS PM-PART-NO
               FILE STATUS IS MASTER-STATUS.
           SELECT LISTING-FILE  ASSIGN TO 'PARTLIST'
               ORGANIZATION IS LINE SEQUENTIAL.
       DATA DIVISION.
       FILE SECTION.
       FD  UNLOAD-FILE.
       01  UNLOAD-REC                  PIC X(48).
       FD  MOVEMENT-FILE.
       01  MOVEMENT-REC.
           05  MV-TYPE                 PIC X.
           05  MV-PART-NO              PIC X(7).
           05  MV-QUANTITY             PIC S9(5)
                                       SIGN LEADING SEPARATE.
           05  MV-PRICE                PIC 9(5)V99.
       FD  PARTS-MASTER.
       01  PARTS-REC.
           05  PM-PART-NO              PIC X(7).
           05  PM-DESCRIPTION          PIC X(20).
           05  PM-ON-HAND              PIC S9(6).
           05  PM-MINIMUM              PIC 9(5).
           05  PM-PRICE                PIC 9(5)V99.
           05  PM-MOVE-COUNT           PIC 9(3).
       FD  LISTING-FILE.
       01  LISTING-REC                 PIC X(80).
       WORKING-STORAGE SECTION.
       01  MASTER-STATUS               PIC XX.
           88  MASTER-OK               VALUE '00' '02'.
           88  MASTER-NOT-FOUND        VALUE '23'.
       01  SWITCHES.
           05  UNLOAD-EOF              PIC X     VALUE 'N'.
           05  MOVEMENT-EOF            PIC X     VALUE 'N'.
           05  MASTER-EOF              PIC X     VALUE 'N'.
       01  COUNTS.
           05  LOADED-COUNT            PIC 9(5)  VALUE ZERO.
           05  APPLIED-COUNT           PIC 9(5)  VALUE ZERO.
           05  REJECTED-COUNT          PIC 9(5)  VALUE ZERO.
           05  SHORT-COUNT             PIC 9(5)  VALUE ZERO.
       01  STOCK-VALUE                 PIC S9(9)V99 COMP-3.
       01  TOTAL-VALUE                 PIC S9(9)V99 COMP-3 VALUE ZERO.
       01  REJECT-REASON               PIC X(20).
       01  LIST-LINE.
           05  LL-PART-NO              PIC X(7).
           05  FILLER                  PIC X(2)  VALUE SPACES.
           05  LL-DESCRIPTION          PIC X(20).
           05  LL-ON-HAND              PIC ZZZ,ZZ9-.
           05  FILLER                  PIC X(2)  VALUE SPACES.
           05  LL-PRICE                PIC ZZ,ZZ9.99.
           05  FILLER                  PIC X(2)  VALUE SPACES.
           05  LL-VALUE                PIC Z,ZZZ,ZZ9.99-.
           05  FILLER                  PIC X(2)  VALUE SPACES.
           05  LL-REMARK               PIC X(13).

       PROCEDURE DIVISION.
       100-MAIN.
           PERFORM 200-REBUILD-MASTER.
           PERFORM 300-APPLY-MOVEMENTS.
           PERFORM 400-LIST-MASTER.
           DISPLAY 'PARTS LOADED       ' LOADED-COUNT.
           DISPLAY 'MOVEMENTS APPLIED  ' APPLIED-COUNT.
           DISPLAY 'MOVEMENTS REJECTED ' REJECTED-COUNT.
           DISPLAY 'PARTS BELOW MIN    ' SHORT-COUNT.
           STOP RUN.

       200-REBUILD-MASTER.
           OPEN INPUT UNLOAD-FILE.
           OPEN OUTPUT PARTS-MASTER.
           IF NOT MASTER-OK
               DISPLAY 'PARTS MASTER OPEN ERROR ' MASTER-STATUS
               STOP RUN.
           PERFORM 210-READ-UNLOAD.
           PERFORM 220-LOAD-PART UNTIL UNLOAD-EOF = 'Y'.
           CLOSE UNLOAD-FILE PARTS-MASTER.

       210-READ-UNLOAD.
           READ UNLOAD-FILE AT END MOVE 'Y' TO UNLOAD-EOF.

       220-LOAD-PART.
           MOVE UNLOAD-REC TO PARTS-REC.
           MOVE ZERO TO PM-MOVE-COUNT.
           WRITE PARTS-REC
               INVALID KEY
                   DISPLAY 'DUPLICATE PART ON UNLOAD ' PM-PART-NO
               NOT INVALID KEY
                   ADD 1 TO LOADED-COUNT
           END-WRITE.
           PERFORM 210-READ-UNLOAD.

       300-APPLY-MOVEMENTS.
           OPEN INPUT MOVEMENT-FILE.
           OPEN I-O PARTS-MASTER.
           PERFORM 310-READ-MOVEMENT.
           PERFORM 320-ONE-MOVEMENT UNTIL MOVEMENT-EOF = 'Y'.
           CLOSE MOVEMENT-FILE PARTS-MASTER.

       310-READ-MOVEMENT.
           READ MOVEMENT-FILE AT END MOVE 'Y' TO MOVEMENT-EOF.

       320-ONE-MOVEMENT.
           MOVE SPACES TO REJECT-REASON.
           MOVE MV-PART-NO TO PM-PART-NO.
           READ PARTS-MASTER
               INVALID KEY MOVE 'PART NOT ON FILE' TO REJECT-REASON.
           IF REJECT-REASON = SPACES
               PERFORM 330-POST-MOVEMENT.
           IF REJECT-REASON = SPACES
               ADD 1 TO PM-MOVE-COUNT
               REWRITE PARTS-REC
                   INVALID KEY
                       DISPLAY 'REWRITE FAILED ' PM-PART-NO
               END-REWRITE
               ADD 1 TO APPLIED-COUNT
           ELSE
               DISPLAY 'REJECTED ' MV-TYPE ' ' MV-PART-NO ' '
                       REJECT-REASON
               ADD 1 TO REJECTED-COUNT.
           PERFORM 310-READ-MOVEMENT.

       330-POST-MOVEMENT.
           EVALUATE MV-TYPE
               WHEN 'I'
                   IF MV-QUANTITY > PM-ON-HAND
                       MOVE 'NOT ENOUGH STOCK' TO REJECT-REASON
                   ELSE
                       SUBTRACT MV-QUANTITY FROM PM-ON-HAND
                   END-IF
               WHEN 'R'
                   ADD MV-QUANTITY TO PM-ON-HAND
               WHEN 'A'
                   ADD MV-QUANTITY TO PM-ON-HAND
               WHEN 'P'
                   MOVE MV-PRICE TO PM-PRICE
               WHEN OTHER
                   MOVE 'UNKNOWN TYPE' TO REJECT-REASON
           END-EVALUATE.

       400-LIST-MASTER.
           OPEN INPUT PARTS-MASTER.
           OPEN OUTPUT LISTING-FILE.
           MOVE LOW-VALUES TO PM-PART-NO.
           START PARTS-MASTER KEY IS NOT LESS THAN PM-PART-NO
               INVALID KEY MOVE 'Y' TO MASTER-EOF.
           IF MASTER-EOF = 'N'
               PERFORM 410-READ-NEXT.
           PERFORM 420-LIST-PART UNTIL MASTER-EOF = 'Y'.
           MOVE SPACES TO LIST-LINE.
           MOVE 'TOTAL STOCK VALUE' TO LL-DESCRIPTION.
           MOVE TOTAL-VALUE TO LL-VALUE.
           WRITE LISTING-REC FROM LIST-LINE.
           CLOSE PARTS-MASTER LISTING-FILE.

       410-READ-NEXT.
           READ PARTS-MASTER NEXT RECORD
               AT END MOVE 'Y' TO MASTER-EOF.

       420-LIST-PART.
           MULTIPLY PM-ON-HAND BY PM-PRICE GIVING STOCK-VALUE.
           ADD STOCK-VALUE TO TOTAL-VALUE.
           MOVE PM-PART-NO TO LL-PART-NO.
           MOVE PM-DESCRIPTION TO LL-DESCRIPTION.
           MOVE PM-ON-HAND TO LL-ON-HAND.
           MOVE PM-PRICE TO LL-PRICE.
           MOVE STOCK-VALUE TO LL-VALUE.
           IF PM-ON-HAND < PM-MINIMUM
               MOVE 'BELOW MINIMUM' TO LL-REMARK
               ADD 1 TO SHORT-COUNT
           ELSE
               MOVE SPACES TO LL-REMARK.
           WRITE LISTING-REC FROM LIST-LINE.
           PERFORM 410-READ-NEXT.
