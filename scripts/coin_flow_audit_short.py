from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer'
for f in p.rglob('*.kt'):
 for n,l in enumerate(f.read_text(encoding='utf-8').splitlines(),1):
  if ('step.kind' in l and 'coin' in l) or ('effectKind' in l and 'coin' in l):
   print(f.name,n,l.strip())
