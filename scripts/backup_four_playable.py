from pathlib import Path
import datetime,zipfile,hashlib
root=Path(__file__).resolve().parents[1]
files=['app/src/main/assets/presets/deck-library.json','app/src/main/java/br/com/solotrainer/domain/FourDeckEffects.kt','app/src/main/java/br/com/solotrainer/domain/DeckEffects.kt','app/src/main/java/br/com/solotrainer/domain/SelectedRulesEngine.kt','app/src/main/java/br/com/solotrainer/domain/RulesCoverage.kt','app/src/main/java/br/com/solotrainer/domain/TwoNewDeckCatalog.kt','app/src/main/java/br/com/solotrainer/domain/RemainingDeckCatalog.kt','app/src/main/java/br/com/solotrainer/domain/RulesSupport.kt','app/build.gradle.kts','PROGRESSO.md','CONTEXTO_PROJETO.md']
p=root/'artifacts/backups'/('before-four-decks-playable-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip')
with zipfile.ZipFile(p,'x',zipfile.ZIP_DEFLATED) as z:
 for f in files:z.write(root/f,f)
print(p,hashlib.sha256(p.read_bytes()).hexdigest())
