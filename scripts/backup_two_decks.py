from pathlib import Path
import zipfile,hashlib,datetime
root=Path(__file__).resolve().parents[1]
files=['app/src/main/assets/presets/deck-library.json','app/src/main/assets/presets/deck-library-references.json','app/src/main/assets/card-images/index.json','app/src/main/java/br/com/solotrainer/domain/CardCatalog.kt','app/src/main/java/br/com/solotrainer/domain/DeckEffects.kt','app/src/main/java/br/com/solotrainer/domain/RulesSupport.kt','app/build.gradle.kts','PROGRESSO.md','CONTEXTO_PROJETO.md']
d=root/'artifacts/backups'/('before-two-decks-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip')
with zipfile.ZipFile(d,'x',zipfile.ZIP_DEFLATED) as z:
 for p in files:z.write(root/p,p)
print(d,hashlib.sha256(d.read_bytes()).hexdigest(),d.stat().st_size)
