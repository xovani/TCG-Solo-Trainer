from pathlib import Path
r=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer'
for p in r.rglob('*.kt'):
 for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if 'val GameState.actingPlayer' in l or 'get() = effects.firstOrNull()?.player' in l:
   print(p.name,i,l)
