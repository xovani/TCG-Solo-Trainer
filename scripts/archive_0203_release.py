"""Valida e arquiva a entrega completa sem sobrescrever versões anteriores."""
from pathlib import Path
import hashlib,json,os,shutil,subprocess,xml.etree.ElementTree as ET,zipfile,re
ROOT=Path(__file__).resolve().parents[1]
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def main():
 apk=ROOT/'app/build/outputs/apk/debug/app-debug.apk'
 test_apk=ROOT/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
 assert apk.stat().st_mtime>=max(p.stat().st_mtime for p in (ROOT/'app/src/main').rglob('*') if p.is_file()),'APK anterior à última alteração'
 suites=[ET.parse(p).getroot() for p in (ROOT/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
 tests={k:sum(int(s.get(k,'0')) for s in suites) for k in ['tests','failures','errors','skipped']}
 assert tests['tests']>=527 and all(tests[k]==0 for k in ['failures','errors','skipped']),tests
 assert any(s.get('name')=='br.com.solotrainer.domain.NovemberRulesTest' and int(s.get('tests'))>=33 for s in suites)
 for name in ['NovemberRulesTest','CardArtworkRepositoryTest']:
  xml=next((ROOT/'app/build/test-results/testDebugUnitTest').glob(f'*{name}.xml'))
  src=next((ROOT/'app/src/test').rglob(f'{name}.kt'))
  assert xml.stat().st_mtime>=src.stat().st_mtime,'Relatório de testes desatualizado'
 issues=ET.parse(ROOT/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
 assert not any(x.get('severity') in ['Error','Fatal'] for x in issues)
 sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
 badging=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],encoding='utf-8')
 assert "versionName='0.20.3'" in badging and "versionCode='34'" in badging
 cert=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
 signer='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
 assert signer in cert.lower()
 old=ROOT/'artifacts/releases/solo-trainer-0.20.2.apk'
 assert sha(old)=='5E56E37B37408388F698077C393CE773008E427B9B021626F152D2BD5676BEB3'
 with zipfile.ZipFile(apk) as z,zipfile.ZipFile(old) as stable:
  manifest=json.loads(z.read('assets/presets/deck-library.json'))
  refs=json.loads(z.read('assets/'+manifest['references']))
  old_m=json.loads(stable.read('assets/presets/deck-library.json'))
  old_refs=json.loads(stable.read('assets/'+old_m['references']))
  key=lambda r:r['id']['setCode']+':'+r['id']['number']
  bykey={key(r):r for r in refs}
  assert len(manifest['decks'])==12 and len(refs)==192
  assert all(bykey[key(r)]==r for r in old_refs)
  for d in old_m['decks']:assert stable.read('assets/'+d['asset'])==z.read('assets/'+d['asset'])
  total=0
  for d in manifest['decks']:
   total+=sum(int(m[1]) for line in z.read('assets/'+d['asset']).decode('utf-8').splitlines() if (m:=re.match(r'^(\d+)\s+.+?\s+[A-Z0-9]+\s+\d+$',line)))
  assert total==720
  index=json.loads(z.read('assets/card-images/index.json'))
  assert len(index)==192 and set(index)==set(bykey)
  for k,e in index.items():
   assert e['language']=='pt'
   data=z.read('assets/'+e['asset']);assert len(data)==e['bytes']
   assert data==(ROOT/'app/src/main/assets'/e['asset']).read_bytes()
 backup=ROOT/'artifacts/backups/before-0203-six-decks-images-20261104-190731.zip'
 assert sha(backup)=='08D8FE45B32CE400464FBE3792D2F36BA98A5EC341EC25425CCEB25CA668CAC5'
 with zipfile.ZipFile(backup) as b:assert b.testzip() is None
 outputs={}
 for src,name in [(apk,'solo-trainer-0.20.3.apk'),(test_apk,'solo-trainer-0.20.3-androidTest.apk')]:
  dest=ROOT/'artifacts/releases'/name
  if dest.exists():assert sha(dest)==sha(src),'Entrega existente diferente; não será sobrescrita'
  else:
   with src.open('rb') as incoming,dest.open('xb') as outgoing:shutil.copyfileobj(incoming,outgoing)
  outputs[name]=dict(sha256=sha(dest),bytes=dest.stat().st_size)
 report=dict(versionName='0.20.3',versionCode=34,room=3,tests=tests,suites=len(suites),lintErrors=0,
  lintWarnings=sum(x.get('severity')=='Warning' for x in issues),decks=12,printedCopies=720,references=192,portugueseImages=192,
  previousPresetListsUnchanged=True,previousReferencesUnchanged=True,signerSHA256=signer,outputs=outputs,
  physicalValidation=json.loads((ROOT/'artifacts/audits/0203-s23-preservation.json').read_text(encoding='utf-8')),projectPath=str(ROOT),
  backupSHA256=sha(backup),stable0202SHA256=sha(old))
 dest=ROOT/'artifacts/releases/solo-trainer-0.20.3-validation.json'
 with dest.open('x',encoding='utf-8') as f:json.dump(report,f,ensure_ascii=False,indent=2)
 print(json.dumps(report,ensure_ascii=False,indent=2))
if __name__=='__main__':main()
