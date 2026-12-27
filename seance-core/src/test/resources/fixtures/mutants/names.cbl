       IDENTIFICATION DIVISION.
       PROGRAM-ID. NAMES.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-GRADE     PIC 9(3).
           88 PASSED             VALUES 50 THRU 100.
           88 ROUND-NUMBER       VALUES 10 20 30 40.
           88 NO-GRADE           VALUE ZERO.
       01 WS-STATUS    PIC X(2).
           88 STATUS-OK          VALUE 'OK' 'DO'.
           88 STATUS-LATE        VALUE 'LA' THRU 'LF'.
           88 STATUS-BLANK       VALUE SPACES.
       01 WS-LEVEL     PIC S9(2)V9.
           88 LEVEL-LOW          VALUE -5 THRU 4.5.
           88 LEVEL-START        VALUE 7.
       01 WS-FLAG      PIC X VALUE 'N'.
           88 FLAG-SET           VALUE 'Y'.
           88 FLAG-CLEAR         VALUE 'N'.
       PROCEDURE DIVISION.
       MAIN-PARA.
           ACCEPT WS-GRADE.
           ACCEPT WS-STATUS.
           ACCEPT WS-LEVEL.
           IF PASSED DISPLAY 'PASSED' ELSE DISPLAY 'FAILED' END-IF.
           IF ROUND-NUMBER DISPLAY 'ROUND' END-IF.
           IF NO-GRADE DISPLAY 'NO GRADE' END-IF.
           EVALUATE TRUE
               WHEN STATUS-OK
                   DISPLAY 'STATUS OK'
                   SET FLAG-SET TO TRUE
               WHEN STATUS-LATE
                   DISPLAY 'LATE'
               WHEN STATUS-BLANK
                   SET STATUS-OK TO TRUE
               WHEN OTHER
                   SET STATUS-BLANK LEVEL-LOW TO TRUE
           END-EVALUATE.
           IF LEVEL-LOW
               DISPLAY 'LOW LEVEL'
               SET LEVEL-START TO TRUE
           ELSE
               SET NO-GRADE TO TRUE
           END-IF.
           IF FLAG-CLEAR DISPLAY 'CLEAR' END-IF.
           DISPLAY WS-GRADE ' ' WS-STATUS '/' WS-LEVEL ' ' WS-FLAG.
           STOP RUN.
