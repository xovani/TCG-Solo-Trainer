from pathlib import Path
r=Path(__file__).resolve().parents[1]
terms=['Meowth','meowth','four-meowth','SearchableChoice','MatchActionPicker','workspace.close()','EndTurn','run-errand']
for p in (r/'app/src/main/java/br/com/solotrainer').rglob('*.kt'):
 for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if any(t in l for t in terms):
   if p.name in ('Meowth.kt',) or any(t in l for t in ('meowth','Meowth','MatchActionPicker','workspace.close()')):print(p.relative_to(r),i,l.strip()[:210])
