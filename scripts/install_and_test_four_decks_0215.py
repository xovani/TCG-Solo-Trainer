from pathlib import Path
import subprocess,os,datetime,tarfile,hashlib
root=Path(__file__).resolve().parents[1]
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
pre=[adb,'-s','DEVICE_SERIAL']
def call(*args):
 x=subprocess.run(pre+list(args),capture_output=True,timeout=70)
 assert x.returncode==0,(args,x.stderr.decode('utf-8','replace')[:500])
 return x.stdout
call('shell','am','force-stop','br.com.solotrainer')
p=root/'artifacts/device-backups'/('tablet-before-0215-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.tar')
p.parent.mkdir(parents=True,exist_ok=True)
with p.open('xb') as f:
 proc=subprocess.run(pre+['exec-out','run-as','br.com.solotrainer','tar','-cf','-','databases','files'],stdout=f,stderr=subprocess.PIPE,timeout=90)
 assert proc.returncode==0,proc.stderr.decode('utf-8','replace')
with tarfile.open(p) as arc:
 members=arc.getnames()
 assert any('solo-trainer.db' in n for n in members)
 assert any('datastore' in n for n in members)
print('BACKUP VERIFIED',str(p),'BYTES',p.stat().st_size,'SHA256',hashlib.sha256(p.read_bytes()).hexdigest())
apk=root/'artifacts/releases/solo-trainer-0.20.15.apk'
install=subprocess.run(pre+['install','-r',str(apk)],capture_output=True,encoding='utf-8',errors='replace',timeout=180)
print('INSTALL',install.returncode,install.stdout.strip(),install.stderr.strip())
assert install.returncode==0 and 'Success' in install.stdout
dump=call('shell','dumpsys','package','br.com.solotrainer').decode('utf-8','replace')
assert 'versionCode=46' in dump and 'versionName=0.20.15' in dump
print('VERSION CONFIRMED 0.20.15 CODE 46')
test=root/'artifacts/releases/solo-trainer-0.20.15-androidTest.apk'
installed=subprocess.run(pre+['install','-r',str(test)],capture_output=True,encoding='utf-8',errors='replace',timeout=180)
print('ANDROID TEST APK',installed.returncode,installed.stdout.strip(),installed.stderr.strip())
assert installed.returncode==0 and 'Success' in installed.stdout
instr=subprocess.run(pre+['shell','am','instrument','-w','-e','class','br.com.solotrainer.FourDeckReadinessDeviceTest','br.com.solotrainer.test/androidx.test.runner.AndroidJUnitRunner'],capture_output=True,encoding='utf-8',errors='replace',timeout=240)
report=root/'artifacts/audits/tablet-0215-four-deck-instrumentation.txt'
report.write_text(instr.stdout+'\n'+instr.stderr,encoding='utf-8')
print('INSTRUMENT EXIT',instr.returncode,'TAIL',instr.stdout[-2500:])
assert instr.returncode==0 and 'OK (1 test)' in instr.stdout
print('DEVICE VALIDATED',report)
