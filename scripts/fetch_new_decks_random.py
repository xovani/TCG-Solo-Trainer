import os
from pathlib import Path
import json,re,urllib.request,concurrent.futures
R=Path(__file__).resolve().parents[1];A=R/'app/src/main/assets';D=R/'artifacts/references/new-decks-random';D.mkdir(parents=True,exist_ok=True)
S=Path(os.environ.get('SOLO_TRAINER_DECK_SOURCE', str(Path.home()/'Pokemon TCG'/'Decks')))
FILES=['Deck - Hydrapple.txt','Deck - Zoroark ex do N - LAIC2026.txt','Deck - Greninja ex.txt']
SETS={'ASC':'me02.5','MEG':'me01','SCR':'sv07','TWM':'sv06','JTG':'sv09','CRI':'me04','PRE':'sv08.5','POR':'me03','SFA':'sv06.5','WHT':'sv10.5w'}
refs=json.loads((A/'presets/deck-library-references.json').read_text('utf-8'));known={x['id']['setCode']+':'+x['id']['number'] for x in refs}
rows=set()
for file in FILES:
 for line in (S/file).read_text('utf-8-sig').splitlines():
  m=re.fullmatch(r'(\d+)\s+(.+)\s+([A-Z0-9]+)\s+(\d+)',line.strip())
  if m and m[3]+':'+m[4] not in known:rows.add((m[3],m[4]))
def fetch(row):
 c,n=row;p=D/f'{c}-{n}.json'
 if p.exists():return json.loads(p.read_text('utf-8'))
 d={'id':{'setCode':c,'number':n},'providerId':f'{SETS[c]}-{int(n):03d}'}
 for lang,key in [('en','english'),('pt','portuguese')]:
  try:
   with urllib.request.urlopen(f'https://api.tcgdex.net/v2/{lang}/cards/{d["providerId"]}',timeout=35) as f:d[key]=json.load(f)
  except Exception as e:d[key+'Error']=str(e)
 if d.get('portuguese',{}).get('image'):
  url=d['portuguese']['image']+'/high.webp'
  try:
   with urllib.request.urlopen(url,timeout=35) as f:(D/f'{c}-{n}.webp').write_bytes(f.read())
   d['artwork']={'url':url,'extension':'webp'}
  except Exception as e:d['artworkError']=str(e)
 p.write_text(json.dumps(d,ensure_ascii=False,indent=2),'utf-8')
 return d
with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:
 for d in pool.map(fetch,sorted(rows)):print(d['id'],d.get('english',{}).get('name'),d.get('portugueseError',''),d.get('artworkError',''),flush=True)
