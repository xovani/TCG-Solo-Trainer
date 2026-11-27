"""Build native Kotlin metadata for the 15 previously missing card printings."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parents[1]
source=root/'artifacts/references/four-decks'
q=lambda value:json.dumps(value,ensure_ascii=False)
types={'Grass':'GRASS','Fire':'FIRE','Water':'WATER','Lightning':'LIGHTNING','Psychic':'PSYCHIC',
 'Fighting':'FIGHTING','Darkness':'DARKNESS','Metal':'METAL','Fairy':'FAIRY','Colorless':'COLORLESS','Dragon':'DRAGON'}
abilities={
 '30C:66':'memory-helix','PBL:33':'hide-n-sneak','PBL:34':'hide-n-sneak','PBL:5':'hide-n-sneak',
 'PBL:6':'hide-n-sneak','SFA:47':'plasma-bane'}
attackEffects={
 '30C:66':['mew-teleport'], 'CRI:61':['forced-switch','discard-3-metal-plus-150'],
 'DRI:78':[None,'snipe-ex-210'],'PBL:33':[None],
 'PBL:34':['find-any-card'],'PBL:39':['vengeful-anchor'],'PBL:5':['place-one-counter'],
 'PBL:6':['hide-counter-sweep'],'SCR:57':['recover-pokemon-attack',None],
 'SCR:58':['slowking-seek',None],'SFA:47':['trifrost']}
trainers={'SFA:54':'academy-night','TEF:147':'explorers-guidance'}
energies={'TWM:166':'boomerang-energy','TWM:167':'legacy-energy'}
cards=[];aliases=[];statuses=[]
for f in sorted(source.glob('*.json')):
 data=json.loads(f.read_text(encoding='utf-8'))
 en=data['english'];pt=data['portuguese'];cardId=data['id']
 key=cardId['setCode']+':'+str(int(cardId['number']))
 assert en.get('id')==pt.get('id')==data['providerId'],key
 category=en['category'].upper()
 args=[f'CardId({q(cardId["setCode"])}, {q(cardId["number"])})',q(en['name']),
       f'CardCategory.{category}','copyLimit = '+('1' if key=='TWM:167' else '60' if category=='ENERGY' and key not in energies else '4'),
       'validated = false']
 if category=='POKEMON':
  stage={'Basic':0,'Stage1':1,'Stage2':2}[en['stage']]
  args+=['prizeValue = '+str(2 if en.get('suffix')=='ex' else 1),
        'basic = '+str(stage==0).lower(),'stage = '+str(stage),'hp = '+str(en['hp']),
        'type = EnergyType.'+types[en['types'][0]],'retreatCost = '+str(en.get('retreat',0))]
  if en.get('evolveFrom'):args.append('evolvesFrom = '+q(en['evolveFrom']))
  if key in abilities:args.append('ability = '+q(abilities[key]))
  assert key in attackEffects,key
  ids=attackEffects[key];assert len(ids)==len(en.get('attacks',[])),key
  attacks=[]
  for i,a in enumerate(en['attacks']):
   damage=int(re.sub('[^0-9]','',str(a.get('damage') or '')) or 0)
   props=[q('remaining-'+key.lower().replace(':','-')+'-'+str(i)),q(a['name']),
          'listOf('+', '.join('EnergyType.'+types[x] for x in a.get('cost',[]))+')',str(damage)]
   if ids[i]:props.append('effect = '+q(ids[i]))
   if key=='30C:66':props.append('switchSelf = true')
   attacks.append('AttackDefinition('+', '.join(props)+')')
  args.append('attacks = listOf('+', '.join(attacks)+')')
  for field,attr in [('weaknesses','weakness'),('resistances','resistance')]:
   if en.get(field):args.append(attr+' = EnergyType.'+types[en[field][0]['type']])
 elif category=='TRAINER':
  effect=trainers[key];kind=en.get('trainerType','Stadium')
  args+=['effect = '+q(effect),'trainerKind = '+q(kind),
         'supporter = '+str(kind=='Supporter').lower()]
 elif category=='ENERGY':
  effect=energies[key]
  args+=['effect = '+q(effect),'energyType = EnergyType.COLORLESS']
  if effect=='legacy-energy':args.append('aceSpec = true')
 else:raise ValueError((key,category))
 args.append('source = '+q('https://limitlesstcg.com/cards/pt/'+cardId['setCode']+'/'+cardId['number']))
 cards.append('        CardDefinition('+', '.join(args)+'),')
 aliases.append('        '+q(key)+' to setOf('+', '.join(q(x) for x in sorted({pt['name'],en['name'],data['requestedName']}))+'),')
 statuses.append({'id':key,'pt':pt['name'],'effectCodes':ids if category=='POKEMON' else [trainers.get(key,energies.get(key))],'validated':False})
assert len(cards)==15
content='package br.com.solotrainer.domain\n\n/** Exact printings with their printed mechanics; never claim an unverified effect is playable. */\nobject RemainingDeckCatalog {\n    val cards = listOf(\n'+'\n'.join(cards)+'\n    )\n    val aliases = mapOf(\n'+'\n'.join(aliases)+'\n    )\n}\n'
output=root/'shared/src/main/kotlin/br/com/solotrainer/domain/RemainingDeckCatalog.kt'
assert not output.exists()
output.write_text(content,encoding='utf-8')
report=root/'artifacts/audits/remaining-cards-status.json'
report.write_text(json.dumps(statuses,indent=2,ensure_ascii=False),encoding='utf-8')
print('CATALOG READY',len(cards),'15 printings')
