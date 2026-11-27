from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/androidTest/java'
for f in p.rglob('*.kt'):
 print(f.name, f.stat().st_size)
 for n,line in enumerate(f.read_text(encoding='utf-8').splitlines(),1):
  if '@Test' in line or 'fun ' in line and ('test' in line.lower() or 'install' in line.lower()):print(n,line.strip()[:180])
