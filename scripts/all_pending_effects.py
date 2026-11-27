from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]
paths=list((root/'artifacts/references/new-two-decks').glob('*.json'))+list((root/'artifacts/references/four-decks').glob('*.json'))
for path in sorted(paths):
 x=json.loads(path.read_text(encoding='utf-8'))
 en,pt=x.get('english',{}),x.get('portuguese',{})
 print('\n###',path.stem,'EN:',en.get('name'),'PT:',pt.get('name'),'category',en.get('category'),'trainerType',en.get('trainerType'),'hp',en.get('hp'),'stage',en.get('stage'))
 for k in ['effect','description']:
  if en.get(k):print(k,'EN:',en[k]);print(k,'PT:',pt.get(k))
 for key in ['abilities','attacks']:
  for i,item in enumerate(en.get(key,[])):
   native=pt.get(key,[])
   same=native[i] if i<len(native) else {}
   print(key,i,'name:',item.get('name'),'/PT',same.get('name'),'cost',item.get('cost'),'damage',item.get('damage'))
   print('EN:',item.get('effect'),'\nPT:',same.get('effect'))
