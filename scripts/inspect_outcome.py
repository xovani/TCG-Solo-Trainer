from pathlib import Path
root=Path(__file__).resolve().parents[1]
for p in (root/'app/src/main/java/br/com/solotrainer').rglob('*.kt'):
 for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if any(k in l for k in ['fun concede(', 'fun abandon(', 'GameResult(', 'fun finish(', 'fun surrender(', 'Desistir']):
   print(str(p.relative_to(root)),i,l.strip()[:190])
