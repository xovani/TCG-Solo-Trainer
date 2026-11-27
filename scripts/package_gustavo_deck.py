from pathlib import Path
import json,re,sys,time,shutil
r=Path(__file__).resolve().parents[1];sys.path.insert(0,str(r/'scripts'))
from package_training_decks import text
assets=r/'app/src/main/assets';folder=r/'artifacts/references/gustavo'
manifest=json.loads((assets/'presets/deck-library.json').read_text(encoding='utf-8'))
refs=json.loads((assets/manifest['references']).read_text(encoding='utf-8'))
index=json.loads((assets/'card-images/index.json').read_text(encoding='utf-8'))
by={x['id']['setCode']+':'+x['id']['number']:x for x in refs}
canon={'PRE:102':'TWM:143','MEG:173':'SFA:61','PRE:117':'TEF:154','MEE:1':'MEE:9'}
for key,base in canon.items():
 c,n=key.split(':');d=json.loads((folder/f'{c}-{n}.json').read_text(encoding='utf-8'))
 assert all(str(int(d[k]['localId']))==n for k in ['english','portuguese'])
 for lang in ['english','portuguese']:
  if key!='MEE:1':assert d[lang]['effect']==json.loads(by[base][lang]['rulesJson'])['effect'],(key,lang)
 ref={'id':d['id'],'providerId':d['providerId'],'english':text(d['english']),'portuguese':text(d['portuguese']),'referenceSource':f'https://limitlesstcg.com/cards/{c}/{n}','fetchedAt':int(time.time()*1000)}
 if key=='MEE:1':
  # TCGdex calls it Grama. Presentation follows the existing Portuguese type Planta;
  # the original provider document remains in artifacts and rulesJson is unchanged.
  ref['portuguese']['name']='Energia Planta'
 if key not in by:refs.append(ref);by[key]=ref
 ext=d['artwork'].get('extension','webp');src=folder/f'{c}-{n}.{ext}';dest=assets/f'card-images/pt/{c}-{n}.{ext}'
 if not dest.exists():shutil.copyfile(src,dest)
 else:assert dest.read_bytes()==src.read_bytes()
 index[key]={'id':d['id'],'language':'pt','asset':str(dest.relative_to(assets)).replace('\\','/'),'url':d['artwork']['url'],'bytes':dest.stat().st_size}
source=r/'docs/examples/mewtwo-rocket-gustavo-original.txt'
raw=source.read_text(encoding='utf-8-sig');groups={x:[] for x in ['POKEMON','TRAINER','ENERGY']};total=0
for line in raw.splitlines():
 m=re.fullmatch(r'(\d+)\s+(.+)\s+([A-Z0-9]+)\s+(\d+)',line.strip());assert m,line
 q,name,c,n=m.groups();q=int(q);ref=by[c+':'+str(int(n))];groups[ref['portuguese']['category']].append((q,ref['portuguese']['name'],c,str(int(n))));total+=q
assert total==60
out=[]
for category,label in [('POKEMON','Pokémon'),('TRAINER','Treinador'),('ENERGY','Energia')]:
 rows=groups[category];out.append(f'{label}: {sum(x[0] for x in rows)}');out.extend(f'{q} {name} {c} {n}' for q,name,c,n in rows);out.append('')
out.append('Total Cards: 60');target='presets/mewtwo-rocket-gustavo.txt'
(assets/target).write_text('\n'.join(out)+'\n',encoding='utf-8')
id='preset-mewtwo-rocket-gustavo-v1'
if not any(x['id']==id for x in manifest['decks']):manifest['decks'].append({'id':id,'name':'Mewtwo da Equipe Rocket — Gustavo','asset':target,'marker':'preset:mewtwo-rocket-gustavo-v1'})
example=r/'docs/examples/mewtwo-rocket-gustavo-original.txt';example.write_text(raw,encoding='utf-8')
(assets/'presets/deck-library.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
(assets/manifest['references']).write_text(json.dumps(refs,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
(assets/'card-images/index.json').write_text(json.dumps(index,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
assert len(manifest['decks'])==17 and len(refs)==230 and len(index)==230
print('Packaged 17 decks, 230 bilingual references and exact Portuguese artworks.')
