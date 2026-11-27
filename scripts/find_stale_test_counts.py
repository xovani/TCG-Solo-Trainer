from pathlib import Path
root=Path(__file__).resolve().parents[1]
terms=['size==12','size == 12','size==192','size == 192','count()==12','count() == 12','assertEquals(12','assertEquals(192','720,','12 decks','192 references','12,model.decks']
for p in (root/'app/src/test').rglob('*.kt'):
 for i,line in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if any(x in line for x in terms):print(p.relative_to(root),i,line.strip()[:240])
