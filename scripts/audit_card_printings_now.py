from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]
files=list((root/'artifacts/references/new-two-decks').glob('*.json'))+list((root/'artifacts/references/four-decks').glob('*.json'))
for p in sorted(files):
 x=json.loads(p.read_text(encoding='utf-8'))
 e=x['english']; t=x['portuguese']; key=p.stem
 print('===',key, e.get('name',''), e.get('category',''))
 for section in ['abilities','attacks']:
  for i,y in enumerate(e.get(section,[])):
   effect=str(y.get('effect','')).replace('\\n',' ')
   print(section, i, y.get('name'), 'cost',y.get('cost'), 'damage',y.get('damage'),'EFFECT',effect[:500])
 for sec in ['effect']:
  if e.get(sec):print(sec,str(e.get(sec))[:600])
