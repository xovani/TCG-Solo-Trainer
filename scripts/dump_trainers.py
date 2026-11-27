from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
for n in ['DLR-90','DLR-94','DLR-95']:
 j=json.loads((r/'artifacts/references/new-two-decks'/f'{n}.json').read_text(encoding='utf-8'))
 print(n,repr(j['english']),repr(j['portuguese']))
