from pathlib import Path
import json,re,sys
root=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(root/'scripts'))
from package_training_decks import text
assets=root/'app/src/main/assets'
manifest_path=assets/'presets/deck-library.json'
refs_path=assets/'presets/deck-library-references.json'
manifest=json.loads(manifest_path.read_text(encoding='utf-8'))
refs=json.loads(refs_path.read_text(encoding='utf-8'))
known={v['id']['setCode']+':'+str(int(v['id']['number'])) for v in refs}
newrefs=[]
for source in sorted((root/'artifacts/references/new-two-decks').glob('*.json')):
 data=json.loads(source.read_text(encoding='utf-8'))
 key=data['id']['setCode']+':'+str(int(data['id']['number']))
 if key in known:continue
 assert data.get('english') and data.get('portuguese'),key
 en,pt=data['english'],data['portuguese']
 assert en['id']==pt['id']==data['providerId'],key
 newrefs.append({'id':data['id'],'providerId':data['providerId'],'english':text(en),'portuguese':text(pt),'fetchedAt':0,'translationCheckedAt':0})
 known.add(key)
assert len(newrefs)==19,len(newrefs)
for slug,title in [('basic-box','Basic Box'),('mega-rayquaza','Mega Rayquaza')]:
 originals=(root/f'docs/examples/{slug}-usuario.txt').read_text(encoding='utf-8')
 # Preserve exactly the user's printing and names. Parser handles uncategorized TCG Live rows.
 rows=[]
 for line in originals.splitlines():
  q,name,c,n=re.fullmatch(r'(\d+)\s+(.+?)\s+([A-Z0-9]+)\s+(\d+)',line).groups()
  rows.append((int(q),name,c,str(int(n))))
 assert sum(x[0] for x in rows)==60
 target=assets/f'presets/{slug}.txt'
 assert not target.exists(),target
 target.write_text(originals,encoding='utf-8')
 identity='preset-'+slug+'-v1'
 assert all(e['id']!=identity for e in manifest['decks'])
 manifest['decks'].append({'id':identity,'name':title,'asset':f'presets/{slug}.txt','marker':'preset:'+slug+'-v1'})
refs+=newrefs
assert len(manifest['decks'])==14 and len(refs)==211
manifest_path.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
refs_path.write_text(json.dumps(refs,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print('PACKAGED',len(manifest['decks']),'decks',len(refs),'refs',len(newrefs),'new; exact 60 copies each')
