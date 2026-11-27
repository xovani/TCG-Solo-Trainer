from pathlib import Path
root=Path(__file__).resolve().parents[1]
terms=['coin','moeda','heads','tails','flip','cara','coroa','confusionHeads','ResolveCheckup']
for p in sorted((root/'app/src/main/java/br/com/solotrainer').rglob('*.kt')):
 matches=[(i,l.strip()) for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1) if any(t.casefold() in l.casefold() for t in terms)]
 if matches:
  print('\n###',p.relative_to(root),len(matches))
  for i,l in matches:print(i,l[:260])
