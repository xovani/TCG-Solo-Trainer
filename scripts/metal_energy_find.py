from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for f in p.glob('*Catalog.kt'):
 for i,l in enumerate(f.read_text(encoding='utf-8').splitlines(),1):
  if 'Metal Energy' in l or ('METAL' in l and 'CardCategory.ENERGY' in l):
   print(f.name,i,l.strip()[:950].encode('ascii','xmlcharrefreplace').decode('ascii'))
