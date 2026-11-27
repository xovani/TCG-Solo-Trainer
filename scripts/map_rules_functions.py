from pathlib import Path
root=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for file in ['DeckEffects.kt','SelectedRulesEngine.kt','RulesSupport.kt','NovemberEffects.kt','Models.kt','VirtualBot.kt','DeckLibrary.kt','CardCatalog.kt','TwoNewDeckCatalog.kt']:
 p=root/file
 lines=p.read_text(encoding='utf-8').splitlines()
 print('##',file,len(lines))
 for i,line in enumerate(lines,1):
  if ('fun ' in line or 'when (' in line or 'data class' in line or 'object ' in line or 'is GameAction.' in line) and not line.lstrip().startswith('//'):
   print(f'{i}: {line[:220]}')
