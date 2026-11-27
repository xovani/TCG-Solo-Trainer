"""Development-only: snapshot the 44 public reference cards already identified in the cache."""
import concurrent.futures
import json
import sqlite3
import urllib.request
from pathlib import Path

root = Path(__file__).resolve().parent.parent
db = root / 'artifacts/backups/s23-post-04-inspection/solo-trainer.db'
connection = sqlite3.connect(db.as_uri() + '?mode=ro', uri=True)
cards = [json.loads(row[0]) for row in connection.execute("SELECT payload FROM card_catalog WHERE key LIKE 'card:%'")]
connection.close()
target = root / 'artifacts/references/effects'
target.mkdir(parents=True, exist_ok=True)

def fetch(card):
    destination = target / (card['providerId'] + '.json')
    if not destination.exists():
        request = urllib.request.Request(card['source'] if 'source' in card else 'https://api.tcgdex.net/v2/en/cards/' + card['providerId'], headers={'Accept': 'application/json'})
        with urllib.request.urlopen(request, timeout=25) as response:
            data = json.load(response)
        assert data['id'] == card['providerId']
        destination.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding='utf-8')
    data = json.loads(destination.read_text(encoding='utf-8'))
    return {'printing': card['id'], **{key: data.get(key) for key in ('name','category','hp','stage','types','evolveFrom','suffix','retreat','weaknesses','resistances','abilities','attacks','effect','trainerType','energyType')}}

with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
    results = list(pool.map(fetch, cards))
(target / 'summary.json').write_text(json.dumps(results, ensure_ascii=False, indent=2), encoding='utf-8')
print('Saved references:', len(results))
