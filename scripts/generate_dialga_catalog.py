"""Generate reviewed printings from the saved bilingual snapshot, with explicit handler assignments.
This is a build-time maintenance tool, never a runtime prose interpreter.
"""
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1]
refs = json.loads((root / 'app/src/test/resources/rules/dialga-deck-references.json').read_text(encoding='utf-8'))
effects = {
    'CRI:63': (['special-energy-bonus'], 'startling-drop'),
    'WHT:69': (['energy-snipe', None], None),
    'PFL:73': (['find-friend', None], None),
    'PBL:60': (['steel-cutter'], None),
    'POR:59': (['memory-lock'], None),
    'PRE:70': (['no-attack'], 'metal-bridge'),
    'PFL:75': (['coated'], None),
    'PFL:74': (['discard-defender-energy'], None),
    'PRE:69': ([None, 'raging-hammer'], None),
    'ASC:148': (['recoil-50'], 'supreme-overlord'),
    'BLK:64': (['corner'], None),
    'PRE:67': ([None], 'protective-bell'),
    'PFL:72': (['draw-three', 'tool-drop'], None),
    'PBL:63': (['mirror-metal'], None),
}
trainers = {'ASC:215':'waitress', 'ASC:200':'surfer', 'POR:76':'judge', 'CRI:76':'az',
    'PBL:78':'gwynn', 'SSP:174':'drayton', 'JTG:146':'brock', 'TEF:148':'metal-lab',
    'ASC:184':'poffin', 'MEG:125':'candy', 'SSP:171':'deduction', 'MEG:118':'iron-defender', 'POR:72':'energy-search'}
def q(s): return json.dumps(s, ensure_ascii=False)
def en(s): return 'EnergyType.' + s.upper()
rows=[]; aliases=[]
for ref in refs:
    key = ref['id']['setCode'] + ':' + ref['id']['number']
    if key not in effects and key not in trainers: continue
    data=json.loads(ref['english']['rulesJson']); setcode, number=key.split(':')
    args=[f'CardId({q(setcode)}, {q(number)})',q(data['name']), 'CardCategory.' + ref['english']['category'],
          'copyLimit = 4', 'validated = true', f'source = {q("https://limitlesstcg.com/cards/"+setcode+"/"+number)}']
    if key in effects:
        codes,ability=effects[key]; stage={'Basic':0,'Stage1':1,'Stage2':2}[data['stage']]
        args += ['prizeValue = 1',f'basic = {str(stage==0).lower()}',f'hp = {data["hp"]}', f'stage = {stage}',f'retreatCost = {data["retreat"]}', f'type = {en(data["types"][0])}']
        if 'evolveFrom' in data: args += [f'evolvesFrom = {q(data["evolveFrom"])}']
        # TCGdex omitted these two printings; confirmed against their printed references.
        weak=data.get('weaknesses',[{'type':'Fire'}])[0]['type']
        resist=data.get('resistances',[{'type':'Grass'}])[0]['type']
        args += [f'weakness = {en(weak)}',f'resistance = {en(resist)}']
        if ability: args += [f'ability = {q(ability)}']
        attacks=[]
        for i,(attack,code) in enumerate(zip(data['attacks'],codes)):
            raw=str(attack.get('damage',0)); damage=int(''.join(c for c in raw if c.isdigit()) or 0)
            if code in ('tool-drop','steel-cutter'): damage=0
            a=[q('dialga-attack-'+str(i)),q(attack['name']), 'listOf('+', '.join(en(c) for c in attack.get('cost',[]))+')',str(damage)]
            if code=='recoil-50': a += ['recoil = 50']
            elif code: a += [f'effect = {q(code)}']
            attacks += ['AttackDefinition('+', '.join(a)+')']
        args += ['attacks = listOf('+', '.join(attacks)+')']
    else:
        args += [f'effect = {q(trainers[key])}',f'trainerKind = {q(data["trainerType"])}','supporter = '+str(data['trainerType']=='Supporter').lower()]
    rows.append('        CardDefinition('+', '.join(args)+'),')
    aliases.append('        '+q(key)+' to setOf('+', '.join(q(n) for n in sorted({data['name'],ref['portuguese']['name']}))+'),')
source='package br.com.solotrainer.domain\n\n/** Reviewed Dialga deck printings. Regenerate with scripts/generate_dialga_catalog.py. */\nobject DialgaCatalog {\n    val cards = listOf(\n'+'\n'.join(rows)+'\n    )\n    val aliases = mapOf(\n'+'\n'.join(aliases)+'\n    )\n}\n'
(root/'shared/src/main/kotlin/br/com/solotrainer/domain/DialgaCatalog.kt').write_text(source,encoding='utf-8')
print('Reviewed printings generated:',len(rows))
