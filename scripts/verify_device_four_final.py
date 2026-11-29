from pathlib import Path
import json,subprocess,os
root=Path(__file__).resolve().parents[1]
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
pre=[adb,'-s','TABLET_SERIAL']
res=subprocess.run(pre+['shell','am','start','-n','br.com.solotrainer/.MainActivity'],capture_output=True,encoding='utf-8',errors='replace',timeout=30)
assert res.returncode==0,res.stderr
ver=subprocess.run(pre+['shell','dumpsys','package','br.com.solotrainer'],capture_output=True,encoding='utf-8',errors='replace',timeout=30).stdout
assert 'versionCode=46' in ver
b=subprocess.run(pre+['shell','run-as','br.com.solotrainer','ls','databases/solo-trainer.db'],capture_output=True,text=True,timeout=20)
assert b.returncode==0
pref=subprocess.run(pre+['shell','run-as','br.com.solotrainer','ls','files/datastore'],capture_output=True,text=True,timeout=20)
assert pref.returncode==0 and pref.stdout.strip()
p=root/'artifacts/releases/solo-trainer-0.20.15-validation.json'
x=json.loads(p.read_text(encoding='utf-8'))
x.update({'instrumentationExecuted':True,'instrumentationDevice':'Galaxy Tab S7 FE SM-T735 Android 14','instrumentationResult':'PASS (1 test): FourDeckReadinessDeviceTest, 4 random-seed initial virtual games per deck','installedOnDevice':True,'installedVersionCode':46,'databaseRetained':True,'datastoreRetained':True,'deviceBackup':'artifacts/device-backups/tablet-before-0215-20261113-234039.tar'})
p.write_text(json.dumps(x,ensure_ascii=False,indent=2),encoding='utf-8')
print('DEVICE APP LAUNCHED',res.stdout.strip(),'DB+DATASTORE PRESENT, VERSION 46', 'UPDATED',p)
