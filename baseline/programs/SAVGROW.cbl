>>SOURCE FORMAT IS FREE
*> ---------------------------------------------------------------
*> savgrow - prints a savings growth table for the brochure
*> One line per year: deposits so far, interest, closing balance.
*> ---------------------------------------------------------------
identification division.
program-id. savgrow.

data division.
working-storage section.
01  plan-values.
    05  opening-deposit     pic 9(6)v99  value 2500.00.
    05  monthly-deposit     pic 9(5)v99  value 150.00.
    05  annual-rate         pic 9v9(4)   value 0.0365.
    05  plan-years          pic 99       value 10.
01  balance                 pic 9(8)v99  value zero.
01  month-interest          pic 9(6)v99.
01  year-interest           pic 9(6)v99.
01  total-interest          pic 9(7)v99  value zero.
01  total-deposits          pic 9(8)v99  value zero.
01  year-no                 pic 99.
01  month-no                pic 99.
01  table-line.
    05  tl-year             pic zz9.
    05  filler              pic x(3)     value spaces.
    05  tl-deposits         pic zzz,zz9.99.
    05  filler              pic x(3)     value spaces.
    05  tl-interest         pic zz,zz9.99.
    05  filler              pic x(3)     value spaces.
    05  tl-balance          pic zzz,zz9.99.

procedure division.
main-line.
    move opening-deposit to balance total-deposits
    display "Year    Deposits    Interest      Balance"
    display "----  ----------  ----------  -----------"
    perform varying year-no from 1 by 1 until year-no > plan-years
        move zero to year-interest
        perform varying month-no from 1 by 1 until month-no > 12
            compute month-interest rounded = balance * annual-rate / 12
            add month-interest to balance year-interest
            add monthly-deposit to balance total-deposits
        end-perform
        add year-interest to total-interest
        perform print-year
    end-perform
    display " "
    move total-interest to tl-interest
    display "Total interest earned: " tl-interest
    stop run.

print-year.
    move year-no        to tl-year
    move total-deposits to tl-deposits
    move year-interest  to tl-interest
    move balance        to tl-balance
    display table-line.
