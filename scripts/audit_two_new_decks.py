from pathlib import Path
import json,collections
root=Path(__file__).resolve().parents[1]
decks=[root/'docs/examples/basic-box-usuario.txt',root/'docs/examples/mega-rayquaza-usuario.txt']
refs=json.loads((root/'app/src/main/assets/presets/deck-library-references.json').read_text(encoding='utf-8'))
idx=json.loads((root/'app/src/main/assets/card-images/index.json').read_text(encoding='utf-8'))
lib=json.loads((root/'app/src/main/assets/presets/deck-library.json').read_text(encoding='utf-8'))
print("REF ROOT",type(refs),list(refs)[:6])
print("IDX ROOT",type(idx),list(idx)[:6]);print("LIB ROOT",list(lib),len(lib['decks']))
all_defs='\n'.join(p.read_text(encoding='utf-8') for p in (root/'app/src/main/java/br/com/solotrainer/domain').glob('*Catalog.kt'))
for path in decks:
 print("\nDECK",path.name)
 n=0
 for line in path.read_text(encoding='utf-8').splitlines():
  parts=line.strip().split()
  if not parts:continue
  q=int(parts[0]);coll,num=parts[-2:]
  n+=q
  key=f'{coll}:{int(num)}'
  in_def=f'CardId("{coll}", "{int(num)}")' in all_defs
  f=(root/f'app/src/main/assets/card-images/pt/{coll}-{int(num)}.webp')
  ref=key in refs if isinstance(refs,dict) else any(key in str(e) for e in refs)
  image=key in idx if isinstance(idx,dict) else any(key in str(e) for e in idx)
  print(f'{coll:3} {num:>3} {q} defined={in_def} image={f.is_file()} refs={ref} index={image} { " ".join(parts[1:-2])}')
 print('TOTAL',n)
