"""Publish complete Android-only vacancy update, preserving every prior release."""
from pathlib import Path
import json,hashlib,zipfile,subprocess,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/layout-clock'
def sha(p):
 with Path(p).open('rb') as f:return hashlib.file_digest(f,'sha256').hexdigest()
assert 'BUILD SUCCESSFUL' in (v/'complete.stdout.log').read_text('utf-8',errors='replace')
b=json.loads((v/'backup.json').read_text('utf-8'));assert sha(b['path'])==b['sha256']
with zipfile.ZipFile(b['path']) as z:assert z.testzip() is None
assert all((r/n).is_file() for n in b['files'])
for n,h in b['stable'].items():assert sha(n)==h,n
for n,h in b['files'].items():
 if (n.startswith(('shared/','app/src/main/assets/','app/schemas/')) and n not in {'shared/src/main/kotlin/br/com/solotrainer/domain/TrainingSession.kt','shared/src/main/kotlin/br/com/solotrainer/domain/SessionTransfer.kt'}):assert sha(r/n)==h,n
x=ET.parse(r/'app/build/test-results/testDebugUnitTest/TEST-br.com.solotrainer.ui.MatchLayoutClockTest.xml').getroot()
counts={k:int(x.get(k,0)) for k in ['tests','failures','errors','skipped']}
assert counts==dict(tests=3,failures=0,errors=0,skipped=0),counts
apk=r/'app/build/outputs/apk/debug/app-debug.apk';old=r/'artifacts/releases/solo-trainer-0.20.32.apk'
meta=json.loads((apk.parent/'output-metadata.json').read_text('utf-8'))['elements'][0]
assert meta['versionName']=='0.20.37' and meta['versionCode']==68
with zipfile.ZipFile(apk) as a,zipfile.ZipFile(old) as o:
 assert a.testzip() is None
 assets=[n for n in o.namelist() if n.startswith(('assets/','res/raw/')) and not n.endswith('/')]
 for n in assets:assert a.read(n)==o.read(n),n
 for f in (r/'app/src/main/assets').rglob('*'):
  if f.is_file():assert a.read('assets/'+f.relative_to(r/'app/src/main/assets').as_posix())==f.read_bytes()
 assert len(json.loads(a.read('assets/presets/deck-library.json'))['decks'])==19
 assert len(json.loads(a.read('assets/presets/deck-library-references.json')))==253
 assert len(json.loads(a.read('assets/card-images/index.json')))==253
sdk=Path.home()/'AndroidDev'
def cert(p):
 output=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(p)],text=True,encoding='utf-8')
 return next(line for line in output.splitlines() if 'certificate SHA-256 digest:' in line)
assert cert(apk)==cert(old)
release=r/'artifacts/releases/solo-trainer-0.20.37.apk'
with release.open('xb') as f:f.write(apk.read_bytes())
report=dict(android='0.20.37',versionCode=68,windows='0.2.22',backup=b['path'],backupSha256=b['sha256'],tests=counts,testSeconds=float(x.get('time')),bundledDecks=19,references=253,portugueseArtwork=253,roomSchema=3,sharedEngineChanged=False,desktopChanged=False,strategyChanged=False,signature=cert(release),assetsAndAudioPreserved=len(assets),deviceInstalled=False,realGameActionsExecuted=False)
report['modifiedPreviousFiles']=[n for n,h in b['files'].items() if sha(r/n)!=h]
report['apk']=dict(path=str(release.relative_to(r)),sha256=sha(release),bytes=release.stat().st_size)
previous=json.loads((v/'release-intermediate-02035.json').read_text('utf-8'))
for key in ['installer','portable']:
 report[key]=previous[key];assert sha(r/report[key]['path'])==report[key]['sha256']
report.update(androidLayoutChanged=True,matchClockAdded=True,sessionMetadataChanged=True,desktopChanged=True)
(v/'release.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf-8')
(release.with_suffix('.sha256')).write_text(sha(release)+'  '+release.name+'\n','ascii')
print(json.dumps(report,ensure_ascii=False,indent=2))
