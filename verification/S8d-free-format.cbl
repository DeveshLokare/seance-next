       >>SOURCE FORMAT IS FREE
identification division.
program-id. p-s8d.
procedure division.
main-para.
display '[column one]' *> comment
*> a whole comment line
              display '[a line that runs well past column seventy-two of the old card format]'
	display '[after a tab]'
>>SOURCE FORMAT IS FIXED
000100     DISPLAY '[FIXED AGAIN]'                                      IGNORED
000200* A FIXED COMMENT
       >>SOURCE FREE
display '[free again]'
stop run.
