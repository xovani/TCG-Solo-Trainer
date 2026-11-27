from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
for n in ['DLR-90','DLR-94','DLR-95']:
 p=r/'artifacts/references/new-two-decks'/f'{n}.json'
 j=json.loads(p.read_text(encoding='utf-8'))
 print(n,j['english'].get('effect'),j['portuguese'].get('effect'))
