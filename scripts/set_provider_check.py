from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
refs=json.loads((r/'app/src/main/assets/presets/deck-library-references.json').read_text(encoding='utf-8'))
for setcode in ['SSP','PFL','TWM','TEF','SCR','DLR','DRI']:
 for x in refs:
  if x['id']['setCode']==setcode:
   print(setcode,x['providerId']);break
