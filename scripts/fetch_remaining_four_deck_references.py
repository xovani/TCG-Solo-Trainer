from pathlib import Path
import json,re,urllib.request,concurrent.futures,time
r=Path(__file__).resolve().parents[1]
mapping={'PBL':'me05','TEF':'sv05','TWM':'sv06','SCR':'sv07','CRI':'me04','SFA':'sv06.5','DRI':'sv10','30C':'30th'}
existing=json.loads((r/'app/src/main/assets/presets/deck-library-references.json').read_text(encoding='utf-8'))
known={x['id']['setCode']+':'+str(int(x['id']['number'])) for x in existing}
new={}
for slug in ['dhelmise','slowking']:
 for line in (r/f'docs/examples/{slug}-usuario.txt').read_text(encoding='utf-8').splitlines():
  match=re.fullmatch(r'(\d+)\s+(.+?)\s+([A-Z0-9]+)\s+(\d+)',line)
  assert match,line
  _,name,c,num=match.groups();num=str(int(num))
  if f'{c}:{num}' not in known:new[(c,num)]=name
assert len(new)==15,len(new)
folder=r/'artifacts/references/four-decks';folder.mkdir(parents=True,exist_ok=True)
def load_one(item):
 (code,num),name=item
 provider=mapping[code]+'-'+str(int(num)).zfill(3)
 path=folder/f'{code}-{num}.json'
 if path.is_file():
  cache=json.loads(path.read_text(encoding='utf-8'))
  if cache.get('providerId')==provider and cache.get('english') and cache.get('portuguese'):return code,num,cache
 record={'id':{'setCode':code,'number':num},'providerId':provider,'requestedName':name}
 for lang,key in [('en','english'),('pt','portuguese')]:
  for attempt in range(3):
   try:
    req=urllib.request.Request('https://api.tcgdex.net/v2/'+lang+'/cards/'+provider,
        headers={'User-Agent':'SoloTrainer-Effects/0.20.14','Accept':'application/json'})
    with urllib.request.urlopen(req,timeout=25) as response:record[key]=json.load(response)
    break
   except Exception as e:
    record[key+'Error']=repr(e)
    time.sleep(attempt)
 path.write_text(json.dumps(record,ensure_ascii=False,indent=2),encoding='utf-8')
 return code,num,record
with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:
 for code,num,j in pool.map(load_one,sorted(new.items())):
  en=j.get('english',{});pt=j.get('portuguese',{})
  print(code+':'+num,j['providerId'],en.get('name'),pt.get('name'),j.get('englishError'),j.get('portugueseError'),flush=True)
