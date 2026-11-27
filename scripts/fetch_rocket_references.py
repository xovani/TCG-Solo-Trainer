"""Save bilingual printing references used to review the Rocket preset; maintenance only."""
import concurrent.futures
import json
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PRINTINGS = [("DRI", "sv10", n) for n in (81,20,19,122,121,120,51,87,171,177,170,174,176,178,173,182)] + [("SVI", "sv01", n) for n in (196,173,194)] + [("SFA", "sv06.5",61),("SSP","sv08",186)] + [("SVE","sve",n) for n in (9,13,15)]
DEST = ROOT / "app/src/main/assets/presets/rocket-references.json"

def fetch(printing):
    code, provider, number = printing
    result = {"id": {"setCode":code,"number":str(number)}, "providerId": f"{provider}-{number:03d}"}
    for lang, key in (("en","english"),("pt","portuguese")):
        url = f"https://api.tcgdex.net/v2/{lang}/cards/{result['providerId']}"
        try:
            with urllib.request.urlopen(url, timeout=45) as response:
                result[key] = json.load(response)
        except Exception as error:
            raise RuntimeError(url) from error
    return result

if __name__ == "__main__":
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        cards = list(pool.map(fetch, PRINTINGS))
    DEST.parent.mkdir(parents=True,exist_ok=True)
    DEST.write_text(json.dumps(cards,ensure_ascii=False,indent=2),encoding="utf-8")
    for c in cards:
        d=c['english']
        print(c['id'], {k:d[k] for k in ('name','stage','hp','types','evolveFrom','retreat','weaknesses','resistances','abilities','attacks','effect','trainerType','energyType') if k in d})
