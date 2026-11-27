from pathlib import Path
from datetime import datetime
import hashlib,zipfile
r=Path(__file__).resolve().parents[1]
names=['app/src/main/assets/presets/deck-library.json','app/src/main/assets/presets/deck-library-references.json','app/src/main/assets/card-images/index.json','app/src/main/java/br/com/solotrainer/domain/CardCatalog.kt','app/src/main/java/br/com/solotrainer/domain/TwoNewDeckCatalog.kt','app/src/main/java/br/com/solotrainer/domain/RulesSupport.kt','app/src/main/java/br/com/solotrainer/domain/DeckEffects.kt','app/src/main/java/br/com/solotrainer/domain/SelectedRulesEngine.kt','app/src/main/java/br/com/solotrainer/domain/RulesCoverage.kt','app/build.gradle.kts','PROGRESSO.md','CONTEXTO_PROJETO.md']
out=r/'artifacts/backups'/('before-full-four-decks-'+datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip')
with zipfile.ZipFile(out,'x',zipfile.ZIP_DEFLATED) as archive:
 for n in names:archive.write(r/n,n)
print(out,hashlib.sha256(out.read_bytes()).hexdigest())
