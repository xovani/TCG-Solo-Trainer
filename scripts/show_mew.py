import json
from pathlib import Path
r=Path(__file__).resolve().parents[1]
p=r/'artifacts/references/four-decks/30C-66.json'
j=json.loads(p.read_text(encoding='utf-8'))
for lang in ('english','portuguese'):
 x=j[lang]
 print(lang, 'name',x['name'],'hp',x.get('hp'),'type',x.get('types'),'rarity',x.get('rarity'))
 print('abilities',x.get('abilities'))
 print('attacks',x.get('attacks'))
 print('other',[(k,v) for k,v in x.items() if k in ['stage','retreat','weaknesses','resistances','suffix','description']])
