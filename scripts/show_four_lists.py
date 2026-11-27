from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
a=r/'app/src/main/assets'
d=json.loads((a/'presets/deck-library.json').read_text(encoding='utf-8'))
for row in d['decks']:
 if row.get('pendingEffects'):
  print('\n',row['name'])
  print((a/row['asset']).read_text(encoding='utf-8')[:3300])
