import os
from pathlib import Path
import json,re,sys,shutil,time
R=Path(__file__).resolve().parents[1];sys.path.insert(0,str(R/'scripts'))
from package_training_decks import text
A=R/'app/src/main/assets';D=R/'artifacts/references/new-decks-random';P=A/'presets'
m=json.loads((P/'deck-library.json').read_text('utf-8'));refs=json.loads((A/m['references']).read_text('utf-8'));by={x['id']['setCode']+':'+x['id']['number']:x for x in refs};images=json.loads((A/'card-images/index.json').read_text('utf-8'))
raw=[]
for p in sorted(D.glob('*.json')):
 if not re.fullmatch(r'[A-Z]+-\d+\.json',p.name):continue
 d=json.loads(p.read_text('utf-8'));assert d.get('english') and d.get('portuguese'),p
 raw.append(d);key=d['id']['setCode']+':'+d['id']['number'];c,n=key.split(':')
 for lang in ['english','portuguese']:assert int(d[lang]['localId'])==int(n)
 by[key]={'id':d['id'],'providerId':d['providerId'],'english':text(d['english']),'portuguese':text(d['portuguese']),'referenceSource':f'https://limitlesstcg.com/cards/{c}/{n}','fetchedAt':int(time.time()*1000)}
 dest=A/f'card-images/pt/{c}-{n}.webp';src=D/f'{c}-{n}.webp'
 if dest.exists():assert dest.read_bytes()==src.read_bytes()
 else:shutil.copyfile(src,dest)
 images[key]={'id':d['id'],'language':'pt','asset':dest.relative_to(A).as_posix(),'url':d['artwork']['url'],'bytes':dest.stat().st_size}
m['decks']=[x for x in m['decks'] if x['id']!='preset-lucario-hariyama-v1']
source=Path(os.environ.get('SOLO_TRAINER_DECK_SOURCE', str(Path.home()/'Pokemon TCG'/'Decks')))
for slug,file,name in [('hydrapple','Deck - Hydrapple.txt','Hydrapple'),('zoroark-n-laic2026','Deck - Zoroark ex do N - LAIC2026.txt','Zoroark ex do N — LAIC2026'),('greninja-ex','Deck - Greninja ex.txt','Greninja ex')]:
 data=(source/file).read_text('utf-8-sig');assert sum(int(x[0]) for x in re.findall(r'^(\d+) (.+) ([A-Z0-9]+) (\d+)$',data,re.M))==60
 asset=f'presets/{slug}.txt';(A/asset).write_text(data+'\nTotal Cards: 60\n','utf-8')
 if not any(x['id']==f'preset-{slug}-v1' for x in m['decks']):m['decks'].append({'id':f'preset-{slug}-v1','name':name,'asset':asset,'marker':f'preset:{slug}-v1'})
used={c+':'+n for x in m['decks'] for c,n in re.findall(r'^\d+ .+ ([A-Z0-9]+) (\d+)$',(A/x['asset']).read_text('utf-8'),re.M)}
(P/'deck-library.json').write_text(json.dumps(m,ensure_ascii=False,indent=2)+'\n','utf-8')
(A/m['references']).write_text(json.dumps([by[k] for k in sorted(used)],ensure_ascii=False,indent=2)+'\n','utf-8')
(A/'card-images/index.json').write_text(json.dumps({k:images[k] for k in sorted(used)},ensure_ascii=False,indent=2)+'\n','utf-8')
T={'Grass':'GRASS','Fire':'FIRE','Water':'WATER','Lightning':'LIGHTNING','Psychic':'PSYCHIC','Fighting':'FIGHTING','Darkness':'DARKNESS','Metal':'METAL','Colorless':'COLORLESS','Dragon':'DRAGON','Fairy':'FAIRY'}
q=lambda x:json.dumps(x,ensure_ascii=False)
attackEffects={'ASC:8':['league-growl',None],'ASC:47':['league-hand50','league-sleep'],'CRI:20':['league-draw-one',None],'CRI:21':['league-search-three',None],'MEG:9':['push-down'],'MEG:12':['league-celebi-search',None],'POR:21':['league-jetting','league-nebula'],'PRE:35':['league-duskull',None],'PRE:37':['corner'],'SCR:14':['league-syrup'],'TWM:106':['find-any-card','league-mirage'],'TWM:18':['league-wave']}
abilities={'MEG:10':'league-wild-growth','SCR:14':'league-ripening','TWM:18':'league-festival','PRE:36':'league-cursed-50','PRE:37':'league-cursed-130'}
effects={'CRI:84':'league-bubbly','JTG:152':'league-n-castle','MEG:117':'league-vitality','SCR:136':'league-grand-tree','SFA:57':'league-colress','TWM:162':'league-cyclone','WHT:86':'league-ignition'}
lines=['package br.com.solotrainer.domain','','/** Exact PT/EN printings verified from saved publisher data; operations live in LeagueDeckEffects. */','object LeagueDeckCatalog {','    val cards=listOf(']
for d in raw:
 e=d['english'];key=d['id']['setCode']+':'+d['id']['number'];c,n=key.split(':');cat=e['category'];parts=[f'CardId({q(c)},{q(n)})',q(e['name']),f'CardCategory.{dict(Pokemon="POKEMON",Trainer="TRAINER",Energy="ENERGY")[cat]}','validated=true','copyLimit=4']
 if cat=='Pokemon':
  stage={'Basic':0,'Stage1':1,'Stage2':2}[e['stage']];parts+=['prizeValue='+str(3 if e['name'].startswith('Mega ') else 2 if e.get('suffix')=='ex' else 1),f'basic={str(stage==0).lower()}',f'stage={stage}',f'hp={e["hp"]}',f'retreatCost={e.get("retreat",0)}','type=EnergyType.'+T[e['types'][0]]]
  if e.get('evolveFrom'):parts+=['evolvesFrom='+q(e['evolveFrom'])]
  if key in ['TWM:106']:parts+=['tera=true']
  if key in abilities:parts+=['ability='+q(abilities[key])]
  for field,target in [('weaknesses','weakness'),('resistances','resistance')]:
   if e.get(field):parts+=[target+'=EnergyType.'+T[e[field][0]['type']]]
  aa=[]
  for i,a in enumerate(e.get('attacks',[])):
   dmg=a.get('damage',0);dmg=int(re.match(r'\d+',str(dmg))[0]) if re.match(r'\d+',str(dmg)) else 0
   cost='listOf('+','.join('EnergyType.'+T[x] for x in a.get('cost',[]))+')'
   ap=[q(f'league-{c.lower()}-{n}-{i}'),q(a['name']),cost,str(dmg)]
   eff=attackEffects.get(key,[None]*len(e.get('attacks',[])))[i]
   if eff:ap+=['effect='+q(eff)]
   aa.append('AttackDefinition('+','.join(ap)+')')
  parts+=['attacks=listOf('+','.join(aa)+')']
 elif cat=='Trainer':parts+=['trainerKind='+q(e['trainerType']),'supporter='+str(e['trainerType']=='Supporter').lower(),'aceSpec='+str('ACE SPEC' in e.get('rarity','')).lower()]
 else:parts+=['energyType=EnergyType.'+('WATER' if key=='CRI:84' else 'COLORLESS')]
 if key in effects:parts+=['effect='+q(effects[key])]
 parts+=['source='+q(f'https://limitlesstcg.com/cards/{c}/{n}')]
 lines+=['        CardDefinition('+','.join(parts)+'),']
lines+=['    )','    val aliases=mapOf(']+['        '+q(d['id']['setCode']+':'+d['id']['number'])+' to listOf('+q(d['portuguese']['name'])+'), ' for d in raw]+['    )','}']
(R/'shared/src/main/kotlin/br/com/solotrainer/domain/LeagueDeckCatalog.kt').write_text(('\n'.join(lines)+'\n').replace('listOf("Energia Water Borbulhante")','listOf("Energia Water Borbulhante","Energia Água Borbulhante")'),'utf-8')
print(len(m['decks']),'decks',len(used),'references',len(raw),'new printings')
