from pathlib import Path
import hashlib,zipfile,datetime,shutil
root=Path(__file__).resolve().parents[1]
files={"Som Vitória.mp3":"som_vitoria.mp3","Som Derrota.mp3":"som_derrota.mp3"}
for src,name in files.items():
 p=root/src
 assert p.is_file() and p.stat().st_size>1024,src
 with p.open('rb') as f: h=f.read(4)
 assert h[:3]==b'ID3' or h[:2] in [bytes([255,251]),bytes([255,243]),bytes([255,242])],(src,h)
 print(src,p.stat().st_size,hashlib.sha256(p.read_bytes()).hexdigest())
paths=['app/src/main/java/br/com/solotrainer/ui/SoloTrainerApp.kt','app/src/main/java/br/com/solotrainer/ui/MatchBackgroundMusic.kt','app/build.gradle.kts','PROGRESSO.md','CONTEXTO_PROJETO.md']
backup=root/'artifacts/backups'/('before-outcome-audio-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip')
with zipfile.ZipFile(backup,'x',zipfile.ZIP_DEFLATED) as z:
 for name in paths:z.write(root/name,name)
print('BACKUP',backup,hashlib.sha256(backup.read_bytes()).hexdigest())
target=root/'app/src/main/res/raw'
target.mkdir(exist_ok=True,parents=True)
for source,dest in files.items():
 dst=target/dest
 assert not dst.exists(),f'Resource already exists: {dst}'
 shutil.copy2(root/source,dst)
 assert hashlib.sha256(dst.read_bytes()).digest()==hashlib.sha256((root/source).read_bytes()).digest()
 print('EMBED',dst)
