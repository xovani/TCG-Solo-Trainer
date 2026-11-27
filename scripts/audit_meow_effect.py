from pathlib import Path
root=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for p in root.glob('*.kt'):
 lines=p.read_text(encoding='utf-8').splitlines()
 for i,s in enumerate(lines):
  if 'training-last-ditch' in s:
   print('##',p.name,'LINE',i+1)
   print('\n'.join(lines[max(0,i-8):i+14]))
