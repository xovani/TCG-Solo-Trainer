from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for f in p.glob('*.kt'):
 for i,l in enumerate(f.read_text(encoding='utf-8').splitlines(),1):
  if 'CardId("SVE",' in l or ('CardId("MEE",' in l and 'METAL' in l):
   print(f.name,i,l.strip()[:850].encode('ascii','xmlcharrefreplace').decode('ascii'))
