from pathlib import Path
from datetime import datetime
import zipfile,hashlib
r=Path(__file__).resolve().parents[1]
include=['app/src/main/java/br/com/solotrainer/domain','app/src/test/java/br/com/solotrainer/domain','app/src/main/assets/presets','app/build.gradle.kts','CONTEXTO_PROJETO.md','PROGRESSO.md']
dest=r/'artifacts/backups'/('before-full-native-effects-'+datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip')
with zipfile.ZipFile(dest,'x',zipfile.ZIP_DEFLATED) as z:
 for entry in include:
  path=r/entry
  if path.is_file():z.write(path,entry)
  else:
   for p in path.rglob('*'):
    if p.is_file():z.write(p,p.relative_to(r))
print('BACKUP',dest,'bytes',dest.stat().st_size,'SHA256',hashlib.sha256(dest.read_bytes()).hexdigest())
