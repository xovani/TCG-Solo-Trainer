from pathlib import Path
from datetime import datetime
import zipfile,hashlib
r=Path(__file__).resolve().parents[1]
names=['app/src/main/java/br/com/solotrainer/ui/DirectMatchActions.kt','app/src/main/java/br/com/solotrainer/ui/MatchScreen.kt','app/src/main/java/br/com/solotrainer/ui/TrainerViewModel.kt','app/build.gradle.kts','PROGRESSO.md','CONTEXTO_PROJETO.md']
out=r/'artifacts/backups'/('before-grouped-actions-'+datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip')
with zipfile.ZipFile(out,'x',zipfile.ZIP_DEFLATED) as z:
 for n in names:z.write(r/n,n)
print(out,hashlib.sha256(out.read_bytes()).hexdigest())
