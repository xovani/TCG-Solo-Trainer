"""Package reviewed public references and requested lists, preserving existing presets.
Native coverage is verified separately by the JVM suite and Gradle asset guard.
"""
import json
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'app/src/main/assets/presets'

def text(d):
    cosmetics={'image','illustrator','variants','variants_detailed','boosters','pricing','updated','legal','dexId'}
    mechanics={k:v for k,v in d.items() if k not in cosmetics}
    mechanics['set']={'id':d['set']['id']}
    lines=[]
    labels={'stage':'Estágio','trainerType':'Treinador','energyType':'Energia','evolveFrom':'Evolui de','suffix':'Regra','regulationMark':'Marca de regulamentação','effect':'Efeito','description':'Descrição'}
    for key,label in labels.items():
        if key in d:lines.append(label+': '+str(d[key]))
    for field,label in [('abilities','Habilidade'),('attacks','Ataque'),('weaknesses','Fraqueza'),('resistances','Resistência')]:
        for entry in d.get(field,[]):
            parts=[]
            for key in ['name','type','cost','damage','value','effect']:
                if key not in entry:continue
                value=entry[key]
                parts.append('Custo: '+', '.join(value) if isinstance(value,list) else ('Dano: ' if key=='damage' else '')+str(value))
            lines.append(label+': '+' · '.join(parts))
    if 'retreat' in d:lines.append('Recuo: '+str(d['retreat']))
    result={'name':d['name'],'category':{'Pokemon':'POKEMON','Pokémon':'POKEMON','Trainer':'TRAINER','Treinador':'TRAINER','Energy':'ENERGY','Energia':'ENERGY'}[d['category']], 'lines':lines, 'rulesJson':json.dumps(mechanics,ensure_ascii=False,separators=(',',':'))}
    for key in ['stage','hp']:
        if key in d:result[key]=d[key]
    return result

def main():
    refs=json.loads((ASSETS/'deck-library-references.json').read_text(encoding='utf-8'))
    index={r['id']['setCode']+':'+r['id']['number'].lstrip('0'):r for r in refs}
    for path in sorted((ROOT/'artifacts/references/training-decks').glob('*.json')):
        r=json.loads(path.read_text(encoding='utf-8'))
        if r['id']['setCode']=='MEE':continue
        entry={'id':r['id'],'providerId':r['providerId'],'english':text(r['english']),'portuguese':text(r['portuguese']),'fetchedAt':0,'translationCheckedAt':0}
        index[r['id']['setCode']+':'+r['id']['number']]=entry
    # These exact printings exist on Limitless but are absent from TCGdex.
    # Preserve the requested identity and explicitly record the independent source.
    for n,energy,pt in [(13,'Psychic','Psíquica'),(14,'Fighting','Luta'),(15,'Darkness','Escuridão')]:
        source=f'https://limitlesstcg.com/cards/MEE/{n}'
        index[f'MEE:{n}']={'id':{'setCode':'MEE','number':str(n)},'providerId':f'limitless-MEE-{n}',
            'referenceSource':source,'english':{'name':energy+' Energy','category':'ENERGY','lines':['Basic Energy','Reference: '+source]},
            'portuguese':{'name':'Energia '+pt,'category':'ENERGY','lines':['Energia básica','Referência: '+source]},'fetchedAt':0,'translationCheckedAt':0}
    manifest=json.loads((ASSETS/'deck-library.json').read_text(encoding='utf-8'))
    for stem,name in [('alakazam-dudunsparce','Alakazam Dudunsparce'),('zoroark-n','Zoroark ex do N'),('lucario-hariyama','Lucario Hariyama')]:
        (ASSETS/(stem+'.txt')).write_text((ROOT/f'docs/examples/{stem}-usuario.txt').read_text(encoding='utf-8'),encoding='utf-8')
        id='preset-'+stem+'-v1'
        if not any(d['id']==id for d in manifest['decks']):manifest['decks'].append({'id':id,'name':name,'asset':'presets/'+stem+'.txt','marker':'preset:'+stem+'-v1'})
    (ASSETS/'deck-library.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    (ASSETS/'deck-library-references.json').write_text(json.dumps(list(index.values()),ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print('Packaged',len(manifest['decks']),'decks and',len(index),'public bilingual references')

if __name__=='__main__':main()
