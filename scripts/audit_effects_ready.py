from pathlib import Path
r=Path(__file__).resolve().parents[1]
for p in (r/'app/src/test/java').rglob('*.kt'):
 t=p.read_text(encoding='utf-8')
 if any(x in t for x in ['FourDeckEffects','four-ruler','rulers-roar','slowking-seek','preset-basic-box-v1']):
  print(p.relative_to(r),'lines',len(t.splitlines()))
