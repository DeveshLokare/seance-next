       Identification Division.
       Program-Id. Transcr.
       Author. Registrar Systems Group.
      ******************************************************************
      * End-of-term transcripts for Pinebrook Community College.
      *
      * Reads the student file and the course history file, both in
      * student number order, and prints one transcript per student:
      * courses by term, term GPA, cumulative GPA and standing.
      * Course titles and credits come from the course catalog.
      *
      * Repeated courses: every attempt is listed, but only the best
      * grade counts toward the cumulative GPA and earned credits.
      ******************************************************************
       Environment Division.
       Input-Output Section.
       File-Control.
           Select Catalog-File    Assign To "catalog.txt"
               Organization Is Line Sequential
               File Status Is Catalog-Status.
           Select Student-File    Assign To "students.txt"
               Organization Is Line Sequential
               File Status Is Student-Status.
           Select History-File    Assign To "history.txt"
               Organization Is Line Sequential
               File Status Is History-Status.
           Select Transcript-File Assign To "transcripts.txt"
               Organization Is Line Sequential.

       Data Division.
       File Section.
       FD  Catalog-File.
       01  Catalog-Record.
           05  Cat-Course              Pic X(7).
           05  Cat-Title               Pic X(30).
           05  Cat-Credits             Pic 9V9.

       FD  Student-File.
       01  Student-Record.
           05  Stu-Number              Pic 9(6).
           05  Stu-Last-Name           Pic X(18).
           05  Stu-First-Name          Pic X(12).
           05  Stu-Program             Pic X(4).
           05  Stu-Transfer-Credits    Pic 9(3)V9.

       FD  History-File.
       01  History-Record.
           05  His-Student             Pic 9(6).
           05  His-Term.
               10  His-Term-Year       Pic 9(4).
               10  His-Term-Code       Pic 9.
           05  His-Course              Pic X(7).
           05  His-Grade               Pic X(2).

       FD  Transcript-File.
       01  Transcript-Line             Pic X(80).

       Working-Storage Section.
       01  File-Statuses.
           05  Catalog-Status          Pic XX.
           05  Student-Status          Pic XX.
           05  History-Status          Pic XX.

       01  Switches.
           05  Catalog-Eof-Switch      Pic X      Value "N".
               88  Catalog-Eof                    Value "Y".
           05  Student-Eof-Switch      Pic X      Value "N".
               88  Student-Eof                    Value "Y".
           05  History-Eof-Switch      Pic X      Value "N".
               88  History-Eof                    Value "Y".
           05  Found-Switch            Pic X.
               88  Entry-Found                    Value "Y".
               88  Entry-Not-Found                Value "N".

       01  Catalog-Count               Pic 9(4)   Comp Value 0.
       01  Catalog-Table.
           05  Catalog-Entry           Occurs 300 Times
                                       Indexed By Cat-Idx.
               10  CT-Course           Pic X(7).
               10  CT-Title            Pic X(30).
               10  CT-Credits          Pic 9V9.

      * Grade points; W and I carry no points and no credit
       01  Grade-Values.
           05  Filler                  Pic X(6)   Value "A 40YY".
           05  Filler                  Pic X(6)   Value "A-37YY".
           05  Filler                  Pic X(6)   Value "B+33YY".
           05  Filler                  Pic X(6)   Value "B 30YY".
           05  Filler                  Pic X(6)   Value "B-27YY".
           05  Filler                  Pic X(6)   Value "C+23YY".
           05  Filler                  Pic X(6)   Value "C 20YY".
           05  Filler                  Pic X(6)   Value "D 10YY".
           05  Filler                  Pic X(6)   Value "F 00YN".
           05  Filler                  Pic X(6)   Value "P 00NY".
           05  Filler                  Pic X(6)   Value "W 00NN".
           05  Filler                  Pic X(6)   Value "I 00NN".
       01  Grade-Table Redefines Grade-Values.
           05  Grade-Entry             Occurs 12 Times
                                       Indexed By Grade-Idx.
               10  GT-Grade            Pic X(2).
               10  GT-Points           Pic 9V9.
               10  GT-In-Gpa           Pic X.
               10  GT-Earns-Credit     Pic X.

      * Best attempt for every course the current student has taken
       01  Attempt-Count               Pic 9(3)   Comp.
       01  Attempt-Table.
           05  Attempt-Entry           Occurs 80 Times
                                       Indexed By Att-Idx.
               10  AT-Course           Pic X(7).
               10  AT-Credits          Pic 9V9.
               10  AT-Points           Pic 9V9.
               10  AT-In-Gpa           Pic X.
               10  AT-Earned           Pic X.

       01  Work-Fields.
           05  Current-Term            Pic X(5).
           05  Course-Title            Pic X(30).
           05  Course-Credits          Pic 9V9.
           05  Term-Points             Pic 9(4)V99.
           05  Term-Gpa-Credits        Pic 9(3)V9.
           05  Cum-Points              Pic 9(5)V99.
           05  Cum-Gpa-Credits         Pic 9(4)V9.
           05  Cum-Earned              Pic 9(4)V9.
           05  Gpa                     Pic 9V99.
           05  Standing                Pic X(20).

       01  Run-Counts.
           05  Students-Printed        Pic 9(5)   Value 0.
           05  Honors-Count            Pic 9(5)   Value 0.
           05  Probation-Count         Pic 9(5)   Value 0.
           05  Problem-Count           Pic 9(5)   Value 0.

       01  Name-Line.
           05  NL-Name                 Pic X(40).
           05  Filler                  Pic X(9)   Value "Student  ".
           05  NL-Number               Pic 9(6).
           05  Filler                  Pic X(11)  Value "   Program ".
           05  NL-Program              Pic X(4).

       01  Term-Line.
           05  Filler                  Pic X(2)   Value Spaces.
           05  TL-Term-Name            Pic X(7).
           05  TL-Year                 Pic 9(4).

       01  Course-Line.
           05  Filler                  Pic X(4)   Value Spaces.
           05  CL-Course               Pic X(9).
           05  CL-Title                Pic X(32).
           05  CL-Credits              Pic Z9.9.
           05  Filler                  Pic X(4)   Value Spaces.
           05  CL-Grade                Pic X(2).

       01  Gpa-Line.
           05  Filler                  Pic X(4)   Value Spaces.
           05  GL-Text                 Pic X(24).
           05  GL-Gpa                  Pic 9.99.
           05  GL-Credit-Text          Pic X(18).
           05  GL-Credits              Pic ZZZ9.9.

       Procedure Division.
       Main-Line.
           Perform Open-Files
           Perform Load-Catalog
           Perform Read-Student
           Perform Read-History
           Perform Until Student-Eof
               Perform Print-Transcript
               Perform Read-Student
           End-Perform
           Perform Until History-Eof
               Perform Report-Orphan
           End-Perform
           Close Student-File History-File Transcript-File
           Display "Transcripts printed: " Students-Printed
           Display "Honors list:         " Honors-Count
           Display "On probation:        " Probation-Count
           Display "Problems:            " Problem-Count
           Stop Run.

       Open-Files.
           Open Input Catalog-File Student-File History-File
           If Catalog-Status Not = "00" Or Student-Status Not = "00"
                   Or History-Status Not = "00"
               Display "Open failed: catalog " Catalog-Status
                       " students " Student-Status
                       " history " History-Status
               Move 12 To Return-Code
               Stop Run
           End-If
           Open Output Transcript-File.

       Load-Catalog.
           Perform Until Catalog-Eof
               Read Catalog-File
                   At End
                       Set Catalog-Eof To True
                   Not At End
                       Add 1 To Catalog-Count
                       Set Cat-Idx To Catalog-Count
                       Move Cat-Course  To CT-Course (Cat-Idx)
                       Move Cat-Title   To CT-Title (Cat-Idx)
                       Move Cat-Credits To CT-Credits (Cat-Idx)
               End-Read
           End-Perform
           Close Catalog-File.

       Print-Transcript.
           Perform Until History-Eof Or His-Student >= Stu-Number
               Perform Report-Orphan
           End-Perform
           Perform Print-Name
           Move 0 To Attempt-Count
           Perform Until History-Eof Or His-Student Not = Stu-Number
               Perform Print-Term
           End-Perform
           Perform Print-Summary
           Add 1 To Students-Printed.

       Print-Name.
           Move Spaces To NL-Name
           String Stu-First-Name Delimited By Space
                  " "            Delimited By Size
                  Stu-Last-Name  Delimited By "  "
               Into NL-Name
           End-String
           Move Stu-Number  To NL-Number
           Move Stu-Program To NL-Program
           Write Transcript-Line From Name-Line.

       Print-Term.
           Move His-Term To Current-Term
           Move 0 To Term-Points Term-Gpa-Credits
           Evaluate His-Term-Code
               When 1      Move "Spring" To TL-Term-Name
               When 2      Move "Summer" To TL-Term-Name
               When 3      Move "Fall"   To TL-Term-Name
               When Other  Move "Term ?" To TL-Term-Name
           End-Evaluate
           Move His-Term-Year To TL-Year
           Write Transcript-Line From Term-Line
           Perform Until History-Eof
                      Or His-Student Not = Stu-Number
                      Or His-Term Not = Current-Term
               Perform Print-Course
               Perform Read-History
           End-Perform
           Move "Term GPA" To GL-Text
           If Term-Gpa-Credits > 0
               Compute Gpa Rounded = Term-Points / Term-Gpa-Credits
           Else
               Move 0 To Gpa
           End-If
           Move Gpa To GL-Gpa
           Move "   GPA credits" To GL-Credit-Text
           Move Term-Gpa-Credits To GL-Credits
           Write Transcript-Line From Gpa-Line.

       Print-Course.
           Perform Find-Course
           Perform Find-Grade
           If Entry-Found
               If GT-In-Gpa (Grade-Idx) = "Y"
                   Compute Term-Points = Term-Points +
                       Course-Credits * GT-Points (Grade-Idx)
                   Add Course-Credits To Term-Gpa-Credits
               End-If
               Perform Record-Attempt
           End-If
           Move His-Course     To CL-Course
           Move Course-Title   To CL-Title
           Move Course-Credits To CL-Credits
           Move His-Grade      To CL-Grade
           Write Transcript-Line From Course-Line.

       Find-Course.
           Move "(not in catalog)" To Course-Title
           Move 0 To Course-Credits
           Set Entry-Not-Found To True
           Perform Varying Cat-Idx From 1 By 1
                   Until Cat-Idx > Catalog-Count Or Entry-Found
               If CT-Course (Cat-Idx) = His-Course
                   Set Entry-Found To True
                   Move CT-Title (Cat-Idx)   To Course-Title
                   Move CT-Credits (Cat-Idx) To Course-Credits
               End-If
           End-Perform
           If Entry-Not-Found
               Display "Course not in catalog: " His-Course
                       " student " His-Student
               Add 1 To Problem-Count
           End-If.

       Find-Grade.
           Set Entry-Not-Found To True
           Set Grade-Idx To 1
           Search Grade-Entry
               At End
                   Display "Unknown grade " His-Grade
                           " student " His-Student
                   Add 1 To Problem-Count
               When GT-Grade (Grade-Idx) = His-Grade
                   Set Entry-Found To True
           End-Search.

      * Keep one entry per course, with the better of the attempts
       Record-Attempt.
           Set Entry-Not-Found To True
           Set Att-Idx To 1
           Perform Until Att-Idx > Attempt-Count Or Entry-Found
               If AT-Course (Att-Idx) = His-Course
                   Set Entry-Found To True
               Else
                   Set Att-Idx Up By 1
               End-If
           End-Perform
           If Entry-Not-Found
               If Attempt-Count < 80
                   Add 1 To Attempt-Count
                   Set Att-Idx To Attempt-Count
                   Move His-Course     To AT-Course (Att-Idx)
                   Move Course-Credits To AT-Credits (Att-Idx)
                   Perform Store-Grade
               Else
                   Display "Too many courses, student " His-Student
                   Add 1 To Problem-Count
               End-If
           Else
               If GT-Earns-Credit (Grade-Idx) = "Y"
                       And AT-Earned (Att-Idx) = "N"
                   Perform Store-Grade
               Else
                   If GT-Points (Grade-Idx) > AT-Points (Att-Idx)
                       Perform Store-Grade
                   End-If
               End-If
           End-If.

       Store-Grade.
           Move GT-Points (Grade-Idx)       To AT-Points (Att-Idx)
           Move GT-In-Gpa (Grade-Idx)       To AT-In-Gpa (Att-Idx)
           Move GT-Earns-Credit (Grade-Idx) To AT-Earned (Att-Idx).

       Print-Summary.
           Move 0 To Cum-Points Cum-Gpa-Credits
           Move Stu-Transfer-Credits To Cum-Earned
           Perform Varying Att-Idx From 1 By 1
                   Until Att-Idx > Attempt-Count
               If AT-In-Gpa (Att-Idx) = "Y"
                   Compute Cum-Points = Cum-Points +
                       AT-Credits (Att-Idx) * AT-Points (Att-Idx)
                   Add AT-Credits (Att-Idx) To Cum-Gpa-Credits
               End-If
               If AT-Earned (Att-Idx) = "Y"
                   Add AT-Credits (Att-Idx) To Cum-Earned
               End-If
           End-Perform
           If Cum-Gpa-Credits > 0
               Compute Gpa Rounded = Cum-Points / Cum-Gpa-Credits
           Else
               Move 0 To Gpa
           End-If
           Evaluate True
               When Cum-Gpa-Credits = 0
                   Move "No graded work" To Standing
               When Gpa >= 3.50 And Cum-Earned >= 12
                   Move "Honors list" To Standing
                   Add 1 To Honors-Count
               When Gpa < 2.00
                   Move "Academic probation" To Standing
                   Add 1 To Probation-Count
               When Other
                   Move "Good standing" To Standing
           End-Evaluate
           Move "Cumulative GPA" To GL-Text
           Move Gpa To GL-Gpa
           Move "   Credits earned" To GL-Credit-Text
           Move Cum-Earned To GL-Credits
           Write Transcript-Line From Gpa-Line
           Move Spaces To Transcript-Line
           String "    Standing: " Standing Delimited By Size
               Into Transcript-Line
           End-String
           Write Transcript-Line
           Move All "=" To Transcript-Line
           Write Transcript-Line.

       Report-Orphan.
           Display "No student record for " His-Student
                   " course " His-Course
           Add 1 To Problem-Count
           Perform Read-History.

       Read-Student.
           Read Student-File
               At End Set Student-Eof To True
           End-Read.

       Read-History.
           Read History-File
               At End Set History-Eof To True
           End-Read.
