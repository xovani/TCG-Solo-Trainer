from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for f in p.glob('*Catalog.kt'):
 for i,l in enumerate(f.read_text(encoding='utf-8').splitlines(),1):
  if 'energyType = EnergyType.METAL' in l:print(f.name,i,l[:300])
