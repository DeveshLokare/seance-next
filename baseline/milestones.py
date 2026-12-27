"""Which milestones of docs/ROADMAP.md each program in programs/ needs, by patterns in the source: python milestones.py
A rough count for planning. The coverage report is exact, but stops early in many of these programs.
7 stands for constructs that no milestone plans."""
import re,glob,collections,os
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)),'programs'))
T={2:{'COMP':r'\bCOMP(-[35])?\b|\bBINARY\b|PACKED-DECIMAL','edited PIC':r'\bPIC\s+(?=\S*[Z$*/,+B]|\S*\bCR|\S*9\.9|\S*-)(?!X\(|S9)\S+','REDEFINES':r'\bREDEFINES\b','class test':r'\b(NUMERIC|ALPHABETIC)\b','SIGN clause':r'\bSEPARATE\b','BLANK ZERO':r'BLANK WHEN'},
3:{'OCCURS':r'\bOCCURS\b','ref mod':r'\([^()]*\w\s*:\s*[^()]*\)','STRING etc':r'\b(STRING|UNSTRING|INSPECT)\b','SEARCH':r'\bSEARCH\b','FUNCTION':r'\bFUNCTION\b','ACCEPT FROM':r'ACCEPT\s+\S+\s+FROM'},
4:{'GO TO':r'\bGO TO\b','PERFORM THRU':r'PERFORM\s+\S+\s+(THRU|THROUGH)','SECTIONs':r'(?m)^\s*(?!WORKING-STORAGE|LINKAGE|FILE\b|INPUT-OUTPUT|CONFIGURATION)[\w-]+\s+SECTION\.'},
5:{'files':r'FILE SECTION','COPY':r'\bCOPY\b','SORT':r'(?m)^\s*SORT\b','indexed':r'\bINDEXED\b(?!\s+BY)'},
6:{'CALL':r'\bCALL\b','LINKAGE':r'LINKAGE SECTION','RETURN-CODE':r'RETURN-CODE'},
7:{'variable exponent':r'\*\*\s*[A-Z(]'}}
M1={'EVALUATE':r'\bEVALUATE\b','88-level':r'(?m)^\s*88\s','SIZE ERROR':r'SIZE ERROR','REMAINDER':r'\bREMAINDER\b','INITIALIZE':r'\bINITIALIZE\b','levels 02-49':r'(?m)^\s*(0[2-9]|[1-4]\d)\s+[\w-]','FILLER':r'\bFILLER\b'}
need={};use=collections.Counter();m1=collections.Counter()
for f in sorted(glob.glob('*.cbl')):
    s=open(f).read().upper(); free='FORMAT IS FREE' in s
    L=[]
    for l in s.split('\n'):
        if free: l=l.split('*>')[0]
        else:
            if len(l)>6 and l[6] in '*/': continue
            l=l[7:72]
        L.append(re.sub(r"'[^']*'|\"[^\"]*\"","''",l))
    t='\n'.join(L); h={}
    for m,c in T.items():
        for n,r in c.items():
            if re.search(r,t): h.setdefault(m,[]).append(n); use[m,n]+=1
    for n,r in M1.items(): m1[n]+=bool(re.search(r,t))
    need[f]=set(h); print(f[:-4].ljust(9),h)
print(sorted(use.items(),key=lambda x:(x[0][0],-x[1]))); print(m1)
for order in ([2],[2,3],[2,4],[2,3,4],[2,3,4,5],[2,3,4,5,6],[2,3,4,5,6,7]): print(order,sum(v<=set(order) for v in need.values()))
for m in range(2,8): print('milestone',m,'needed by',sum(m in v for v in need.values()))
