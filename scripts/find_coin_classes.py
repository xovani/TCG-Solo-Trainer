from pathlib import Path
r=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for p in r.glob('*.kt'):
 t=p.read_text(encoding='utf-8')
 if 'class D6' in t or 'class VirtualCoin' in t:print(p.name, '\n'.join(t.splitlines()[max(0,[i for i,x in enumerate(t.splitlines()) if 'class D6' in x or 'class VirtualCoin' in x][0]-3):][:48]))
