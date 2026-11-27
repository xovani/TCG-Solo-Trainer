from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
m=json.loads((r/"app/src/main/assets/presets/deck-library.json").read_text(encoding="utf-8"))
for deck in m["decks"]: print(deck["id"],"pendingEffects",deck.get("pendingEffects"))