from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for f in p.glob('*.kt'):
 for i,l in enumerate(f.read_text(encoding='utf-8').splitlines(),1):
  if ('.bench.size' in l or '5-' in l or '5 -' in l) and ('5' in l):
   print(f.name, i,l.strip()[:240])
