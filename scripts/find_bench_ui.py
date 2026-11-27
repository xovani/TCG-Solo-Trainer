from pathlib import Path
files=['app/src/main/java/br/com/solotrainer/ui/CompactBattleTable.kt','app/src/main/java/br/com/solotrainer/ui/PhysicalTablePanel.kt']
for item in files:
 p=Path(__file__).resolve().parents[1]/item
 for i,l in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if '0 until 5' in l or 'size < 5' in l or 'bench.size' in l or 'take(5)' in l or '5 -' in l:
   print(item,i,l.strip()[:280])
