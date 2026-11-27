from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/domain'
for f in p.glob('*.kt'):
 t=f.read_text(encoding='utf-8').splitlines()
 for i,line in enumerate(t):
  if 'data class BotDecisionRequest' in line or 'data class BotStrategyConfig' in line:
   print(f.name, i+1, '\n'.join(t[i:i+28]).encode('ascii','xmlcharrefreplace').decode('ascii'))
