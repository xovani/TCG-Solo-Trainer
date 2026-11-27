from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
lib=json.loads((r/'app/src/main/assets/presets/deck-library.json').read_text(encoding='utf-8'))
for x in lib['decks']:
 if x.get('pendingEffects'):print('PENDING',x['name'],x['id'])
print('TOTAL DECKS',len(lib['decks']))
