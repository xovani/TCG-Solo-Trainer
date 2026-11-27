from pathlib import Path
import datetime,json
r=Path(__file__).resolve().parents[1]
for f in ['app/src/main/assets/presets/deck-library.json','app/src/main/java/br/com/solotrainer/domain/FourDeckEffects.kt','app/src/main/java/br/com/solotrainer/domain/KotlinStrategicBot.kt','app/src/main/java/br/com/solotrainer/domain/SelectedRulesEngine.kt','app/build.gradle.kts']:
 p=r/f
 print(f,datetime.datetime.fromtimestamp(p.stat().st_mtime).isoformat(),p.stat().st_size)
print('MANIFEST FLAGS',[(x['id'],x.get('pendingEffects')) for x in json.loads((r/'app/src/main/assets/presets/deck-library.json').read_text(encoding='utf-8'))['decks'] if 'basic-box' in x['id'] or 'mega-rayquaza' in x['id'] or 'dhelmise' in x['id'] or 'slowking' in x['id']])
