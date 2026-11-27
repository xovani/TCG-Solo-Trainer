from pathlib import Path
root=Path(__file__).resolve().parents[1]
for p in (root/'app/src/main/java/br/com/solotrainer').rglob('*.kt'):
 l=p.read_text(encoding='utf-8').splitlines()
 for i,x in enumerate(l):
  if 'object DeckValidator' in x or 'data class DeckValidation' in x:
   print(p,i+1,'\n'.join(l[i:i+60]))
