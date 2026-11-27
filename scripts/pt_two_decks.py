"""Write the two packaged presets with exact set/numbers but PT-BR names from vetted references."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parents[1]
asset=root/'app/src/main/assets'
refs=json.loads((asset/'presets/deck-library-references.json').read_text(encoding='utf-8'))
lookup={v['id']['setCode']+':'+str(int(v['id']['number'])):v for v in refs}
for slug in ('basic-box','mega-rayquaza'):
 groups={'POKEMON':[],'TRAINER':[],'ENERGY':[]}
 for line in (root/f'docs/examples/{slug}-usuario.txt').read_text(encoding='utf-8').splitlines():
  n,original,code,number=re.fullmatch(r'(\d+)\s+(.+?)\s+([A-Z0-9]+)\s+(\d+)',line).groups()
  key=f'{code}:{int(number)}';card=lookup[key]['portuguese']
  assert card['category'] in groups,key
  name=card['name']
  # Use the PT name in the official pt card reference, while retaining the user's exact printing.
  groups[card['category']].append((int(n),name,code,number))
 lines=[]
 for category,label in [('POKEMON','Pokémon'),('TRAINER','Treinador'),('ENERGY','Energia')]:
  items=groups[category]
  lines.append(f'{label}: {sum(r[0] for r in items)}')
  lines.extend(f'{quantity} {name} {code} {number}' for quantity,name,code,number in items)
  lines.append('')
 lines.append('Total Cards: 60')
 (asset/f'presets/{slug}.txt').write_text('\n'.join(lines)+'\n',encoding='utf-8')
 print(slug,[(k,len(v),sum(x[0] for x in v)) for k,v in groups.items()])
