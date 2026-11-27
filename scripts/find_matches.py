from pathlib import Path
r=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain/DeckEffects.kt'
t=r.read_text(encoding='utf-8').splitlines()
for i,x in enumerate(t):
 if 'fun matches(' in x or 'energy-type:' in x:
  print(i+1,x[:180])
