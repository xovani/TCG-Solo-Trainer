from pathlib import Path
import json,re,urllib.request,concurrent.futures
root=Path(__file__).resolve().parents[1]
folder=root/'artifacts/references/new-two-decks';folder.mkdir(parents=True,exist_ok=True)
sets={'SSP':'sv08','PFL':'me02','TWM':'sv06','TEF':'sv05','SCR':'sv07','DLR':'me06','DRI':'sv10','MEG':'me01','MEE':'mee','ASC':'me02.5','POR':'me03','JTG':'sv09','CRI':'me04','SFA':'sv06.5','SVI':'sv01'}
raw=[]
for filename in ('basic-box','mega-rayquaza'):
 for line in (root/f'docs/examples/{filename}-usuario.txt').read_text(encoding='utf-8').splitlines():
  m=re.fullmatch(r'(\d+)\s+(.+?)\s+([A-Z0-9]+)\s+(\d+)',line)
  assert m,line
  q,name,c,n=m.groups();raw.append((c,str(int(n)),name))
refs=json.loads((root/'app/src/main/assets/presets/deck-library-references.json').read_text(encoding='utf-8'))
known={x['id']['setCode']+':'+str(int(x['id']['number'])) for x in refs}
missing={(c,n):name for c,n,name in raw if f'{c}:{n}' not in known}
print('MISSING',len(missing),flush=True)
def get(item):
 (c,n),expected=item
 provider=f'{sets[c]}-{int(n):03d}'
 path=folder/f'{c}-{n}.json'
 if path.is_file():
  data=json.loads(path.read_text(encoding='utf-8'))
  if data.get('providerId')==provider:return (c,n),data
 output={'id':{'setCode':c,'number':n},'providerId':provider,'requestedName':expected}
 for lang,key in [('en','english'),('pt','portuguese')]:
  try:
   request=urllib.request.Request('https://api.tcgdex.net/v2/'+lang+'/cards/'+provider,headers={'User-Agent':'SoloTrainer/0.20.13 research','Accept':'application/json'})
   with urllib.request.urlopen(request,timeout=25) as response:output[key]=json.load(response)
  except Exception as error:output[key+'Error']=str(error)
 path.write_text(json.dumps(output,ensure_ascii=False,indent=2),encoding='utf-8')
 return (c,n),output
with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:
 for (c,n),data in pool.map(get,sorted(missing.items())):
  en=data.get('english',{});pt=data.get('portuguese',{})
  print(f'{c}:{n} provider={data["providerId"]} en={en.get("name")} pt={pt.get("name")} error={data.get("englishError")} / {data.get("portugueseError")}',flush=True)
