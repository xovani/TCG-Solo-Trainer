"""Maintenance: package only public card references, never decks/sessions/private zones from a device.

Run with Windows Python. Builds consume the committed assets, not the development cache DB.
"""
import argparse
import json
import re
import sqlite3
import textwrap
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'app/src/main/assets'

def key(card_id):
    return card_id['setCode'].upper() + ':' + (card_id['number'].lstrip('0') or '0')

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cache-db', type=Path, required=True)
    args = parser.parse_args()
    for source, name in [('mega-lucario-usuario.txt','mega-lucario.txt'),('dragapult-usuario.txt','dragapult.txt'),('dialga-usuario.txt','dialga.txt')]:
        (ASSETS/'presets'/name).write_text((ROOT/'docs/examples'/source).read_text(encoding='utf-8'),encoding='utf-8')
    rocket = (ROOT/'shared/src/main/kotlin/br/com/solotrainer/domain/RocketPreset.kt').read_text(encoding='utf-8').split('"""')[1]
    (ASSETS/'presets/rocket-mewtwo.txt').write_text(textwrap.dedent(rocket).strip()+'\n',encoding='utf-8')
    db = sqlite3.connect(args.cache_db.resolve().as_uri()+'?mode=ro',uri=True)
    # Read only the public reference table. No session or personal deck query is made.
    refs = [json.loads(row[0]) for row in db.execute("SELECT payload FROM card_catalog WHERE key LIKE 'card:%'")]
    db.close()
    references = {key(ref['id']): ref for ref in refs}
    # Reviewed snapshot includes the structured input needed for the seven compiled Dialga cards.
    reviewed = json.loads((ROOT/'app/src/test/resources/rules/dialga-deck-references.json').read_text(encoding='utf-8'))
    references.update({key(ref['id']):ref for ref in reviewed})
    manifest = json.loads((ASSETS/'presets/deck-library.json').read_text(encoding='utf-8'))
    needed = set()
    for deck in manifest['decks']:
        total = 0
        for line in (ASSETS/deck['asset']).read_text(encoding='utf-8').splitlines():
            match = re.fullmatch(r'(\d+)\s+.+?\s+([A-Z0-9-]+)\s+([A-Za-z0-9/-]+)',line.strip())
            if match:
                count, code, number = match.groups()
                total += int(count); needed.add(key({'setCode':code,'number':number}))
        assert total == 60, deck['id']
    assert needed <= references.keys(), 'Missing public references: '+str(needed-references.keys())
    result = []
    for printing in sorted(needed):
        ref = references[printing]
        assert ref.get('portuguese'), printing+' lacks Portuguese'
        ref['fetchedAt'] = 0; ref['translationCheckedAt'] = 0
        result.append(ref)
    (ASSETS/manifest['references']).write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
    print('Packaged decks:',len(manifest['decks']),'public bilingual references:',len(result))

if __name__ == '__main__':
    main()
