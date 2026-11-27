from pathlib import Path
from datetime import datetime
import zipfile,hashlib
root=Path(__file__).resolve().parents[1]
prefix=["app/src/main/java/br/com/solotrainer/ui","app/build.gradle.kts","app/src/test/java/br/com/solotrainer/ui","PROGRESSO.md","CONTEXTO_PROJETO.md"]
dest=root/"artifacts/backups"/("before-table-first-"+datetime.now().strftime("%Y%m%d-%H%M%S")+".zip")
with zipfile.ZipFile(dest,"x",zipfile.ZIP_DEFLATED) as z:
 for n in prefix:
  path=root/n
  if path.is_dir():
   for f in path.rglob("*"):
    if f.is_file():z.write(f,f.relative_to(root).as_posix())
  elif path.is_file():z.write(path,path.relative_to(root).as_posix())
print(dest,hashlib.sha256(dest.read_bytes()).hexdigest(),dest.stat().st_size)
