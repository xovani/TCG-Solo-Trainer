"""Archive signed v0.20.11 after tests, lint and immutable asset comparison."""
from pathlib import Path
from datetime import datetime
import hashlib,json,zipfile,shutil,os,subprocess,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def main():
 apk=root/'app/build/outputs/apk/debug/app-debug.apk'
 testsapk=root/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
 assert apk.is_file() and testsapk.is_file()
 latest=max(p.stat().st_mtime for p in (root/'app/src/main').rglob('*') if p.is_file())
 assert apk.stat().st_mtime>=latest, "APK older than Kotlin sources"
 reports=list((root/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml'))
 suites=[ET.parse(f).getroot() for f in reports]
 total={k:sum(int(x.get(k,'0')) for x in suites) for k in ('tests','failures','errors','skipped')}
 assert total['tests']>=555 and all(total[k]==0 for k in ('failures','errors','skipped')),total
 lint=ET.parse(root/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
 assert not any(x.get('severity') in ('Error','Fatal') for x in lint)
 sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
 badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True)
 assert "versionCode='42'" in badge and "versionName='0.20.11'" in badge
 assert "name='br.com.solotrainer'" in badge
 signer='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
 cert=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
 assert signer in cert.lower()
 previous=root/'artifacts/releases/solo-trainer-0.20.10.apk'
 with zipfile.ZipFile(apk) as current,zipfile.ZipFile(previous) as old:
  files={n for n in current.namelist() if n.startswith('assets/') or n.startswith('res/raw/') }
  historical={n for n in old.namelist() if n.startswith('assets/') or n.startswith('res/raw/') }
  assert files==historical
  assert all(current.read(n)==old.read(n) for n in files)
  library=json.loads(current.read('assets/presets/deck-library.json'))
  assert len(library['decks'])==12
  assert len(json.loads(current.read('assets/'+library['references'])))==192
  assert len(json.loads(current.read('assets/card-images/index.json')))==192
 backup=root/'artifacts/backups/before-grouped-actions-20261113-195235.zip'
 assert sha(backup)=='3324A8456F03E07054E35E4AB94A1FC3C897A97A86D525752E937E71224C9768'
 saved={}
 out=root/'artifacts/releases'
 for src,name in [(apk,'solo-trainer-0.20.11.apk'),(testsapk,'solo-trainer-0.20.11-androidTest.apk')]:
  dst=out/name
  with src.open('rb') as a,dst.open('xb') as b:shutil.copyfileobj(a,b)
  saved[name]={'bytes':dst.stat().st_size,'sha256':sha(dst)}
 report={'version':'0.20.11','code':42,'roomSchema':3,'date':datetime.now().isoformat(),
 'tests':total,'suites':len(suites),'lintErrors':0,
 'lintWarnings':sum(x.get('severity')=='Warning' for x in lint),
 'decks':12,'references':192,'portugueseImages':192,
 'allPreviousResourcesIdentical':True,'signerSHA256':signer,'outputs':saved,
 'backupSHA256':sha(backup),'instrumentationCompiled':True,
 'instrumentationExecuted':False,'installedOnDevice':False,'manualAcceptancePending':True}
 with (out/'solo-trainer-0.20.11-validation.json').open('x',encoding='utf-8') as f:json.dump(report,f,indent=2,ensure_ascii=False)
 print(json.dumps(report,indent=2,ensure_ascii=False))
if __name__=='__main__':main()
