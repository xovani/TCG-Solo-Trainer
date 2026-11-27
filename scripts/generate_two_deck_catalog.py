"""Native metadata from verified PT/EN printings; unsupported effects NEVER falsely marked complete."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parents[1]
q=lambda x:json.dumps(x,ensure_ascii=False)
source=root/'artifacts/references/new-two-decks'
# Only cards with every printed behavior supported by the current engine are validated.
safe={'MEE:11','SVI:176','PFL:14','SSP:76','TEF:152','DLR:90'}
simple={'PFL:14': ['nov-pfl-14-0'], 'ASC:121':['nov-asc-121-0','nov-asc-121-1']}
abilities={'MEG:104':'run-errand','SSP:76':'skyliner','SSP:56':'snow-sink','DLR:84':'rulers-roar',
 'DLR:88':'excited-dive','DRI:39':'golden-flame','TEF:25':'rapid-vernier','TWM:25':'teal-dance'}
abilities_inactive={'MEG:104','SSP:76','SSP:56','DLR:84','DLR:88','DRI:39','TEF:25','TWM:25'}
trainer={'SVI:176':'judge','TEF:145':'ciphermaniac','TEF:152':'hero-cape','SCR:131':'area-zero',
 'DLR:90':'adventure-lantern','DLR:94':'legendary-pyroduct','DLR:95':'legendary-pyroduct'}
energies={'MEE:11':'WATER'}
out=[]
alias=[]
status=[]
for path in sorted(source.glob('*.json')):
 ref=json.loads(path.read_text(encoding='utf-8'))
 en=ref['english'];pt=ref['portuguese'];id=ref['id'];key=id['setCode']+':'+str(int(id['number']))
 name=en['name'];category=en['category'].upper()
 args=[f'CardId({q(id["setCode"])}, {q(id["number"])})',q(name),f'CardCategory.{category}',
   'copyLimit = '+('60' if category=='ENERGY' else '4'),
   'validated = '+str(key in safe).lower()]
 if category=='ENERGY':
  assert key in energies
  args.append(f'energyType = EnergyType.{energies[key]}')
 elif category=='TRAINER':
  t=en.get('trainerType','Item')
  assert key in trainer,key
  args+=['effect = '+q(trainer[key]),'trainerKind = '+q(t),
         'supporter = '+str(t=='Supporter').lower()]
  if key=='TEF:152':args.append('aceSpec = true')
 elif category=='POKEMON':
  stage={'Basic':0,'Stage1':1,'Stage2':2}[en['stage']]
  args+=['prizeValue = '+str(3 if name.startswith('Mega ') and name.endswith(' ex') else 2 if name.endswith(' ex') else 1),
         'basic = '+str(stage==0).lower(),'stage = '+str(stage),'hp = '+str(en['hp']),
         'retreatCost = '+str(en.get('retreat',0)),
         'type = EnergyType.'+en['types'][0].upper()]
  if en.get('evolveFrom'):args.append('evolvesFrom = '+q(en['evolveFrom']))
  if key in abilities:args.append('ability = '+q(abilities[key]))
  attacks=[]
  for i,a in enumerate(en.get('attacks',[])):
   value=a.get('damage',0)
   dmg=int(re.sub('[^0-9]','',str(value)) or 0)
   at=[q('twodeck-'+id['setCode'].lower()+'-'+id['number']+'-'+str(i)),q(a['name']),
      'listOf('+', '.join('EnergyType.'+x.upper() for x in a.get('cost',[]))+')',str(dmg)]
   # Printed text isn't executable yet: never silently apply unknown effects.
   if a.get('effect'):
    native={'PFL:14':['bonus-vs-ex-90'],'SSP:76':['no-attack'],'ASC:121':['revenge-ko-120','cooldown']}.get(key)
    at.append('effect = '+q(native[i] if native is not None else 'pending-two-deck-'+key.lower().replace(':','-')+'-'+str(i)))
   attacks.append('AttackDefinition('+', '.join(at)+')')
  args.append('attacks = listOf('+', '.join(attacks)+')')
  for field,keyname in [('weaknesses','weakness'),('resistances','resistance')]:
   if en.get(field):args.append(keyname+' = EnergyType.'+en[field][0]['type'].upper())
 else:raise RuntimeError((key,category))
 args.append('source = '+q('https://limitlesstcg.com/cards/pt/'+id['setCode']+'/'+id['number']))
 out.append('        CardDefinition('+', '.join(args)+'),')
 alias.append('        '+q(key)+' to setOf('+', '.join(q(x) for x in sorted({pt['name'],en['name'],ref['requestedName']}))+'),')
 status.append({'id':key,'pt':pt['name'],'nativeImplemented':key in safe,'reason':'Suporte existente' if key in safe else 'Efeito complexo aguardando handler nativo'})
k='package br.com.solotrainer.domain\n\n/** 19 novas impressões, texto e IDs autenticados; pendências não são executadas por aproximação. */\nobject TwoNewDeckCatalog {\n    val cards = listOf(\n'+'\n'.join(out)+'\n    )\n    val aliases = mapOf(\n'+'\n'.join(alias)+'\n    )\n}\n'
target=root/'shared/src/main/kotlin/br/com/solotrainer/domain/TwoNewDeckCatalog.kt'
assert target.exists() and 'object TwoNewDeckCatalog' in target.read_text(encoding='utf-8')
target.write_text(k,encoding='utf-8')
report=root/'artifacts/audits/two-deck-native-status.json'
report.parent.mkdir(exist_ok=True,parents=True)
report.write_text(json.dumps(status,ensure_ascii=False,indent=2),encoding='utf-8')
print(len(out),'new definitions',sum(x['nativeImplemented'] for x in status),'fully native')
