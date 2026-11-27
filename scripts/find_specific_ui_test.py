from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/test/java/br/com/solotrainer/ui/VirtualConductionUiTest.kt'
lines=p.read_text(encoding='utf-8').splitlines()
for i,l in enumerate(lines):
 if 'action categories remain visible' in l:
  print(i+1,'\n'.join(lines[i:i+40]))
