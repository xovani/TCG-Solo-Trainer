from pathlib import Path
p=Path(__file__).resolve().parents[1]/'# Desenvolvimento App TCG Solo Trai.md'
lines=p.read_text(encoding='utf-8').splitlines()
terms=('tcgdex','imagem em português','imagens em português','assets.tcgdex','limitless','efeitos das cartas','implementa','fetch_portuguese_artwork')
for term in terms:
 found=[i for i,l in enumerate(lines) if term.casefold() in l.casefold()]
 print('\n',term,'MATCHES',len(found))
 for i in found[-7:]:
  print('line',i+1,lines[i][:260])
