from pathlib import Path
r=Path(__file__).resolve().parents[1]
for p in (r/'app/src/main/java/br/com/solotrainer/domain').glob('*New*Catalog*'):print(p.name,p.stat().st_size)
for p in (r/'app/src/main/java/br/com/solotrainer/domain').glob('*Four*'):print(p.name,p.stat().st_size)
for p in (r/'app/src/test/java/br/com/solotrainer').rglob('*.kt'):
 if any(v in p.name.lower() for v in ['coin','ui','deck','rule']):print(p.relative_to(r))
