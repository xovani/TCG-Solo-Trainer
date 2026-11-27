from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for f in p.glob('*Catalog.kt'):
 for i,l in enumerate(f.read_text(encoding='utf-8').splitlines(),1):
  if 'CardId("MEE", "8")' in l or 'CardId("MEE", "7")' in l or 'Basic Metal Energy' in l:
   print(f.name,i,l[:600])
