from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]
path=root/'app/src/main/assets/presets/deck-library.json'
manifest=json.loads(path.read_text(encoding='utf-8'))
wanted={'preset-basic-box-v1','preset-mega-rayquaza-v1','preset-dhelmise-v1','preset-slowking-v1'}
assert len(manifest['decks'])==16
assert {x['id'] for x in manifest['decks'] if x.get('pendingEffects')}==wanted
for deck in manifest['decks']:
 if deck['id'] in wanted:deck['pendingEffects']=False
assert not any(x.get('pendingEffects') for x in manifest['decks'])
path.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print('Four decks unblocked after native rules and tests; 16/16 ready.')
