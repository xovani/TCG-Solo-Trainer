"""Metadados revisados: nao infere handlers a partir de texto livre."""
import json,re,sys
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
q=lambda x:json.dumps(x,ensure_ascii=False)
POK={
'ASC:16':(None,['item-lock']), 'TEF:128':(None,[None,'dig-shield']),
'ASC:109':(None,['ignore-resistance']), 'DRI:102':(None,['ignore-resistance']),
'ASC:110':('cynthia-search',[None]), 'ASC:122':(None,[None,'settle-score']),
'ASC:150':(None,[None]), 'ASC:151':('evolution-guidance',[None]),
'ASC:153':(None,['bench-charge',None]), 'ASC:154':(None,['powerful-rage',None]),
'ASC:158':(None,[None,None]),'ASC:159':('recon',[None]),
'PRE:55':(None,['land-collapse',None]), 'PRE:47':(None,[None]),'PRE:48':(None,[None,None]),
'MEG:81':(None,['stony-kick','no-attack']), 'MEG:101':('lustrous-assist',[None]),
'DRI:93':(None,['corner','imitate-opponent']), 'JTG:80':(None,['crunch-coin']),
'BLK:53':(None,['abundant-harvest','earthquake']),
'PBL:42':(None,[None]),'PBL:43':(None,[None]),'PBL:44':(None,['push-down']),
'PBL:46':(None,['call-family',None]),'PBL:47':(None,['battle-claw','gaia-impact']),
}
TRAIN={
'SCR:133':'crispin','POR:84':'rosa','POR:71':'crushing-hammer','MEG:127':'risky-ruins',
'PBL:73':'skull-fossil','SCR:139':'lacey','POR:85':'tarragon','POR:73':'energy-swatter','POR:77':'lumiose',
'TEF:154':'maximum-belt','TEF:160':'salvatore','TWM:143':'bug-set','MEG:115':'energy-switch','CRI:80':'prism-tower',
'SVI:198':'youngster','DRI:163':'emcee','POR:79':'naveen','CRI:77':'emma','PRE:111':'haban-berry','ASC:211':'thick-scale'}
BASIC={'MEE:2':'FIRE','MEE:3':'WATER','MEE:4':'LIGHTNING','MEE:6':'FIGHTING','MEE:9':'GRASS','MEE:10':'FIRE','SVE:14':'FIGHTING'}

def main():
    sys.path.insert(0,str(ROOT/'scripts'));from november_refs import decks
    user={}
    for deck in decks():
        for x in deck['rows']:user.setdefault(x['setCode']+':'+x['number'],set()).add(x['name'])
    cards=[];aliases=[]
    for path in sorted((ROOT/'artifacts/references/november-decks').glob('*.json')):
        ref=json.loads(path.read_text(encoding='utf-8'));code=ref['id']['setCode'];n=ref['id']['number'];key=code+':'+n
        d=ref.get('english');names=set(user.get(key,[]));pt=ref.get('portuguese',{})
        if key in BASIC:
            t=BASIC[key];en={'FIRE':'Fire','WATER':'Water','LIGHTNING':'Lightning','FIGHTING':'Fighting','GRASS':'Grass'}[t]
            name=f'Basic {en} Energy';names.update([name,f'{en} Energy']);names.add(pt.get('name', 'Energia Planta' if key=='MEE:9' else 'Energia Fogo'))
            args=[f'CardId({q(code)}, {q(n)})',q(name),'CardCategory.ENERGY','copyLimit = 60','validated = true',f'energyType = EnergyType.{t}']
        else:
            assert d and pt,key
            name=d['name'];names.add(name);names.add(pt['name'])
            category='POKEMON' if key in POK else 'TRAINER'
            args=[f'CardId({q(code)}, {q(n)})',q(name),f'CardCategory.{category}','copyLimit = 4','validated = true']
            if key in POK:
                ability,effects=POK[key];stage={'Basic':0,'Stage1':1,'Stage2':2}[d['stage']]
                args += [f'prizeValue = {2 if name.endswith(" ex") else 1}',f'basic = {str(stage==0).lower()}',f'hp = {d["hp"]}',f'stage = {stage}',f'type = EnergyType.{d["types"][0].upper()}',f'retreatCost = {d.get("retreat",0)}']
                if d.get('evolveFrom'):args.append(f'evolvesFrom = {q(d["evolveFrom"])}')
                if ability:args.append('ability = '+q(ability))
                attacks=[]
                assert len(d['attacks'])==len(effects),key
                for i,(a,effect) in enumerate(zip(d['attacks'],effects)):
                    dmg=int(re.sub(r'\D','',str(a.get('damage',0))) or 0)
                    attack=[q(f'nov-{code.lower()}-{n}-{i}'),q(a['name']),'listOf('+', '.join('EnergyType.'+t.upper() for t in a.get('cost',[]))+')',str(dmg)]
                    if effect:attack.append('effect = '+q(effect))
                    attacks.append('AttackDefinition('+', '.join(attack)+')')
                args.append('attacks = listOf('+', '.join(attacks)+')')
                for field,arg in [('weaknesses','weakness'),('resistances','resistance')]:
                    if d.get(field):args.append(arg+' = EnergyType.'+d[field][0]['type'].upper())
            else:
                args += ['effect = '+q(TRAIN[key]),'trainerKind = '+q(d['trainerType']),'supporter = '+str(d['trainerType']=='Supporter').lower()]
                if key=='TEF:154':args.append('aceSpec = true')
                if key=='PBL:73':args += ['hp = 60','basic = false','stage = 0','type = EnergyType.COLORLESS','retreatCost = 0','prizeValue = 1','ability = "spiny-skull"']
        args.append('source = '+q('https://limitlesstcg.com/cards/'+code+'/'+n))
        cards.append('        CardDefinition('+', '.join(args)+'),')
        aliases.append('        '+q(key)+' to setOf('+', '.join(q(x) for x in sorted(names))+'),')
    text='package br.com.solotrainer.domain\n\n/** Referencias revisadas dos decks solicitados em novembro de 2026. */\nobject NovemberCatalog {\n    val cards = listOf(\n'+'\n'.join(cards)+'\n    )\n    val aliases = mapOf(\n'+'\n'.join(aliases)+'\n    )\n}\n'
    (ROOT/'shared/src/main/kotlin/br/com/solotrainer/domain/NovemberCatalog.kt').write_text(text,encoding='utf-8')
    print('Referencias nativas novas:',len(cards))
if __name__=='__main__':main()
