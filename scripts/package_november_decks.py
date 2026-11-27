"""Empacota listas PT e referências públicas; preserva IDs antigos e não duplica a Legião."""
from pathlib import Path
import json,sys,re,copy,urllib.request,concurrent.futures,urllib.parse
ROOT=Path(__file__).resolve().parents[1];sys.path.insert(0,str(ROOT/'scripts'))
from november_refs import decks,SOURCE
from package_training_decks import text
A=ROOT/'app/src/main/assets';P=A/'presets'
TITLES={'dragapult-dudunsparce':'Dragapult Dudunsparce','furia-terrestre':'Fúria Terrestre','legiao-ferro':'Legião de Ferro','mega-lucario-competitivo':'Mega Lucario Competitivo','mewtwo-rocket-limitless':'Mewtwo da Equipe Rocket — Limitless','supremacia-draconica':'Supremacia Dracônica'}
def main():
 manifest=json.loads((P/'deck-library.json').read_text(encoding='utf-8'));refs=json.loads((A/manifest['references']).read_text(encoding='utf-8'))
 bykey={x['id']['setCode']+':'+x['id']['number']:x for x in refs}
 for path in sorted((ROOT/'artifacts/references/november-decks').glob('*.json')):
  raw=json.loads(path.read_text(encoding='utf-8'));key=raw['id']['setCode']+':'+raw['id']['number']
  if key in bykey:continue
  if raw.get('english'):
   value=dict(id=raw['id'],providerId=raw['providerId'],english=text(raw['english']),portuguese=text(raw['portuguese']),fetchedAt=1793833200000)
  else:
   assert key in ['MEE:9','MEE:10'],key
   en,pt=('Basic Grass Energy','Energia Planta') if key=='MEE:9' else ('Basic Fire Energy','Energia Fogo')
   value=dict(id=raw['id'],providerId=raw['providerId'],english=dict(name=en,category='ENERGY',lines=['Basic Energy']),portuguese=dict(name=pt,category='ENERGY',lines=['Energia básica']),fetchedAt=1793833200000,referenceSource='https://limitlesstcg.com/cards/'+key.replace(':','/'))
  refs.append(value);bykey[key]=value
 for d in decks():
  slug=d['slug'];folder=ROOT/'docs/examples/novembro-2026';folder.mkdir(parents=True,exist_ok=True)
  original=SOURCE/d['file']
  if original.is_file():(folder/(slug+'-original.txt')).write_text(original.read_text(encoding='utf-8-sig'),encoding='utf-8')
  if slug=='legiao-ferro':
   for b in manifest['decks']:
    if b['id']=='preset-dialga-v1':b['name']=TITLES[slug]
   continue
  groups={x:[] for x in ['POKEMON','TRAINER','ENERGY']}
  for row in d['rows']:
   ref=bykey[row['setCode']+':'+row['number']];pt=ref['portuguese'];groups[pt['category']].append((row,pt['name']))
  lines=[]
  for k,header in [('POKEMON','Pokémon'),('TRAINER','Treinador'),('ENERGY','Energia')]:
   lines.append(header+': '+str(sum(row['quantity'] for row,name in groups[k])))
   lines.extend(f'{row["quantity"]} {name} {row["setCode"]} {row["number"]}' for row,name in groups[k]);lines.append('')
  lines.append('Total Cards: 60')
  target='presets/'+slug+'.txt';(A/target).write_text('\n'.join(lines)+'\n',encoding='utf-8')
  if not any(b['id']=='preset-'+slug+'-v1' for b in manifest['decks']):manifest['decks'].append(dict(id='preset-'+slug+'-v1',name=TITLES[slug],asset=target,marker='preset:'+slug+'-v1'))
 (P/'deck-library.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2),encoding='utf-8')
 (A/manifest['references']).write_text(json.dumps(refs,ensure_ascii=False,indent=2),encoding='utf-8')
 print('Biblioteca:',len(manifest['decks']),'decks;',len(refs),'referências.')

if __name__=='__main__':main()
