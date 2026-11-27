from pathlib import Path
from datetime import datetime
import zipfile,hashlib
root=Path(__file__).resolve().parents[1]
files=['app/src/main/java/br/com/solotrainer/ui/SearchableChoice.kt','app/src/main/java/br/com/solotrainer/ui/MatchScreen.kt','app/src/main/java/br/com/solotrainer/ui/MatchWorkspace.kt','app/build.gradle.kts','PROGRESSO.md','CONTEXTO_PROJETO.md']
name='before-actions-direct-'+datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip'
dest=root/'artifacts/backups'/name
with zipfile.ZipFile(dest,'x',zipfile.ZIP_DEFLATED) as z:
 for file in files:z.write(root/file,file)
print(dest,hashlib.sha256(dest.read_bytes()).hexdigest())
