from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer'
for f in p.rglob('*.kt'):
 for i,l in enumerate(f.read_text(encoding='utf-8').splitlines(),1):
  if 'stadium.cardId' in l or 'stadium?.' in l and ('cardId' in l or 'owner' in l):
   print(f.relative_to(p),i,l.strip()[:220])
