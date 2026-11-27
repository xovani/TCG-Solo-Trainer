"""Build the explicit reviewed deck catalogue; never interprets effect prose at runtime."""
import json
import re
import sqlite3
from pathlib import Path

root = Path(__file__).resolve().parent.parent
cards = json.loads((root / 'artifacts/references/effects/summary.json').read_text(encoding='utf-8'))
db = sqlite3.connect((root / 'artifacts/backups/s23-post-04-inspection/solo-trainer.db').as_uri() + '?mode=ro', uri=True)
translations = {json.loads(p)['providerId']: json.loads(p) for p, in db.execute("SELECT payload FROM card_catalog WHERE key LIKE 'card:%'")}
db.close()
effects = {
    'Fighting Gong':'gong', "Lillie's Determination":'lillie', "Iris's Fighting Spirit":'iris', "Boss's Orders":'gust',
    'Surfer':'surfer','Gravity Mountain':'gravity','Premium Power Pro':'power','Ultra Ball':'ultra', 'Night Stretcher':'stretcher',
    'Secret Box':'box','Switch':'switch','Air Balloon':'balloon','Arven':'arven','Iono':'iono','Mela':'mela',
    "Professor Turo's Scenario":'turo','Buddy-Buddy Poffin':'poffin','Earthen Vessel':'vessel','Rare Candy':'candy',
    'Counter Catcher':'catcher','Super Rod':'rod','Unfair Stamp':'stamp','Rescue Board':'rescue',
    'Technical Machine: Devolution':'tm-devolution','Technical Machine: Evolution':'tm-evolution',
}
abilities = {'Hariyama':'hariyama','Lunatone':'lunar','Fezandipiti ex':'fez','Bloodmoon Ursaluna ex':'seasoned',
    'Drakloak':'recon','Xatu':'xatu','Tatsugiri':'customers'}
attack_effects = {'Aura Jab':'aura','Mega Brave':'cooldown','Accelerating Stab':'cooldown','Cosmic Beam':'cosmic',
    'Cruel Arrow':'snipe','Blood Moon':'blood-moon','Phantom Dive':'phantom','Triple Strike':'triple',
    'Devolution':'devolution','Evolution':'tm-evolve'}
energy = {'Fire':'FIRE','Fighting':'FIGHTING','Psychic':'PSYCHIC'}
def q(s): return json.dumps(s, ensure_ascii=False)
def kind(t): return 'EnergyType.' + t.upper()
lines = ['package br.com.solotrainer.domain', '', '/** Explicit supported printings from the two user lists; generated from reviewed reference snapshots. */', 'object ExpandedCatalog {', '    val cards = listOf(']
aliases = []
for c in cards:
    set_code, number = c['printing']['setCode'], c['printing']['number']
    provider = next(value for value in translations.values() if value['id'] == c['printing'])
    name = c['name']
    if c['category'] == 'Energy': name = 'Basic ' + name
    args = [f'CardId({q(set_code)}, {q(number)})', q(name), 'CardCategory.' + {'Pokemon':'POKEMON','Trainer':'TRAINER','Energy':'ENERGY'}[c['category']], 'copyLimit = ' + ('60' if c['category'] == 'Energy' else '4'), 'validated = true', 'source = ' + q('https://limitlesstcg.com/cards/' + set_code + '/' + number)]
    if c['category'] == 'Pokemon':
        prize = 3 if name.startswith('Mega ') else 2 if name.endswith(' ex') else 1
        stage = {'Basic':0,'Stage1':1,'Stage2':2}[c['stage']]
        args += [f'prizeValue = {prize}', 'basic = ' + str(stage == 0).lower(), f'hp = {c["hp"]}', f'stage = {stage}', f'retreatCost = {c["retreat"]}', 'type = ' + kind(c['types'][0])]
        if c['evolveFrom']: args += ['evolvesFrom = ' + q(c['evolveFrom'])]
        if c['weaknesses']: args += ['weakness = ' + kind(c['weaknesses'][0]['type'])]
        if c['resistances']: args += ['resistance = ' + kind(c['resistances'][0]['type'])]
        if name == 'Dragapult ex': args += ['tera = true']
        if name in abilities: args += ['ability = ' + q(abilities[name])]
    if c['category'] == 'Trainer':
        assert name in effects
        args += ['effect = ' + q(effects[name]), 'trainerKind = ' + q(c['trainerType']), 'supporter = ' + str(c['trainerType'] == 'Supporter').lower()]
        if name in ('Secret Box','Unfair Stamp'): args += ['aceSpec = true']
    if c['category'] == 'Energy': args += ['energyType = EnergyType.' + energy[c['name'].split()[0]]]
    moves = []
    for a in c['attacks'] or []:
        attack_id = re.sub('[^a-z0-9]+','-',a['name'].lower()).strip('-')
        damage = 100 if a['name'] == 'Cruel Arrow' else int(re.sub('[^0-9]','',str(a.get('damage') or '0')) or '0')
        if a['name'] == 'Triple Strike': damage = 0
        attack_args = [q(attack_id), q(a['name']), 'listOf(' + ', '.join(kind(x) for x in a.get('cost',[])) + ')', str(damage)]
        if a['name'] == 'Wild Press': attack_args += ['recoil = 70']
        if a['name'] in attack_effects: attack_args += ['effect = ' + q(attack_effects[a['name']])]
        moves += ['AttackDefinition(' + ', '.join(attack_args) + ')']
    if moves: args += ['attacks = listOf(' + ', '.join(moves) + ')']
    lines += ['        CardDefinition(' + ', '.join(args) + '),']
    aliases += ['        ' + q(set_code + ':' + number.lstrip('0')) + ' to setOf(' + ', '.join(q(x) for x in sorted({c['name'], provider['portuguese']['name']})) + '),']
lines += ['    )', '    val aliases = mapOf(', *aliases, '    )', '}']
(root / 'shared/src/main/kotlin/br/com/solotrainer/domain/ExpandedCatalog.kt').write_text('\n'.join(lines) + '\n', encoding='utf-8')
print('Generated', len(cards), 'explicit definitions')
