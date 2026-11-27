from pathlib import Path
root=Path(__file__).resolve().parents[1]
for p in (root/'app/src/main/java/br/com/solotrainer').rglob('*.kt'):
 for i,line in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if 'DeckLibrary.load' in line or 'LibraryDeck(' in line or 'manifest.decks' in line:
   print(p.relative_to(root),i,line.strip()[:250])
