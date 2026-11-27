from pathlib import Path
r=Path(__file__).resolve().parents[1]
for p in (r/'app/src/main/java/br/com/solotrainer/domain').glob('*.kt'):
 for i,line in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if any(x in line for x in ['object RulesCoverage','fun implemented(', 'fun cardReady(', 'fun validCard(']):
   print(p.name,i,line)
