"""Splits newcob.val as its own EXEC85 does by default: optional lines A E H L T Y stay, the others become comments,
and XXXXXnnn placeholders ("X-cards") get values. python -I split.py newcob.val outdir"""
import sys,os,re
src,out=sys.argv[1:3]
KEEP=set('AEHLTY')
CARD={'082':'GNU-LINUX','083':'GNU-LINUX','084':'OMITTED','051':'SWITCH-1','052':'SWITCH-2','054':'SWITCH-4','056':'SYSERR','057':'SYSIN','065':'5000','086':'PICTURE X(8)','067':'68000','068':'68000 WORDS','063':'"ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789+-*/=$,;.()<> A"','064':'"ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789+-*/=$,;.()<> A"','070':'STANDARD-1','073':'C01','090':'66','091':'69','053':'',**{'%03d'%k:'"X"' for k in range(30,44)},'081':'"@#$%^&~`"'}
os.makedirs(out+'/copy',exist_ok=True); f=None; names=set(); n=0
for l in open(src,encoding='latin-1'):
    l=l.rstrip('\r\n')
    if l.startswith('*HEADER'):
        p=[x.strip() for x in l[:60].split(',')]; name=p[-1]; assert re.fullmatch(r'[A-Z0-9]+',name),l
        f=None
        if p[1] in('COBOL','CLBRY') and name!='EXEC85':
            path=out+('/copy/'+name+'.cpy' if p[1]=='CLBRY' else '/'+name+'.cbl'); assert path not in names,path; names.add(path); f=open(path,'w',newline='\n',encoding='latin-1'); n+=1
        continue
    if l.startswith('*END-OF'): f=None; continue
    if not f: continue
    l=l.ljust(80); c=l[6]
    if c.isalpha() and c!='D': l=l[:6]+(' ' if c in KEEP else '*')+l[7:]
    if l[6]!='*':
        m=re.match(r'^(.{7} *)XXXXX(\d{3})(.*)$',l[:72])   # alone on its line
        if m and m[2] in CARD: l=(m[1]+CARD[m[2]]+m[3].rstrip()).ljust(72)[:72]+l[72:]
    f.write(l.rstrip()+'\n')
print(n,'files')
