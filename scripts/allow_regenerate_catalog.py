from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
p=r/'scripts/generate_two_deck_catalog.py'
t=p.read_text(encoding='utf-8').replace("assert not target.exists()","assert target.exists() and 'object TwoNewDeckCatalog' in target.read_text(encoding='utf-8')")
p.write_text(t,encoding='utf-8')
