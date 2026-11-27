from pathlib import Path
import json,hashlib,zipfile,shutil,subprocess,os,xml.etree.ElementTree as ET
from datetime import datetime
root=Path(__file__).resolve().parents[1]
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest().upper()
apk=root/'app/build/outputs/apk/debug/app-debug.apk'
testapk=root/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
assert apk.is_file() and testapk.is_file()
latest=max(p.stat().st_mtime for p in (root/'app/src/main').rglob('*') if p.is_file())
assert apk.stat().st_mtime>=latest
suites=[ET.parse(f).getroot() for f in (root/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
counts={k:sum(int(s.get(k,0)) for s in suites) for k in ('tests','failures','errors','skipped')}
assert counts['tests']>=560 and not any(counts[k] for k in ('failures','errors','skipped')),counts
assert any('MatchOutcomeSoundTest' in s.get('name','') and int(s.get('tests','0'))==4 for s in suites)
lint=ET.parse(root/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
assert not any(x.get('severity') in ('Error','Fatal') for x in lint)
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True)
assert "versionCode='43'" in badge and "versionName='0.20.12'" in badge
assert "name='br.com.solotrainer'" in badge
cert=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
signer='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
assert signer in cert.lower()
sounds={}
old=root/'artifacts/releases/solo-trainer-0.20.11.apk'
with zipfile.ZipFile(apk) as current,zipfile.ZipFile(old) as previous:
 old_assets={k for k in previous.namelist() if k.startswith('assets/') or k.startswith('res/raw/')}
 assert all(current.read(k)==previous.read(k) for k in old_assets)
 for name,new in [('Som Vitória.mp3','som_vitoria.mp3'),('Som Derrota.mp3','som_derrota.mp3')]:
  contents=current.read('res/raw/'+new)
  assert contents==(root/name).read_bytes()==(root/'app/src/main/res/raw'/new).read_bytes()
  sounds[name]={'apkResource':'res/raw/'+new,'bytes':len(contents),'sha256':hashlib.sha256(contents).hexdigest().upper()}
 lib=json.loads(current.read('assets/presets/deck-library.json'))
 assert len(lib['decks'])==12
 assert len(json.loads(current.read('assets/'+lib['references'])))==192
 assert len(json.loads(current.read('assets/card-images/index.json')))==192
out=root/'artifacts/releases'
saved={}
for source,filename in [(apk,'solo-trainer-0.20.12.apk'),(testapk,'solo-trainer-0.20.12-androidTest.apk')]:
 dst=out/filename
 with source.open('rb') as a,dst.open('xb') as b:shutil.copyfileobj(a,b)
 saved[filename]={'sizeBytes':dst.stat().st_size,'sha256':sha(dst)}
backup=root/'artifacts/backups/before-outcome-audio-20261113-202018.zip'
assert sha(backup)=='588C39F9CFE54DFDF1983091127E6E61FC819BD31106E3DB029A737E9EDD651B'
report={'versionName':'0.20.12','versionCode':43,'roomSchema':3,'generated':datetime.now().isoformat(),
        'tests':counts,'suites':len(suites),'lintErrors':0,'lintWarnings':sum(x.get('severity')=='Warning' for x in lint),
        'decks':12,'references':192,'portugueseImages':192,'existingAssetsIdentical':True,
        'outcomeSoundFiles':sounds,'signerSHA256':signer,'outputs':saved,
        'backupSHA256':sha(backup),'instrumentationCompiled':True,
        'instrumentationExecuted':False,'installedOnDevice':False,'manualAcceptancePending':True}
with (out/'solo-trainer-0.20.12-validation.json').open('x',encoding='utf-8') as f:json.dump(report,f,indent=2,ensure_ascii=False)
print(json.dumps(report,ensure_ascii=False,indent=2))
