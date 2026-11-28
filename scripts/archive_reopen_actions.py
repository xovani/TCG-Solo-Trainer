"""Publish the Android-only pending action fix, preserving all released versions."""
from pathlib import Path
import json,hashlib,zipfile,subprocess,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/reopen-actions'
sha=lambda p:hashlib.file_digest(p.open('rb'),'sha256').hexdigest()
assert 'BUILD SUCCESSFUL' in (v/'final.stdout.log').read_text('utf-8',errors='replace')
b=json.loads((v/'backup.json').read_text('utf-8'));assert sha(Path(b['path']))==b['sha256']
with zipfile.ZipFile(b['path']) as z:assert z.testzip() is None
for n,h in b['protected'].items():assert sha(r/n)==h,n
roots=[ET.parse(r/name).getroot() for name in ['app/build/test-results/testDebugUnitTest/TEST-br.com.solotrainer.ui.PendingActionReopenTest.xml','app/build/test-results/testDebugUnitTest/TEST-br.com.solotrainer.ui.DirectMatchActionsTest.xml']]
counts={k:sum(int(x.get(k,'0')) for x in roots) for k in ['tests','failures','errors','skipped']}
assert counts==dict(tests=3,failures=0,errors=0,skipped=0),counts
apk=r/'app/build/outputs/apk/debug/app-debug.apk';old=r/'artifacts/releases/solo-trainer-0.20.38.apk'
meta=json.loads((apk.parent/'output-metadata.json').read_text('utf-8'))['elements'][0]
assert meta['versionName']=='0.20.39' and meta['versionCode']==70
with zipfile.ZipFile(apk) as a,zipfile.ZipFile(old) as o:
 assert a.testzip() is None
 assets=[n for n in o.namelist() if n.startswith(('assets/','res/raw/')) and not n.endswith('/')]
 for n in assets:assert a.read(n)==o.read(n),n
 assert len(json.loads(a.read('assets/presets/deck-library.json'))['decks'])==19
 assert len(json.loads(a.read('assets/presets/deck-library-references.json')))==253
 assert len(json.loads(a.read('assets/card-images/index.json')))==253
sdk=Path.home()/'AndroidDev'
def cert(p):
 out=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(p)],text=True,encoding='utf-8')
 return next(x for x in out.splitlines() if 'certificate SHA-256 digest:' in x)
assert cert(apk)==cert(old)
target=r/'artifacts/releases/solo-trainer-0.20.39.apk'
with target.open('xb') as f:f.write(apk.read_bytes())
report=dict(status='published',android='0.20.39',versionCode=70,windows='0.2.23',windowsChanged=False,sharedChanged=False,roomSchema=3,tests=counts,testSeconds=sum(float(x.get('time','0')) for x in roots),backup=b['path'],backupSha256=b['sha256'],protectedFilesVerified=len(b['protected']),bundledDecks=19,references=253,artwork=253,assetsAudioIdentical=len(assets),signature=cert(target),apk=dict(path=target.relative_to(r).as_posix(),sha256=sha(target),bytes=target.stat().st_size),deviceInstalled=False)
(v/'release.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf-8')
(target.with_suffix('.sha256')).write_text(sha(target)+'  '+target.name+'\n','ascii')
print(json.dumps(report,ensure_ascii=False,indent=2))
