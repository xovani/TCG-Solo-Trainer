from pathlib import Path
r=Path(__file__).resolve().parents[1]
for p in (r/'app/src/test').rglob('*.kt'):
 for i,line in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if any(q in line for q in [
   '14,', '211,','size==14','size == 14','size==211',
   'preset-basic-box-v1','preset-mega-rayquaza-v1',
   'TwoNewDeckCatalog.cards','remaining-cards'
  ]):
   print(p.relative_to(r),i,line.strip()[:280])
