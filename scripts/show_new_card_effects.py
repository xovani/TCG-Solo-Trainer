from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
for p in sorted((r/'artifacts/references/new-two-decks').glob('*.json')):
 z=json.loads(p.read_text(encoding='utf-8'));e=z.get('english',{});t=z.get('portuguese',{})
 print('\n'+p.stem+' '+str(e.get('name'))+' / '+str(t.get('name'))+' hp='+str(e.get('hp'))+' types='+str(e.get('types')))
 for key in ['stage','evolveFrom','suffix','trainerType','effect','abilities','attacks','energyType','retreat','weaknesses','resistances']:
  if key in e:print(' ',key,':',str(e[key])[:1000])
