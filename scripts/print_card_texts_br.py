from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
files=list((r/'artifacts/references/new-two-decks').glob('*.json'))+list((r/'artifacts/references/four-decks').glob('*.json'))
for f in sorted(files):
 a=json.loads(f.read_text(encoding='utf-8'))
 if f.parent.name=='new-two-decks' and a['id']['setCode'] in ['MEE','SVI']:continue
 pt=a['portuguese']; en=a['english']
 print('===',f.stem,pt.get('name'),pt.get('category'),'stage=',pt.get('stage'),flush=True)
 if pt.get('effect'):print('TRAINER',pt['effect'])
 for k in ['abilities','attacks']:
  for i,v in enumerate(pt.get(k,[])):
   print(k,i,v.get('name'),v.get('cost',''),v.get('damage',''),v.get('effect',''))
