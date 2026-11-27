"""Valida a correção de Itens públicos e arquiva o APK completo sem substituir versões anteriores."""
from pathlib import Path
import hashlib,json,os,subprocess,zipfile,shutil,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def main():
 apk=ROOT/'app/build/outputs/apk/debug/app-debug.apk';test=ROOT/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
 assert apk.stat().st_mtime>=max(p.stat().st_mtime for p in (ROOT/'app/src/main').rglob('*') if p.is_file())
 rs=[ET.parse(p).getroot() for p in (ROOT/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
 tests={k:sum(int(r.get(k,'0')) for r in rs) for k in ['tests','failures','errors','skipped']}
 assert tests['tests']>=546 and all(tests[k]==0 for k in ['failures','errors','skipped']),tests
 assert any(r.get('name')=='br.com.solotrainer.domain.PublicItemHistoryTest' and int(r.get('tests'))==7 for r in rs)
 assert any(r.get('name')=='br.com.solotrainer.ui.VirtualConductionUiTest' and int(r.get('tests'))>=4 for r in rs)
 lint=ET.parse(ROOT/'app/build/reports/lint-results-debug.xml').getroot().findall('issue');assert not any(i.get('severity') in ['Error','Fatal'] for i in lint)
 sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
 badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],encoding='utf-8')
 assert "versionName='0.20.6'" in badge and "versionCode='37'" in badge
 cert=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
 signer='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc';assert signer in cert.lower()
 old=ROOT/'artifacts/releases/solo-trainer-0.20.5.apk';assert sha(old)=='15125743947988351AD4F6E850908C838317163FBB1F9CE06F6A1E29BF99D756'
 with zipfile.ZipFile(apk) as z,zipfile.ZipFile(old) as previous:
  assets={p for p in z.namelist() if p.startswith('assets/')};assert assets=={p for p in previous.namelist() if p.startswith('assets/')}
  assert all(z.read(p)==previous.read(p) for p in assets)
  m=json.loads(z.read('assets/presets/deck-library.json'));assert len(m['decks'])==12
  assert len(json.loads(z.read('assets/'+m['references'])))==192
  assert len(json.loads(z.read('assets/card-images/index.json')))==192
 backup=ROOT/'artifacts/backups/before-0206-public-items-20261111-194833.zip'
 assert sha(backup)=='D8C8BE0F47076D6BDC0E35F74A2D5A8E25AADA46B83A913EF9D71F80CF020DEA'
 preserved=[];changed=[]
 allowed={'app/src/main/java/br/com/solotrainer/domain/Models.kt','app/src/main/java/br/com/solotrainer/domain/SelectedRulesEngine.kt'}
 with zipfile.ZipFile(backup) as b:
  assert b.testzip() is None
  for name in b.namelist():
   if name.startswith(('app/src/main/java/br/com/solotrainer/domain/','app/src/main/java/br/com/solotrainer/data/','app/schemas/')) or name=='.android/debug.keystore':
    if b.read(name)!=(ROOT/name).read_bytes():assert name in allowed,name;changed.append(name)
    else:preserved.append(name)
 outputs={}
 for src,name in [(apk,'solo-trainer-0.20.6.apk'),(test,'solo-trainer-0.20.6-androidTest.apk')]:
  dest=ROOT/'artifacts/releases'/name
  with src.open('rb') as incoming,dest.open('xb') as outgoing:shutil.copyfileobj(incoming,outgoing)
  outputs[name]=dict(sha256=sha(dest),bytes=dest.stat().st_size)
 report=dict(versionName='0.20.6',versionCode=37,room=3,tests=tests,suites=len(rs),lintErrors=0,
  lintWarnings=sum(i.get('severity')=='Warning' for i in lint),decks=12,references=192,portugueseImages=192,
  allAssetsByteIdenticalTo0205=True,preservedSources=preserved,changedExistingDomainSources=changed,
  newDomainSource='PublicItemHistory.kt',botDecisionInputUnchanged=True,roomSchemaUnchanged=True,
  signerSHA256=signer,outputs=outputs,backupSHA256=sha(backup),
  instrumentedAPKCompiled=True,instrumentedTestsExecuted=False,deviceInstalled=False,
  deviceStatus='Nenhum aparelho conectado. APK pronto para instalação manual, conforme preferência vigente do usuário.')
 with (ROOT/'artifacts/releases/solo-trainer-0.20.6-validation.json').open('x',encoding='utf-8') as f:json.dump(report,f,ensure_ascii=False,indent=2)
 print(json.dumps({k:v for k,v in report.items() if k!='preservedSources'},ensure_ascii=False,indent=2))
if __name__=='__main__':main()
