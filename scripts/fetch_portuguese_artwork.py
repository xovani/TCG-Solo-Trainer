"""Baixa somente artes PT para a biblioteca embarcada. Não usa dados de partidas."""
from pathlib import Path
import json,urllib.request,urllib.parse,re,concurrent.futures,time
ROOT=Path(__file__).resolve().parents[1];A=ROOT/'app/src/main/assets';DEST=A/'card-images/pt';CACHE=ROOT/'artifacts/references/portuguese-artwork'
def get(url):
 req=urllib.request.Request(url,headers={'User-Agent':'SoloTrainer/0.20.3 public-card-artwork','Accept':'application/json,image/webp,image/png,text/html'})
 with urllib.request.urlopen(req,timeout=20) as r:
  data=r.read(2_000_001)
  if len(data)>2_000_000:raise ValueError('Arquivo acima do limite')
  return data

def fetch(ref):
 id=ref['id'];key=id['setCode']+':'+id['number'];file=DEST/(id['setCode']+'-'+id['number']+'.webp');result=dict(id=id,language='pt')
 cache=CACHE/(file.stem+'.json');urls=[]
 # Preserve verified provenance when reusing bytes (including official PT fallbacks).
 index=A/'card-images/index.json'
 if file.exists() and index.exists():
  old=json.loads(index.read_text(encoding='utf-8')).get(key,{})
  if old.get('asset') and old.get('language')=='pt' and old.get('url'):
   data=file.read_bytes()
   if len(data)==old.get('bytes'):return key,old
 try:
  if cache.exists():d=json.loads(cache.read_text(encoding='utf-8'))
  else:
   d=json.loads(get('https://api.tcgdex.net/v2/pt/cards/'+ref['providerId']));cache.write_text(json.dumps(d,ensure_ascii=False),encoding='utf-8')
  if d.get('image'):urls.append(d['image']+'/high.webp')
 except Exception as e:result['metadataError']=str(e)
 if not urls:
  try:
   html=get('https://limitlesstcg.com/cards/'+id['setCode']+'/'+id['number']+'?translate=pt').decode('utf-8')
   found=re.findall(r'(https://[^"\s<>]+\.(?:png|webp|jpg))',html)
   for url in found:
    if id['setCode'] not in url:continue
    if '_PT' in url or '/pt/' in url:urls.append(url)
    elif '_EN' in url:urls.append(url.replace('_EN','_PT'))
  except Exception as e:result['fallbackError']=str(e)
 for url in dict.fromkeys(urls):
  try:
   u=urllib.parse.urlparse(url)
   assert u.scheme=='https' and ('/pt/' in u.path or '_PT' in u.path)
   assert u.hostname in ['assets.tcgdex.net','limitlesstcg.nyc3.cdn.digitaloceanspaces.com']
   data=get(url) if not file.exists() else file.read_bytes()
   assert data.startswith(b'RIFF') and data[8:12]==b'WEBP' or data.startswith(b'\x89PNG') or data.startswith(b'\xff\xd8')
   if not file.exists():file.write_bytes(data)
   result.update(asset='card-images/pt/'+file.name,url=url,bytes=len(data));break
  except Exception as e:result['imageError']=str(e)
 return key,result
if __name__=='__main__':
 DEST.mkdir(parents=True,exist_ok=True);CACHE.mkdir(parents=True,exist_ok=True)
 m=json.loads((A/'presets/deck-library.json').read_text(encoding='utf-8'));refs=json.loads((A/m['references']).read_text(encoding='utf-8'))
 output={}
 with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:
  for key,item in pool.map(fetch,refs):output[key]=item;print(key,'PT OK' if item.get('asset') else 'SEM ARTE PT',flush=True)
 (A/'card-images/index.json').write_text(json.dumps(output,ensure_ascii=False,indent=2),encoding='utf-8')
 report=dict(total=len(output),available=sum('asset' in x for x in output.values()),missing=[k for k,x in output.items() if 'asset' not in x],bytes=sum(x.get('bytes',0) for x in output.values()))
 (ROOT/'artifacts/audits/0203-portuguese-artwork.json').write_text(json.dumps(report,indent=2),encoding='utf-8');print(report)
