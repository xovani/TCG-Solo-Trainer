from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
for p in sorted((r/'artifacts/references/new-two-decks').glob('*.json'))+sorted((r/'artifacts/references/four-decks').glob('*.json')):
 j=json.loads(p.read_text(encoding='utf-8'));e=j.get('english',{});pt=j.get('portuguese',{})
 print('##',p.stem, 'EN=',e.get('name'), 'PT=',pt.get('name'), 'cat=',e.get('category'),'trainer=',e.get('trainerType'),'stage=',e.get('stage'))
 print('BASE', {k:e.get(k) for k in ('hp','types','retreat','description','effect','abilities')})
 print('PT_BASE',{k:pt.get(k) for k in ('description','effect','abilities')})
 for i,a in enumerate(e.get('attacks',[])):
  print('ATK',i,a,'PT',pt.get('attacks',[{}]*len(e.get('attacks',[])))[i])
