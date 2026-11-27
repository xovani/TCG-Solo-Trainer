from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]
file=root/'app/src/main/assets/presets/deck-library.json'
data=json.loads(file.read_text(encoding='utf-8'))
for entry in data['decks']:
 if entry['id'] in ('preset-basic-box-v1','preset-mega-rayquaza-v1'):
  entry['pendingEffects']=True
file.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
