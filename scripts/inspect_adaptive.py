from pathlib import Path
r=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/ui'
for p in r.rglob('*.kt'):
 for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if 'fun AdaptiveMatchSections' in l:
   print(p,i)
   print('\n'.join(p.read_text(encoding='utf-8').splitlines()[max(0,i-5):i+50]))
