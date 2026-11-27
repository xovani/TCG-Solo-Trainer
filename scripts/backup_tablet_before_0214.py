from pathlib import Path
import subprocess,os,datetime,hashlib,tarfile
root=Path(__file__).resolve().parents[1]
adb=Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe'
args=[str(adb),'-s','DEVICE_SERIAL']
subprocess.run(args+['shell','am','force-stop','br.com.solotrainer'],check=True,timeout=15)
p=root/'artifacts/backups'/('tablet-SM-T735-v02013-before-update-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.tar')
with p.open('xb') as f:
 process=subprocess.run(args+['exec-out','run-as','br.com.solotrainer','tar','-cf','-','databases','files'],stdout=f,stderr=subprocess.PIPE,timeout=60)
assert process.returncode==0,process.stderr.decode(errors='replace')
with tarfile.open(p,'r') as arc:
 names=arc.getnames()
 assert any('solo-trainer.db' in n for n in names),names
 assert any('datastore' in n for n in names),names
print('BACKUP',p,'BYTES',p.stat().st_size,'SHA256',hashlib.sha256(p.read_bytes()).hexdigest(),'FILES',len(names))
