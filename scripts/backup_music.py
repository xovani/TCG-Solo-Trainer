from pathlib import Path
import zipfile,hashlib,datetime
p=Path(__file__).resolve().parents[1]
mp3=p/'Pokémon TCG Trainer Music.mp3'
assert mp3.is_file() and mp3.stat().st_size>1024
with mp3.open('rb') as f: head=f.read(12)
assert head[:3]==b'ID3' or head[:2] in (b'\xff\xfb',b'\xff\xf3',b'\xff\xf2'),head
keys=['app/src/main/java/br/com/solotrainer/ui/SoloTrainerApp.kt','app/src/main/java/br/com/solotrainer/data/PreferencesRepository.kt','app/src/main/java/br/com/solotrainer/ui/TrainerViewModel.kt','app/build.gradle.kts','PROGRESSO.md','CONTEXTO_PROJETO.md']
dest=p/'artifacts/backups'/('before-music-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip')
with zipfile.ZipFile(dest,'x',zipfile.ZIP_DEFLATED) as z:
 for f in keys:z.write(p/f,f)
print('MP3',mp3.stat().st_size,'SHA256',hashlib.sha256(mp3.read_bytes()).hexdigest())
print('BACKUP',dest,'SHA256',hashlib.sha256(dest.read_bytes()).hexdigest())
