from pathlib import Path
root=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/ui'
for p in root.glob('*.kt'):
 for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if 'fun actionChoiceLabel(' in l or 'fun ActionSearch' in l: print(p.name,i,l.strip())
