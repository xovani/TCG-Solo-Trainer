from pathlib import Path
import hashlib,json,zipfile,shutil,os,subprocess,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
src=root/'app/build/outputs/apk/debug/app-debug.apk'
test=root/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
old=root/'artifacts/releases/solo-trainer-0.20.14.apk'
assert src.exists() and test.exists() and old.exists()
recent=max(p.stat().st_mtime for p in (root/'app/src/main').rglob('*') if p.is_file())
assert src.stat().st_mtime>=recent
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
aapt=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(src)],text=True)
assert "versionCode='46'" in aapt and "versionName='0.20.15'" in aapt
def signer(p):
 s=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(p)],text=True)
 return next(x for x in s.splitlines() if 'SHA-256 digest' in x)
assert signer(src)==signer(old)
suites=[ET.parse(x).getroot() for x in (root/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
totals={k:sum(int(s.get(k,'0')) for s in suites) for k in ['tests','failures','errors','skipped']}
assert totals['tests']>=583 and all(totals[x]==0 for x in ['failures','errors','skipped']),totals
lint=ET.parse(root/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
assert not any(x.get('severity') in ['Fatal','Error'] for x in lint)
with zipfile.ZipFile(src) as fresh, zipfile.ZipFile(old) as previous:
 for k in previous.namelist():
  if k.startswith('res/raw/') or k.startswith('assets/card-images/'):
   assert k in fresh.namelist() and fresh.read(k)==previous.read(k),k
 data=json.loads(fresh.read('assets/presets/deck-library.json'))
 refs=json.loads(fresh.read('assets/presets/deck-library-references.json'))
 images=json.loads(fresh.read('assets/card-images/index.json'))
 assert len(data['decks'])==16 and len(refs)==226 and len(images)==226
 assert all(not x.get('pendingEffects') for x in data['decks'])
out=root/'artifacts/releases'
names={}
for inp,name in [(src,'solo-trainer-0.20.15.apk'),(test,'solo-trainer-0.20.15-androidTest.apk')]:
 dest=out/name
 assert not dest.exists()
 shutil.copy2(inp,dest)
 names[name]={'bytes':dest.stat().st_size,'sha256':hashlib.sha256(dest.read_bytes()).hexdigest()}
result={'version':'0.20.15','code':46,'unit':totals,'suites':len(suites),
 'lintErrors':0,'lintWarnings':sum(x.get('severity')=='Warning' for x in lint),
 'decks':16,'bilingualReferences':226,'ptArt':226,'noPendingEffectFlags':True,
 'signedByOriginalCertificate':True,'outputs':names,
 'instrumentationCompiled':True,'instrumentationExecuted':False,
 'installedOnDevice':False}
(out/'solo-trainer-0.20.15-validation.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(result,ensure_ascii=False,indent=2))
