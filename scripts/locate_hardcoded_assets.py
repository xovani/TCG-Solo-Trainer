from pathlib import Path
r=Path(__file__).resolve().parents[1]/"app/src/test"
terms=['assertEquals(12,','assertEquals(192,','== 12','== 192','12 decks','192 printings']
for p in r.rglob('*.kt'):
 for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if any(t in l for t in terms):print(p.name,i,l.strip())
