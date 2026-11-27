from pathlib import Path
r=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for p in r.glob('*Catalog.kt'):
 print(p.name,p.stat().st_size)
