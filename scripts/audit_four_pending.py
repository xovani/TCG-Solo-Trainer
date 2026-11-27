from pathlib import Path
import json,re,collections
root=Path(__file__).resolve().parents[1]
refs=json.loads((root/'app/src/main/assets/presets/deck-library-references.json').read_text(encoding='utf-8'))
known={x['id']['setCode']+':'+str(int(x['id']['number'])):x for x in refs}
for slug in ['dhelmise','slowking']:
 p=root/f'docs/examples/{slug}-usuario.txt'
 print('\n'+slug)
 unique=set()
 amount=0
 for line in p.read_text(encoding='utf-8').splitlines():
  q,name,code,num=re.fullmatch(r'(\d+)\s+(.+?)\s+([A-Z0-9]+)\s+(\d+)',line).groups()
  key=code+':'+str(int(num));amount+=int(q)
  if key not in known:
   print(' NEW',key,repr(name));unique.add(key)
 print('TOTAL',amount,'NEW DISTINCT',len(unique))
for setcode in ['30C','PBL','PFL','POR','CRI','DRI','JTG']:
 print('SET',setcode,[(x['id']['setCode'],x['id']['number'],x['providerId']) for x in refs if x['id']['setCode']==setcode][:2])
