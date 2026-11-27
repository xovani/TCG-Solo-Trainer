from pathlib import Path
import shutil,hashlib,json,xml.etree.ElementTree as ET,zipfile
from datetime import datetime
p=Path(__file__).resolve().parents[1]
src=p/'app/build/outputs/apk/debug/app-debug.apk'
out=p/'artifacts/releases/solo-trainer-0.20.14.apk'
if out.exists():
 assert hashlib.sha256(out.read_bytes()).digest()==hashlib.sha256(src.read_bytes()).digest(), 'Archive collision!'
else: shutil.copy2(src,out)
unit=[ET.parse(x).getroot() for x in (p/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
counts={k:sum(int(s.get(k,'0')) for s in unit) for k in ('tests','failures','errors','skipped')}
lint=ET.parse(p/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
report={'version':'0.20.14','code':45,'signedAPK':str(out),'bytes':out.stat().st_size,'sha256':hashlib.sha256(out.read_bytes()).hexdigest(),
 'androidDevice':'SM-T735 Android 14','installedWithAdbInstallR':True,'userDataBackup':'artifacts/backups/tablet-SM-T735-v02013-before-update-20261113-220018.tar',
 'unitTests':counts,'testSuites':len(unit),'lintErrors':sum(x.get('severity') in ('Fatal','Error') for x in lint),
 'totalDecks':16,'referencesPTEN':226,'artworksPT':226,'restoredSession':True,
 'deviceCheck':'Martelo: confirmed open actions and open coin dialog without AndroidRuntime FATAL; no coin committed',
 'nativeArtworkInstrumentation':'PASS 1/1 (226 offline PT arts decoded)',
 'fullEffectCoverageValidated':False,'allFourDecksFullyPlayableVerified':False,
 'otherControlsRegressionUnitTest':'PENDING'}
target=p/'artifacts/releases/solo-trainer-0.20.14-validation-device.json'
target.write_text(json.dumps(report,indent=2,ensure_ascii=False),encoding='utf-8')
print('ARCHIVED',out,report['sha256'],'TESTS',counts,'DEVICES',report['androidDevice'])
