from pathlib import Path
import subprocess,os,datetime,tarfile,hashlib
root=Path(__file__).resolve().parents[1]
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
args=[adb,'-s','TABLET_SERIAL']
stop=subprocess.run(args+['shell','am','force-stop','br.com.solotrainer'],capture_output=True,timeout=15)
assert stop.returncode==0,stop.stderr
backup=root/'artifacts/device-backups'/('tablet-before-0216-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.tar')
backup.parent.mkdir(exist_ok=True,parents=True)
with backup.open('xb') as dest:
    p=subprocess.run(args+['exec-out','run-as','br.com.solotrainer','tar','-cf','-','databases','files'],stdout=dest,stderr=subprocess.PIPE,timeout=95)
assert p.returncode==0,p.stderr.decode('utf-8','replace')
with tarfile.open(backup) as tar:
    names=tar.getnames()
    assert any('solo-trainer.db' in x for x in names),names
    assert any('datastore' in x for x in names),names
print('BACKUP',backup,'BYTES',backup.stat().st_size,'SHA256',hashlib.sha256(backup.read_bytes()).hexdigest(),'MEMBERS',len(names))
