"""Referencias publicas para os seis decks solicitados em novembro. Sem dados de partidas."""
from pathlib import Path
import json,re,urllib.request,concurrent.futures,shutil,os
ROOT=Path(__file__).resolve().parents[1]
SOURCE=Path(os.environ.get('SOLO_TRAINER_DECK_SOURCE',str(Path.home()/'Documents/xovani/Pokemon TCG/Decks')))
FILES={
 'dragapult-dudunsparce':'Deck - Dragapult Dundunsparce.txt',
 'furia-terrestre':'Deck - F\u00faria Terrestre.txt',
 'legiao-ferro':'Deck - Legi\u00e3o de Ferro.txt',
 'mega-lucario-competitivo':'Deck - Mega Lucario Comp.txt',
 'mewtwo-rocket-limitless':'Deck - Mewtho da Equipe Rocket Limitless.txt',
 'supremacia-draconica':'Deck - Supremacia Drac\u00f4nica.txt'}
SETS={'ASC':'me02.5','TEF':'sv05','SCR':'sv07','POR':'me03','MEG':'me01','MEE':'mee','PRE':'sv08.5','PBL':'me05','DRI':'sv10','BLK':'sv10.5b','JTG':'sv09','CRI':'me04','SVE':'sve','SVI':'sv01','TWM':'sv06'}
DEST=ROOT/'artifacts/references/november-decks'

def decks():
    result=[]
    for slug,file in FILES.items():
        source=SOURCE/file
        if not source.is_file():source=ROOT/'docs/examples/novembro-2026'/f'{slug}-original.txt'
        text=source.read_text(encoding='utf-8-sig')
        rows=[]
        for line in text.splitlines():
            m=re.fullmatch(r'(\d+)\s+(.+?)\s+([A-Z0-9]+)\s+(\d+)',line.strip())
            if m:rows.append(dict(quantity=int(m[1]),name=m[2],setCode=m[3],number=m[4]))
        assert sum(x['quantity'] for x in rows)==60,file
        result.append(dict(slug=slug,file=file,rows=rows))
    return result

def fetch(item):
    code,n=item;path=DEST/f'{code}-{n}.json'
    if path.exists():
        cached=json.loads(path.read_text(encoding='utf-8'))
        if cached.get('providerId')==f'{SETS[code]}-{int(n):03d}':return cached
        rejected=DEST/'rejected';rejected.mkdir(exist_ok=True)
        saved=rejected/path.name
        if not saved.exists():shutil.copyfile(path,saved)
    result=dict(id=dict(setCode=code,number=n),providerId=f'{SETS[code]}-{int(n):03d}')
    for lang,key in [('en','english'),('pt','portuguese')]:
        url=f'https://api.tcgdex.net/v2/{lang}/cards/{result["providerId"]}'
        try:
            with urllib.request.urlopen(url,timeout=30) as response:result[key]=json.load(response)
        except Exception as e:result[key+'Error']=str(e)
    path.write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
    return result
if __name__=='__main__':
    DEST.mkdir(parents=True,exist_ok=True)
    bundle=ROOT/'app/src/main/assets';manifest=json.loads((bundle/'presets/deck-library.json').read_text(encoding='utf-8'))
    refs=json.loads((bundle/manifest['references']).read_text(encoding='utf-8'));known={x['id']['setCode']+':'+x['id']['number'] for x in refs}
    work=sorted({(x['setCode'],x['number']) for d in decks() for x in d['rows'] if x['setCode']+':'+x['number'] not in known})
    with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:
        for x in pool.map(fetch,work):print(json.dumps(dict(id=x['id'],name=x.get('english',{}).get('name'),pt=x.get('portuguese',{}).get('name'),error=x.get('englishError')),ensure_ascii=True),flush=True)
