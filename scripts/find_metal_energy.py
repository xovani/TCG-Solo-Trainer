from pathlib import Path
r=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for p in r.glob('*Catalog.kt'):
 for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if 'energyType = EnergyType.METAL' in l or 'energyType=EnergyType.METAL' in l:
   print(p.name,i,l[:800])
