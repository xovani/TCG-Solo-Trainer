"""Generate reviewed metadata; handler names below are explicit decisions, never inferred prose.
New rows remain blocked until their handler is listed and tested in RulesCoverage.
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
q = lambda s: json.dumps(s, ensure_ascii=False)
en = lambda s: 'EnergyType.' + s.upper()
POKEMON = {
    'MEG:54': (None, ['switch']), 'MEG:55': ('psychic-draw-2', [None]),
    'MEG:56': ('psychic-draw-3', ['powerful-hand']), 'JTG:120': (None, ['switch', None]),
    'TEF:129': ('run-away-draw', [None]), 'JTG:56': ('fairy-zone', ['full-moon-rondo']),
    'SFA:40': ('ace-nullifier', [None]), 'JTG:97': (None, [None]),
    'JTG:98': ('trade', ['night-joker']), 'TWM:95': ('adrena-brain', ['confuse']),
    'JTG:116': (None, ['powerful-rage', None]), 'ASC:155': (None, ['shred','no-attack']),
    'JTG:96': (None, ['thieving-swipe']), 'SFA:39': ('subjugating-chains', ['irritated-outburst']),
    'POR:62': ('last-ditch-catch', ['tuck-tail']), 'ASC:142': ('fez', ['snipe']),
}
TRAINERS = {
    'PFL:87':'dawn', 'WHT:84':'hilda', 'MEG:114':'gust', 'TEF:146':'eri',
    'TWM:155':'lana-aid', 'POR:81':'poke-pad', 'MEG:125':'candy', 'PFL:94':'wondrous-patch',
    'ASC:196':'stretcher', 'DRI:168':'sacred-ash', 'ASC:181':'balloon', 'TWM:158':'lucky-helmet',
    'PFL:85':'battle-cage', 'SSP:170':'cyrano', 'POR:76':'judge', 'JTG:146':'brock',
    'PRE:112':'janine', 'JTG:143':'black-belt', 'JTG:153':'n-pp-up', 'CRI:82':'special-red-card',
    'PRE:95':'binding-mochi', 'PFL:92':'punk-helmet', 'DRI:180':'rocket-watchtower',
    'MEG:132':'wally-compassion',
}
ENERGIES = {'POR:88': ('Psychic','telepathic-energy'), 'SSP:191': ('Colorless','enriching-energy')}

def main():
    rows=[]; aliases=[]; refs=[]
    user_names={}
    for name in ['alakazam-dudunsparce','zoroark-n','lucario-hariyama']:
        for line in (ROOT/f'docs/examples/{name}-usuario.txt').read_text(encoding='utf-8').splitlines():
            m=re.fullmatch(r'\d+\s+(.+?)\s+([A-Z0-9]+)\s+(\d+)',line)
            if m: user_names.setdefault(m[2]+':'+m[3],set()).add(m[1])
    for path in sorted((ROOT/'artifacts/references/training-decks').glob('*.json')):
        ref=json.loads(path.read_text(encoding='utf-8'));code=ref['id']['setCode'];n=ref['id']['number'];key=code+':'+n
        if code=='MEE': continue # Verified Limitless printings handled separately, not TCGdex substitutions.
        d=ref['english'];refs.append(ref)
        category='POKEMON' if key in POKEMON else 'TRAINER' if key in TRAINERS else 'ENERGY'
        args=[f'CardId({q(code)}, {q(n)})',q(d['name']),'CardCategory.'+category,'copyLimit = 4','validated = true',f'source = {q("https://limitlesstcg.com/cards/"+code+"/"+n)}']
        if category=='POKEMON':
            ability,effects=POKEMON[key];stage={'Basic':0,'Stage1':1,'Stage2':2}[d['stage']]
            args += [f'prizeValue = {2 if d["name"].endswith(" ex") else 1}',f'basic = {str(stage==0).lower()}',f'hp = {d["hp"]}',f'stage = {stage}',f'type = {en(d["types"][0])}',f'retreatCost = {d["retreat"]}']
            if d.get('evolveFrom'):args += [f'evolvesFrom = {q(d["evolveFrom"])}']
            for field,arg in [('weaknesses','weakness'),('resistances','resistance')]:
                if d.get(field):args += [f'{arg} = {en(d[field][0]["type"])}']
            if ability:args += [f'ability = {q(ability)}']
            attacks=[]
            assert len(d['attacks'])==len(effects),key
            for i,(a,effect) in enumerate(zip(d['attacks'],effects)):
                damage=int(re.sub(r'\D','',str(a.get('damage',0))) or 0)
                if effect in ['powerful-hand','powerful-rage','irritated-outburst']:damage=0
                if effect=='snipe':damage=100
                aa=[q('training-'+str(i)),q(a['name']),'listOf('+', '.join(en(c) for c in a.get('cost',[]))+')',str(damage)]
                if effect=='switch':aa+=['switchSelf = true']
                elif effect:aa += [f'effect = {q(effect)}']
                attacks += ['AttackDefinition('+', '.join(aa)+')']
            args += ['attacks = listOf('+', '.join(attacks)+')']
        elif category=='TRAINER':
            args += [f'effect = {q(TRAINERS[key])}', f'trainerKind = {q(d["trainerType"])}',f'supporter = {str(d["trainerType"]=="Supporter").lower()}']
        else:
            energy,effect=ENERGIES[key];args += [f'energyType = {en(energy)}',f'effect = {q(effect)}']
            if key == 'SSP:191': args += ['aceSpec = true']
        rows += ['        CardDefinition('+', '.join(args)+'),']
        names={d['name'],ref['portuguese']['name']} | user_names.get(key,set())
        aliases += [f'        {q(key)} to setOf('+', '.join(q(n) for n in sorted(names))+'),']
    for n,energy,pt in [(13,'Psychic','Psíquica'),(14,'Fighting','Luta'),(15,'Darkness','Escuridão')]:
        key='MEE:'+str(n)
        rows += [f'        CardDefinition(CardId("MEE", "{n}"), "{energy} Energy", CardCategory.ENERGY, copyLimit = 60, validated = true, energyType = {en(energy)}, source = "https://limitlesstcg.com/cards/MEE/{n}"),']
        aliases += [f'        "{key}" to setOf('+', '.join(q(name) for name in sorted(user_names[key]|{energy+' Energy','Energia '+pt}))+'),']
    output='package br.com.solotrainer.domain\n\n/** Reviewed public printings; generated by scripts/generate_training_catalog.py. */\nobject TrainingDeckCatalog {\n    val cards = listOf(\n'+'\n'.join(rows)+'\n    )\n    val aliases = mapOf(\n'+'\n'.join(aliases)+'\n    )\n}\n'
    (ROOT/'shared/src/main/kotlin/br/com/solotrainer/domain/TrainingDeckCatalog.kt').write_text(output,encoding='utf-8')
    print('Reviewed metadata rows:',len(rows),'(coverage remains controlled by executable handler registry)')

if __name__=='__main__':main()
