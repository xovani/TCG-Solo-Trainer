import os,subprocess,zipfile,json,hashlib,xml.etree.ElementTree as ET
from pathlib import Path
p=Path(__file__).resolve().parents[1]
apk=p/'app/build/outputs/apk/debug/app-debug.apk'
old=p/'artifacts/releases/solo-trainer-0.20.13.apk'
assert apk.exists() and old.exists()
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev/build-tools/35.0.0'
aapt=subprocess.run([str(sdk/'aapt.exe'),'dump','badging',str(apk)],capture_output=True,text=True,encoding='utf-8',errors='replace',check=True).stdout
assert "name='br.com.solotrainer'" in aapt
assert "versionCode='45'" in aapt and "versionName='0.20.14'" in aapt
java=Path(os.environ['USERPROFILE'])/'AndroidDev/jdk-17/bin/java.exe'
jar=sdk/'lib/apksigner.jar'
def cert(file):
 res=subprocess.run([str(java),'-jar',str(jar),'verify','--print-certs',str(file)],capture_output=True,text=True,check=True)
 return next(l for l in res.stdout.splitlines() if 'SHA-256 digest:' in l)
a=cert(apk);b=cert(old)
assert a==b,(a,b)
cases=[ET.parse(x).getroot() for x in (p/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
counts={name:sum(int(c.get(name,'0')) for c in cases) for name in ['tests','failures','errors','skipped']}
assert not any(counts[t] for t in ['failures','errors','skipped']),counts
lint=ET.parse(p/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
err=[i for i in lint if i.get('severity') in ('Fatal','Error')]
assert not err,len(err)
with zipfile.ZipFile(apk) as now,zipfile.ZipFile(old) as prev:
 oldfiles=[x for x in prev.namelist() if x.startswith('res/raw/') or x.startswith('assets/card-images/pt/')]
 assert all(now.read(x)==prev.read(x) for x in oldfiles)
 data=json.loads(now.read('assets/presets/deck-library.json'))
 refs=json.loads(now.read('assets/presets/deck-library-references.json'))
 img=json.loads(now.read('assets/card-images/index.json'))
 assert len(data['decks'])==16 and len(refs)==226 and len(img)==226
print(json.dumps({'apk':str(apk),'bytes':apk.stat().st_size,'sha256':hashlib.sha256(apk.read_bytes()).hexdigest(),'tests':counts,'testSuites':len(cases),'lintErrors':len(err),'lintWarnings':len(lint),'decks':len(data['decks']),'refs':len(refs),'art':len(img),'originalResourcesIdentical':len(oldfiles),'signer':a},ensure_ascii=False,indent=2))
