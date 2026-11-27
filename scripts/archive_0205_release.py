"""Confere entrega visual 0.20.5 e preserva APKs anteriores."""
from pathlib import Path
import hashlib,json,os,subprocess,zipfile,shutil,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def main():
 apk=ROOT/'app/build/outputs/apk/debug/app-debug.apk';test=ROOT/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
 assert apk.stat().st_mtime>=max(p.stat().st_mtime for p in (ROOT/'app/src/main').rglob('*') if p.is_file())
 rs=[ET.parse(p).getroot() for p in (ROOT/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
 tests={k:sum(int(r.get(k,'0')) for r in rs) for k in ['tests','failures','errors','skipped']}
 assert tests['tests']>=537 and all(tests[k]==0 for k in ['failures','errors','skipped']),tests
 assert any(r.get('name')=='br.com.solotrainer.ui.SetupChoicesUiTest' and int(r.get('tests'))==5 for r in rs)
 lint=ET.parse(ROOT/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
 assert not any(i.get('severity') in ['Error','Fatal'] for i in lint)
 sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
 badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],encoding='utf-8')
 assert "versionName='0.20.5'" in badge and "versionCode='36'" in badge
 cert=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
 signer='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc';assert signer in cert.lower()
 old=ROOT/'artifacts/releases/solo-trainer-0.20.4.apk'
 assert sha(old)=='07F4E79C99E42085D4BB9BB0350CF963B288155EED45C6211CF919E443584F2A'
 with zipfile.ZipFile(apk) as z,zipfile.ZipFile(old) as previous:
  assets={p for p in z.namelist() if p.startswith('assets/')}
  assert assets=={p for p in previous.namelist() if p.startswith('assets/')}
  assert all(z.read(p)==previous.read(p) for p in assets if p!='assets/presets/deck-library.json'),'Asset anterior alterado'
  previousManifest=json.loads(previous.read('assets/presets/deck-library.json'))
  currentManifest=json.loads(z.read('assets/presets/deck-library.json'))
  assert [d['id'] for d in previousManifest['decks']]==[d['id'] for d in currentManifest['decks']]
  for oldDeck,newDeck in zip(previousManifest['decks'],currentManifest['decks']):
   expected=dict(oldDeck)
   if oldDeck['id']=='preset-dragapult-dudunsparce-v1':expected['marker']='preset:dragapult-dudunsparce-0205-restore-v2'
   assert expected==newDeck
  m=json.loads(z.read('assets/presets/deck-library.json'));refs=json.loads(z.read('assets/'+m['references']))
  assert len(m['decks'])==12 and len(refs)==192
  assert len(json.loads(z.read('assets/card-images/index.json')))==192
 backup=ROOT/'artifacts/backups/before-0205-setup-20261111-190416.zip'
 assert sha(backup)=='27AE46099B2FDD5463BAB8BC6EFF6BEDAC3A43124A2582898D9ECF061F263344'
 protected=[]
 with zipfile.ZipFile(backup) as b:
  assert b.testzip() is None
  for name in b.namelist():
   if name.startswith(('app/src/main/java/br/com/solotrainer/domain/','app/src/main/java/br/com/solotrainer/data/','app/schemas/')) or name=='.android/debug.keystore':
    assert b.read(name)==(ROOT/name).read_bytes(),name
    protected.append(name)
 device=json.loads((ROOT/'artifacts/audits/0205-tablet-preservation.json').read_text(encoding='utf-8'))
 outputs={}
 for src,name in [(apk,'solo-trainer-0.20.5.apk'),(test,'solo-trainer-0.20.5-androidTest.apk')]:
  dest=ROOT/'artifacts/releases'/name
  with src.open('rb') as incoming,dest.open('xb') as outgoing:shutil.copyfileobj(incoming,outgoing)
  outputs[name]=dict(sha256=sha(dest),bytes=dest.stat().st_size)
 report=dict(versionName='0.20.5',versionCode=36,room=3,tests=tests,suites=len(rs),lintErrors=0,
  lintWarnings=sum(i.get('severity')=='Warning' for i in lint),decks=12,references=192,portugueseImages=192,
  onlyRequestedDeckInstallMarkerChanged=True,engineBotDataAndSchemasUnchanged=protected,signerSHA256=signer,
  outputs=outputs,physicalValidation=device,backupSHA256=sha(backup),previousAPK_SHA256=sha(old))
 dest=ROOT/'artifacts/releases/solo-trainer-0.20.5-validation.json'
 with dest.open('x',encoding='utf-8') as f:json.dump(report,f,ensure_ascii=False,indent=2)
 print(json.dumps({k:v for k,v in report.items() if k not in ['engineBotDataAndSchemasUnchanged','physicalValidation']},ensure_ascii=False,indent=2))
if __name__=='__main__':main()
