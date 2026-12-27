       Identification Division.
       Program-Id. GradeAvg.
      *----------------------------------------------------------------
      * Class average listing for one course section.
      * Input : grades.txt  (student no, name, five test scores)
      * Output: listing on the console
      *----------------------------------------------------------------
       Environment Division.
       Input-Output Section.
       File-Control.
           Select Grade-File Assign To "grades.txt"
               Organization Is Line Sequential.

       Data Division.
       File Section.
       FD  Grade-File.
       01  Grade-Record.
           05  GR-Student-No       Pic 9(5).
           05  GR-Name             Pic X(20).
           05  GR-Score            Pic 9(3) Occurs 5 Times.

       Working-Storage Section.
       01  End-Of-File-Switch      Pic X     Value "N".
           88  End-Of-File                   Value "Y".
       01  Test-No                 Pic 9.
       01  Score-Total             Pic 9(4).
       01  Average-Score           Pic 9(3)V9.
       01  Class-Total             Pic 9(6)V9 Value Zero.
       01  Student-Count           Pic 9(3)  Value Zero.
       01  Highest-Average         Pic 9(3)V9 Value Zero.
       01  Best-Student            Pic X(20) Value Spaces.
       01  Letter-Grade            Pic X.
       01  Detail-Line.
           05  DL-Student-No       Pic 9(5).
           05  Filler              Pic X(2)  Value Spaces.
           05  DL-Name             Pic X(20).
           05  DL-Average          Pic ZZ9.9.
           05  Filler              Pic X(3)  Value Spaces.
           05  DL-Grade            Pic X.

       Procedure Division.
       Main-Paragraph.
           Open Input Grade-File
           Display "No.    Name                  Avg   Grade"
           Perform Read-Grade-File
           Perform Until End-Of-File
               Perform Process-Student
               Perform Read-Grade-File
           End-Perform
           Close Grade-File
           If Student-Count > 0
               Compute Average-Score Rounded =
                   Class-Total / Student-Count
               Move Average-Score To DL-Average
               Display "Class average: " DL-Average
               Display "Best student:  " Best-Student
           Else
               Display "No students on file"
           End-If
           Stop Run.

       Process-Student.
           Move Zero To Score-Total
           Perform Varying Test-No From 1 By 1 Until Test-No > 5
               Add GR-Score (Test-No) To Score-Total
           End-Perform
           Compute Average-Score Rounded = Score-Total / 5
           Evaluate True
               When Average-Score >= 90  Move "A" To Letter-Grade
               When Average-Score >= 80  Move "B" To Letter-Grade
               When Average-Score >= 70  Move "C" To Letter-Grade
               When Average-Score >= 60  Move "D" To Letter-Grade
               When Other                Move "F" To Letter-Grade
           End-Evaluate
           If Average-Score > Highest-Average
               Move Average-Score To Highest-Average
               Move GR-Name To Best-Student
           End-If
           Add Average-Score To Class-Total
           Add 1 To Student-Count
           Move GR-Student-No To DL-Student-No
           Move GR-Name       To DL-Name
           Move Average-Score To DL-Average
           Move Letter-Grade  To DL-Grade
           Display Detail-Line.

       Read-Grade-File.
           Read Grade-File
               At End Set End-Of-File To True
           End-Read.
