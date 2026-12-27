       IDENTIFICATION DIVISION.
       PROGRAM-ID. ADDRFMT.
       AUTHOR. T OKONJO.
      ******************************************************************
      * READS THE COMMA-DELIMITED SUBSCRIBER EXTRACT FROM CIRCULATION
      * SYSTEM AND WRITES THREE-LINE MAILING LABELS.
      * RECORDS WITHOUT A POSTAL CODE ARE SKIPPED AND LISTED.
      ******************************************************************
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT EXTRACT-FILE ASSIGN TO 'SUBEXTR.CSV'
               ORGANIZATION IS LINE SEQUENTIAL.
           SELECT LABEL-FILE   ASSIGN TO 'LABELS.TXT'
               ORGANIZATION IS LINE SEQUENTIAL.
       DATA DIVISION.
       FILE SECTION.
       FD  EXTRACT-FILE.
       01  EXTRACT-REC                 PIC X(120).
       FD  LABEL-FILE.
       01  LABEL-REC                   PIC X(40).
       WORKING-STORAGE SECTION.
       01  WS-SWITCHES.
           05  WS-EOF                  PIC X      VALUE 'N'.
       01  WS-COUNTERS.
           05  WS-READ                 PIC 9(5)   VALUE ZERO.
           05  WS-LABELS               PIC 9(5)   VALUE ZERO.
           05  WS-SKIPPED              PIC 9(5)   VALUE ZERO.
       01  WS-SUBSCRIBER.
           05  WS-LAST-NAME            PIC X(20).
           05  WS-FIRST-NAME           PIC X(15).
           05  WS-STREET               PIC X(30).
           05  WS-CITY                 PIC X(20).
           05  WS-STATE                PIC X(2).
           05  WS-ZIP                  PIC X(10).
       PROCEDURE DIVISION.
       MAIN-LOGIC.
           OPEN INPUT  EXTRACT-FILE
                OUTPUT LABEL-FILE.
           PERFORM READ-EXTRACT.
           PERFORM BUILD-LABEL UNTIL WS-EOF = 'Y'.
           CLOSE EXTRACT-FILE LABEL-FILE.
           DISPLAY 'RECORDS READ    ' WS-READ.
           DISPLAY 'LABELS WRITTEN  ' WS-LABELS.
           DISPLAY 'RECORDS SKIPPED ' WS-SKIPPED.
           STOP RUN.

       BUILD-LABEL.
           MOVE SPACES TO WS-SUBSCRIBER.
           UNSTRING EXTRACT-REC DELIMITED BY ','
               INTO WS-LAST-NAME WS-FIRST-NAME WS-STREET
                    WS-CITY WS-STATE WS-ZIP
           END-UNSTRING.
           INSPECT WS-STATE CONVERTING
               'abcdefghijklmnopqrstuvwxyz' TO
               'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.
           IF WS-ZIP = SPACES
               ADD 1 TO WS-SKIPPED
               DISPLAY 'NO POSTAL CODE: ' WS-LAST-NAME
           ELSE
               PERFORM WRITE-LABEL
           END-IF.
           PERFORM READ-EXTRACT.

       WRITE-LABEL.
           MOVE SPACES TO LABEL-REC.
           STRING WS-FIRST-NAME DELIMITED BY SPACE
                  ' '           DELIMITED BY SIZE
                  WS-LAST-NAME  DELIMITED BY '  '
               INTO LABEL-REC.
           WRITE LABEL-REC.
           WRITE LABEL-REC FROM WS-STREET.
           MOVE SPACES TO LABEL-REC.
           STRING WS-CITY  DELIMITED BY '  '
                  ', '     DELIMITED BY SIZE
                  WS-STATE DELIMITED BY SIZE
                  '  '     DELIMITED BY SIZE
                  WS-ZIP   DELIMITED BY SPACE
               INTO LABEL-REC.
           WRITE LABEL-REC.
           MOVE SPACES TO LABEL-REC.
           WRITE LABEL-REC.
           ADD 1 TO WS-LABELS.

       READ-EXTRACT.
           READ EXTRACT-FILE
               AT END
                   MOVE 'Y' TO WS-EOF
               NOT AT END
                   ADD 1 TO WS-READ
           END-READ.
