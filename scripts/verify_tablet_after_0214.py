import subprocess,os,json
from pathlib import Path
r=Path(__file__).resolve().parents[1]
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
pre=[adb,'-s','DEVICE_SERIAL']
def cmd(*args):
 x=subprocess.run(pre+list(args),capture_output=True,encoding='utf-8',errors='replace',timeout=30)
 assert x.returncode==0,(args,x.stdout,x.stderr)
 return x.stdout
cmd('shell','am','start','-n','br.com.solotrainer/.MainActivity')
pkg=cmd('shell','dumpsys','package','br.com.solotrainer')
assert 'versionCode=45' in pkg and 'versionName=0.20.14' in pkg
db=cmd('shell','run-as','br.com.solotrainer','ls','-l','databases/solo-trainer.db')
prefs=cmd('shell','run-as','br.com.solotrainer','ls','files/datastore')
assert 'solo-trainer.db' in db and prefs.strip()
print('AFTER INSTALL VERSION 45 DB',db.strip()[:400],'DATASTORE',prefs.strip()[:400],flush=True)
manifest=r/'artifacts/releases/solo-trainer-0.20.14-validation-device.json'
data=json.loads(manifest.read_text(encoding='utf-8'))
data['otherControlsRegressionUnitTest']='PASSED: VirtualConductionUiTest; opens other controls, returns to quick actions, verifies same state'
data['installedDataDatabasePresent']=True
data['installedDatastorePresent']=True
data['androidArtworkInstrumentation']='PASSED: 1/1 test, 226 PT images decoded'
data['coinModalNavigationNoCrash']=True
data['realCoinResolutionCommitted']=False
data['realOtherControlsOpenedOnTablet']=False
manifest.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf-8')
print('UPDATED',manifest,flush=True)
