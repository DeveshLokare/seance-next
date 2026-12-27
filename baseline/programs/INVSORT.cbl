       IDENTIFICATION DIVISION.
       PROGRAM-ID. INVSORT.
       AUTHOR. P DUGGAN.
      ******************************************************************
      * REORDER LIST - WAREHOUSE STOCK                                 *
      * SELECTS ITEMS AT OR BELOW THE REORDER POINT, SORTS THEM BY     *
      * SUPPLIER AND DESCENDING ORDER VALUE, AND PRINTS ONE LIST PER   *
      * SUPPLIER.                                                      *
      ******************************************************************
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT STOCK-FILE   ASSIGN TO STOCKIN
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT REORDER-LIST ASSIGN TO REORDER
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT SORT-WORK    ASSIGN TO SORTWK1.
       DATA DIVISION.
       FILE SECTION.
       FD  STOCK-FILE.
       01  STOCK-RECORD.
           05  ST-ITEM-NO              PIC X(8).
           05  ST-DESCRIPTION          PIC X(24).
           05  ST-SUPPLIER             PIC X(5).
           05  ST-ON-HAND              PIC 9(5).
           05  ST-ON-ORDER             PIC 9(5).
           05  ST-REORDER-POINT        PIC 9(5).
           05  ST-REORDER-QTY          PIC 9(5).
           05  ST-UNIT-COST            PIC 9(5)V99.
       FD  REORDER-LIST.
       01  LIST-LINE                   PIC X(90).
       SD  SORT-WORK.
       01  SORT-RECORD.
           05  SW-SUPPLIER             PIC X(5).
           05  SW-ORDER-VALUE          PIC 9(9)V99.
           05  SW-ITEM-NO              PIC X(8).
           05  SW-DESCRIPTION          PIC X(24).
           05  SW-AVAILABLE            PIC 9(6).
           05  SW-ORDER-QTY            PIC 9(5).
       WORKING-STORAGE SECTION.
       01  SWITCHES.
           05  STOCK-EOF-SW            PIC X       VALUE 'N'.
               88  STOCK-EOF                       VALUE 'Y'.
           05  SORT-EOF-SW             PIC X       VALUE 'N'.
               88  SORT-EOF                        VALUE 'Y'.
       01  COUNTERS.
           05  ITEMS-READ              PIC 9(6)    COMP VALUE 0.
           05  ITEMS-SELECTED          PIC 9(6)    COMP VALUE 0.
           05  SUPPLIER-COUNT          PIC 9(4)    COMP VALUE 0.
       01  AMOUNTS                     COMP-3.
           05  SUPPLIER-VALUE          PIC S9(9)V99 VALUE 0.
           05  TOTAL-VALUE             PIC S9(9)V99 VALUE 0.
       01  AVAILABLE-QTY               PIC 9(6)    COMP.
       01  PREVIOUS-SUPPLIER           PIC X(5)    VALUE LOW-VALUES.
       01  RUN-DATE                    PIC 9(8).
       01  TITLE-LINE.
           05  FILLER                  PIC X(28)
               VALUE 'REORDER LIST FOR SUPPLIER   '.
           05  TI-SUPPLIER             PIC X(5).
           05  FILLER                  PIC X(16)   VALUE SPACES.
           05  FILLER                  PIC X(9)    VALUE 'RUN DATE '.
           05  TI-DATE                 PIC 9999/99/99.
       01  COLUMN-LINE.
           05  FILLER                  PIC X(34)
               VALUE 'ITEM      DESCRIPTION             '.
           05  FILLER                  PIC X(36)
               VALUE '  AVAILABLE   ORDER     ORDER VALUE '.
       01  ITEM-LINE.
           05  IL-ITEM-NO              PIC X(8).
           05  FILLER                  PIC XX      VALUE SPACES.
           05  IL-DESCRIPTION          PIC X(24).
           05  FILLER                  PIC XX      VALUE SPACES.
           05  IL-AVAILABLE            PIC Z(8)9.
           05  FILLER                  PIC XX      VALUE SPACES.
           05  IL-ORDER-QTY            PIC ZZ,ZZ9.
           05  FILLER                  PIC XX      VALUE SPACES.
           05  IL-ORDER-VALUE          PIC ZZZ,ZZZ,ZZ9.99.
       01  SUM-LINE.
           05  SL-CAPTION              PIC X(55).
           05  SL-VALUE                PIC ZZZ,ZZZ,ZZ9.99.
       PROCEDURE DIVISION.
       MAIN-LINE.
           ACCEPT RUN-DATE FROM DATE YYYYMMDD
           MOVE RUN-DATE TO TI-DATE
           SORT SORT-WORK
               ON ASCENDING KEY  SW-SUPPLIER
               ON DESCENDING KEY SW-ORDER-VALUE
               ON ASCENDING KEY  SW-ITEM-NO
               INPUT PROCEDURE IS SELECT-ITEMS
               OUTPUT PROCEDURE IS PRINT-LIST
           DISPLAY 'INVSORT ITEMS READ     ' ITEMS-READ
           DISPLAY 'INVSORT ITEMS SELECTED ' ITEMS-SELECTED
           DISPLAY 'INVSORT SUPPLIERS      ' SUPPLIER-COUNT
           STOP RUN.

       SELECT-ITEMS.
           OPEN INPUT STOCK-FILE
           PERFORM READ-STOCK
           PERFORM UNTIL STOCK-EOF
               ADD ST-ON-HAND ST-ON-ORDER GIVING AVAILABLE-QTY
               IF AVAILABLE-QTY NOT > ST-REORDER-POINT
                   PERFORM RELEASE-ITEM
               END-IF
               PERFORM READ-STOCK
           END-PERFORM
           CLOSE STOCK-FILE.

       RELEASE-ITEM.
           MOVE ST-SUPPLIER    TO SW-SUPPLIER
           MOVE ST-ITEM-NO     TO SW-ITEM-NO
           MOVE ST-DESCRIPTION TO SW-DESCRIPTION
           MOVE AVAILABLE-QTY  TO SW-AVAILABLE
           MOVE ST-REORDER-QTY TO SW-ORDER-QTY
           MULTIPLY ST-REORDER-QTY BY ST-UNIT-COST
               GIVING SW-ORDER-VALUE
           RELEASE SORT-RECORD
           ADD 1 TO ITEMS-SELECTED.

       READ-STOCK.
           READ STOCK-FILE
               AT END
                   SET STOCK-EOF TO TRUE
               NOT AT END
                   ADD 1 TO ITEMS-READ
           END-READ.

       PRINT-LIST.
           OPEN OUTPUT REORDER-LIST
           PERFORM RETURN-ITEM
           PERFORM UNTIL SORT-EOF
               IF SW-SUPPLIER NOT = PREVIOUS-SUPPLIER
                   IF SUPPLIER-COUNT > 0
                       PERFORM PRINT-SUPPLIER-TOTAL
                   END-IF
                   PERFORM START-SUPPLIER
               END-IF
               MOVE SW-ITEM-NO     TO IL-ITEM-NO
               MOVE SW-DESCRIPTION TO IL-DESCRIPTION
               MOVE SW-AVAILABLE   TO IL-AVAILABLE
               MOVE SW-ORDER-QTY   TO IL-ORDER-QTY
               MOVE SW-ORDER-VALUE TO IL-ORDER-VALUE
               WRITE LIST-LINE FROM ITEM-LINE
               ADD SW-ORDER-VALUE  TO SUPPLIER-VALUE
               PERFORM RETURN-ITEM
           END-PERFORM
           IF SUPPLIER-COUNT > 0
               PERFORM PRINT-SUPPLIER-TOTAL
           END-IF
           MOVE 'TOTAL VALUE OF ALL ORDERS' TO SL-CAPTION
           MOVE TOTAL-VALUE TO SL-VALUE
           WRITE LIST-LINE FROM SUM-LINE
           CLOSE REORDER-LIST.

       START-SUPPLIER.
           ADD 1 TO SUPPLIER-COUNT
           MOVE SW-SUPPLIER TO PREVIOUS-SUPPLIER TI-SUPPLIER
           MOVE ZERO TO SUPPLIER-VALUE
           WRITE LIST-LINE FROM TITLE-LINE
           WRITE LIST-LINE FROM COLUMN-LINE.

       PRINT-SUPPLIER-TOTAL.
           MOVE 'SUPPLIER TOTAL' TO SL-CAPTION
           MOVE SUPPLIER-VALUE TO SL-VALUE
           WRITE LIST-LINE FROM SUM-LINE
           MOVE SPACES TO LIST-LINE
           WRITE LIST-LINE
           ADD SUPPLIER-VALUE TO TOTAL-VALUE.

       RETURN-ITEM.
           RETURN SORT-WORK
               AT END SET SORT-EOF TO TRUE
           END-RETURN.
