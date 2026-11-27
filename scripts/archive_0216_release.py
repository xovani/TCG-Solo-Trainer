from pathlib import Path
import json,zipfile,hashlib,shutil,os,subprocess,xml.etree.ElementTree as ET
from datetime import datetime
root=Path(__file__).resolve().parents[1]
apk=root/'app/build/outputs/apk/debug/app-debug.apk'
test=root/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
old=root/'artifacts/releases/solo-trainer-0.20.15.apk'
assert apk.is_file() and test.is_file() and old.is_file()
latest=max(p.stat().st_mtime for p in (root/'app/src/main').rglob('*') if p.is_file())
assert apk.stat().st_mtime>=latest,'APK desatualizado'
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True)
assert "name='br.com.solotrainer'" in badge and "versionCode='47'" in badge and "versionName='0.20.16'" in badge
def signer(p):
 out=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(p)],text=True)
 return next(x for x in out.splitlines() if 'SHA-256 digest:' in x)
assert signer(apk)==signer(old)
suites=[ET.parse(x).getroot() for x in (root/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
totals={name:sum(int(s.get(name,'0')) for s in suites) for name in ('tests','failures','errors','skipped')}
assert totals['tests']>=585 and all(totals[name]==0 for name in ('failures','errors','skipped')),totals
check=next(x for x in suites if x.get('name','').endswith('VirtualConductionUiTest'))
assert int(check.get('tests',0))>=8
lint=ET.parse(root/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
assert not any(x.get('severity') in ('Error','Fatal') for x in lint)
with zipfile.ZipFile(apk) as new,zipfile.ZipFile(old) as prev:
 for member in prev.namelist():
  if member.startswith('assets/') or member.startswith('res/raw/'):
   assert member in new.namelist() and new.read(member)==prev.read(member),'Changed asset '+member
 lib=json.loads(new.read('assets/presets/deck-library.json'))
 refs=json.loads(new.read('assets/presets/deck-library-references.json'))
 img=json.loads(new.read('assets/card-images/index.json'))
 assert len(lib['decks'])==16 and len(refs)==226 and len(img)==226
backup=root/'artifacts/backups/before-action-unification-20261113-235250.zip'
assert hashlib.sha256(backup.read_bytes()).hexdigest()=='3dd3d794c09acf2e19e6718471332014bccbdd1f231f46850cf10c2ec756fe8a'
release=root/'artifacts/releases'
assets={}
for src,name in [(apk,'solo-trainer-0.20.16.apk'),(test,'solo-trainer-0.20.16-androidTest.apk')]:
 dst=release/name
 with src.open('rb') as f,dst.open('xb') as g:shutil.copyfileobj(f,g)
 assets[name]={'bytes':dst.stat().st_size,'sha256':hashlib.sha256(dst.read_bytes()).hexdigest().upper()}
report={'version':'0.20.16','versionCode':47,'roomSchema':3,'date':datetime.now().isoformat(),
 'tests':totals,'suites':len(suites),'lintErrors':0,'lintWarnings':sum(x.get('severity')=='Warning' for x in lint),
 'decks':16,'references':226,'portugueseArtworks':226,'allAssetsUnchanged':True,
 'signerSameAsVersion0215':True,'outputs':assets,
 'backupSource':str(backup),'instrumentationCompiled':True,'instrumentationExecuted':False,
 'installedOnDevice':False,'manualAcceptancePending':True}
(release/'solo-trainer-0.20.16-validation.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(report,ensure_ascii=False,indent=2))
