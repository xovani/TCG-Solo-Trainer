from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
domain=list((root/'app/src/main/java/br/com/solotrainer/domain').rglob('*.kt'))
app=[p for p in (root/'app/src/main/java/br/com/solotrainer').rglob('*.kt') if p not in domain]
tests=list((root/'app/src/test').rglob('*.kt'))
print('Domain files',len(domain),'app other',len(app),'tests',len(tests))
print('Domain android deps')
for p in domain:
 text=p.read_text(encoding='utf-8-sig')
 if re.search(r'\bimport\s+(android|androidx|br\.com\.solotrainer\.(?:ui|data))',text):
  print(p.name)
decls={}
for p in domain:
 for i,line in enumerate(p.read_text(encoding='utf-8-sig').splitlines(),1):
  m=re.match(r'\s*internal\s+(?:(?:data|sealed|enum|annotation|value|open)\s+)?(?:class|interface|object|fun|val|typealias)\s+([\w]+)',line)
  if m:
   name=m.group(1)
   decls.setdefault(name,[]).append((p.name,i,line.strip()))
print('INTERNAL DECLS',len(decls))
for name,items in sorted(decls.items()):
 used=[p.name for p in app if re.search(r'\b'+re.escape(name)+r'\b',p.read_text(encoding='utf-8-sig'))]
 testused=[p.name for p in tests if re.search(r'\b'+re.escape(name)+r'\b',p.read_text(encoding='utf-8-sig'))]
 if used or testused: print(name,items[0][0],len(used),'APP',len(testused),'TEST',used[:10],testused[:5])
print('INTERNAL TOTAL',sum(len(x) for x in decls.values()))
