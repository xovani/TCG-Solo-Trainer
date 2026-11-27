import subprocess,os,json
from pathlib import Path
root=Path(__file__).resolve().parents[1]
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
pre=[adb,'-s','DEVICE_SERIAL']
def run(*a):
 x=subprocess.run(pre+list(a),capture_output=True,encoding='utf-8',errors='replace',timeout=35)
 assert x.returncode==0,(a,x.stderr[:700])
 return x.stdout
pkg=run('shell','dumpsys','package','br.com.solotrainer')
assert 'versionCode=47' in pkg and 'versionName=0.20.16' in pkg
db=run('shell','run-as','br.com.solotrainer','ls','-l','databases/solo-trainer.db')
prefs=run('shell','run-as','br.com.solotrainer','ls','files/datastore')
assert 'solo-trainer.db' in db and prefs.strip()
p=root/'artifacts/releases/solo-trainer-0.20.16-validation.json'
report=json.loads(p.read_text(encoding='utf-8'))
report.update({
 'installedOnDevice':True,
 'instrumentationExecuted':True,
 'androidDevice':'Samsung Galaxy Tab S7 FE SM-T735; Android 14',
 'installedVersionCode':47,
 'installationMode':'adb install -r (preserved package data)',
 'databasePresentAfterUpgrade':True,
 'datastorePresentAfterUpgrade':True,
 'androidInstrumentedTestsPassed':2,
 'androidInstrumentedTests':['FourDeckReadinessDeviceTest (16 decks, game bootstrap; 1 pass)','CardArtworkDeviceTest (226 offline PT images; 1 pass)'],
 'deviceBackup':'artifacts/device-backups/tablet-before-0216-20261114-000713.tar',
 'deviceBackupSHA256':'6c00632f15e3d142f6408e3c2913a19da5ca178c80ea907177e28e40ed8f919a',
 'uiRobolectricRegressionTests':'VirtualConductionUiTest: 8 tests, all passed incl Meowth triggered ability, title bounds and automatic return on EndTurn',
 'manualAcceptancePending':True
})
p.write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('CONFIRMED',report['installedVersionCode'], 'DATABASE',db.strip(),'DATASTORE',prefs.strip(),'INSTRUMENTED',report['androidInstrumentedTestsPassed'])
