from pathlib import Path
import json,re,sys
root=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(root/'scripts'))
from package_training_decks import text
a=root/'app/src/main/assets'
manifest_path=a/'presets/deck-library.json'
refs_path=a/'presets/deck-library-references.json'
manifest=json.loads(manifest_path.read_text(encoding='utf-8'))
refs=json.loads(refs_path.read_text(encoding='utf-8'))
known={x['id']['setCode']+':'+str(int(x['id']['number'])):x for x in refs}
added=[]
for p in sorted((root/'artifacts/references/four-decks').glob('*.json')):
 j=json.loads(p.read_text(encoding='utf-8'))
 id=j['id'];key=id['setCode']+':'+str(int(id['number']))
 if key in known:continue
 assert j.get('english') and j.get('portuguese'),p
 en,pt=j['english'],j['portuguese']
 assert en['id']==pt['id']==j['providerId'],key
 ref={'id':id,'providerId':j['providerId'],'english':text(en),'portuguese':text(pt),'fetchedAt':0,'translationCheckedAt':0}
 refs.append(ref);known[key]=ref;added.append(key)
assert len(added)==15,len(added)
for slug,title in [('dhelmise','Dhelmise (Esconde-Some)'),('slowking','Slowking')]:
 entries=[]
 for line in (root/f'docs/examples/{slug}-usuario.txt').read_text(encoding='utf-8').splitlines():
  q,name,c,n=re.fullmatch(r'(\d+)\s+(.+?)\s+([A-Z0-9]+)\s+(\d+)',line).groups()
  n=str(int(n))
  card=known[c+':'+n]['portuguese']
  entries.append((int(q),card['name'],c,n,card['category']))
 assert sum(x[0] for x in entries)==60
 target=a/f'presets/{slug}.txt'
 assert not target.exists()
 lines=[]
 for cat,label in [('POKEMON','Pokémon'),('TRAINER','Treinador'),('ENERGY','Energia')]:
  subset=[x for x in entries if x[4]==cat]
  lines.append(f'{label}: {sum(x[0] for x in subset)}')
  lines.extend(f'{n} {name} {code} {number}' for n,name,code,number,_ in subset)
  lines.append('')
 lines.append('Total Cards: 60')
 target.write_text('\n'.join(lines)+'\n',encoding='utf-8')
 identity=f'preset-{slug}-v1'
 assert identity not in {x['id'] for x in manifest['decks']}
 manifest['decks'].append({'id':identity,'name':title,'asset':f'presets/{slug}.txt','marker':f'preset:{slug}-v1','pendingEffects':True})
 assert sum(x[0] for x in entries)==60
 print(slug,'60 cards',len(entries),'entries',flush=True)
assert len(refs)==226 and len(manifest['decks'])==16
refs_path.write_text(json.dumps(refs,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
manifest_path.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print('ADDED',len(added),'NEW REF; TOTAL',len(refs),'DECKS',len(manifest['decks']))
