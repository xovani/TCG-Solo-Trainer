"""Fetch public EN/PT references for the three explicitly requested training decks.
Never reads a device or personal game database. Does not publish into the library.
"""
import concurrent.futures
import json
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PRINTINGS = {
    'MEG': ('me01', [54,55,56,114,125,132]),
    'JTG': ('sv09', [120,56,97,98,116,96,146,143,153]),
    'TEF': ('sv05', [129,146]), 'ASC': ('me02.5', [142,196,181,155]),
    'SFA': ('sv06.5', [40,39]), 'PFL': ('me02', [87,94,85,92]),
    'WHT': ('sv10.5w', [84]), 'TWM': ('sv06', [155,158,95]),
    'DRI': ('sv10', [168,180]), 'POR': ('me03', [81,88,76,62]),
    'MEE': ('mee', [13,14,15]), 'SSP': ('sv08', [191,170]),
    'PRE': ('sv08.5', [112,95]), 'CRI': ('me04', [82]),
}
DEST = ROOT / 'artifacts/references/training-decks'

def fetch(item):
    code, provider, number = item
    path = DEST / f'{code}-{number}.json'
    if path.exists():
        return json.loads(path.read_text(encoding='utf-8'))
    result = {'id': {'setCode': code, 'number': str(number)}, 'providerId': f'{provider}-{number:03d}'}
    for lang, key in [('en','english'), ('pt','portuguese')]:
        url = f"https://api.tcgdex.net/v2/{lang}/cards/{result['providerId']}"
        try:
            with urllib.request.urlopen(url, timeout=35) as response:
                result[key] = json.load(response)
        except Exception as error:
            result[key + 'Error'] = str(error)
    path.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
    return result

if __name__ == '__main__':
    DEST.mkdir(parents=True, exist_ok=True)
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        for result in pool.map(fetch, [(code, provider, n) for code, (provider, numbers) in PRINTINGS.items() for n in numbers]):
            print(json.dumps(result['id']) + ' ' + result.get('english', {}).get('name', result.get('englishError', '?')) + ' PT=' + str('portuguese' in result), flush=True)
