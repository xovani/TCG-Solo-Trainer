from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for f in p.glob('*.kt'):
 if 'interface CardLookup' in f.read_text(encoding='utf-8') or 'object LiveCardLookup' in f.read_text(encoding='utf-8'):
  t=f.read_text(encoding='utf-8').splitlines()
  for i,l in enumerate(t):
   if 'interface CardLookup' in l or 'object LiveCardLookup' in l:print(f.name,i+1,'\n'.join(t[i:i+40]))
