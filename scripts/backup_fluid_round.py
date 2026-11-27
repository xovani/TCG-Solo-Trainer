from pathlib import Path
import zipfile,datetime,hashlib
p=Path(__file__).resolve().parents[1]
names=["domain/TrainingSession.kt","ui/TrainerViewModel.kt","ui/BotConductionControls.kt","ui/SearchableChoice.kt"]
src=p/"app/src/main/java/br/com/solotrainer"
out=p/"artifacts/backups"/("before-fluid-round-"+datetime.datetime.now().strftime("%Y%m%d-%H%M%S")+".zip")
with zipfile.ZipFile(out,"x",zipfile.ZIP_DEFLATED) as z:
 for name in names:z.write(src/name,name)
print(out,hashlib.sha256(out.read_bytes()).hexdigest())
