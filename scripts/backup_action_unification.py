from pathlib import Path
import zipfile,hashlib,datetime
root=Path(__file__).resolve().parents[1]
files=[
'app/src/main/java/br/com/solotrainer/ui/MatchScreen.kt',
'app/src/main/java/br/com/solotrainer/ui/DirectMatchActions.kt',
'app/src/main/java/br/com/solotrainer/ui/MatchWorkspace.kt',
'app/src/test/java/br/com/solotrainer/ui/VirtualConductionUiTest.kt',
'app/build.gradle.kts','PROGRESSO.md','CONTEXTO_PROJETO.md']
dest=root/'artifacts/backups'/('before-action-unification-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip')
with zipfile.ZipFile(dest,'x',zipfile.ZIP_DEFLATED) as z:
 for name in files:z.write(root/name,name)
print('BACKUP',dest,'SHA256',hashlib.sha256(dest.read_bytes()).hexdigest(),'BYTES',dest.stat().st_size)
