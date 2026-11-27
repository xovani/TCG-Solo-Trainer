from pathlib import Path
root=Path(__file__).resolve().parents[1]
for p in (root/'app/src/main/java/br/com/solotrainer').rglob('*.kt'):
 for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if 'coin' in l.lower() and any(x in l for x in ['heads','tails','CoinFace','coinOutcome','coinEffect']):
   print(p.relative_to(root),i,l.strip()[:240])
