"""Publish Android-only direct actions after three UI regressions and preservation checks."""
from pathlib import Path
import hashlib,json,zipfile,subprocess,os,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/android-popup-side'
sha=lambda p:hashlib.sha256(Path(p).read_bytes()).hexdigest()
assert 'BUILD SUCCESSFUL' in (v/'final.stdout.log').read_text('utf-8',errors='replace')
b=json.loads((v/'backup.json').read_text('utf-8'))
assert sha(b['path'])==b['sha256']
with zipfile.ZipFile(b['path']) as z:assert z.testzip() is None
allowed={'AGENTS.md','README.md','CONTEXTO_PROJETO.md','PROGRESSO.md','app/build.gradle.kts','app/src/main/java/br/com/solotrainer/ui/CardArtwork.kt','app/src/main/java/br/com/solotrainer/ui/PokemonStatus.kt','app/src/test/java/br/com/solotrainer/ui/PokemonTablePresentationTest.kt'}
unchanged=[]
for n,h in b['files'].items():
 if n not in allowed:
  assert sha(r/n)==h,n
  unchanged.append(n)
for n,h in b['stable'].items():assert sha(n)==h,n
suites=[ET.parse(p).getroot() for p in (r/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
counts={k:sum(int(s.get(k,0)) for s in suites) for k in ['tests','failures','errors','skipped']}
assert counts=={'tests':3,'failures':0,'errors':0,'skipped':0},counts
apk=r/'app/build/outputs/apk/debug/app-debug.apk'
old=r/'artifacts/releases/solo-trainer-0.20.27.apk'
metadata=json.loads((apk.parent/'output-metadata.json').read_text('utf-8'))['elements'][0]
assert metadata['versionName']=='0.20.28' and metadata['versionCode']==59
with zipfile.ZipFile(apk) as a,zipfile.ZipFile(old) as o:
 assert a.testzip() is None
 assets=[n for n in o.namelist() if n.startswith(('assets/','res/raw/')) and not n.endswith('/')]
 assert all(a.read(n)==o.read(n) for n in assets),'Changed distributed data/audio'
 manifest=json.loads(a.read('assets/presets/deck-library.json'))
 assert len(manifest['decks'])==17
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
java=sdk/'jdk-17/bin/java.exe';signer=sdk/'build-tools/35.0.0/lib/apksigner.jar'
def cert(p):
 out=subprocess.check_output([str(java),'-jar',str(signer),'verify','--print-certs',str(p)],text=True,encoding='utf-8')
 return next(x for x in out.splitlines() if 'certificate SHA-256 digest:' in x)
assert cert(apk)==cert(old),'Signing certificate mismatch'
result={'android':'0.20.28','versionCode':59,'windows':'0.2.18','windowsChanged':False,'sharedChanged':False,
 'backup':b['path'],'unchangedPreviousFiles':len(unchanged),'tests':counts,'roomSchema':3,'signature':cert(apk),
 'preservedApkAssetsAndAudio':len(assets),'bundledDecks':17,'deviceInstalled':False,'deviceTested':False,
 'validationMode':'Three combined Robolectric cases: popup columns, simplified data and tool zoom plus previous status, adaptive layout, filters and audio focus; no device test'}
out=r/'artifacts/releases/solo-trainer-0.20.28.apk'
assert not out.exists(),'Never overwrite previous releases'
with out.open('xb') as f:f.write(apk.read_bytes())
result['apk']={'path':str(out.relative_to(r)),'sha256':sha(out),'bytes':out.stat().st_size}
(r/'artifacts/releases/solo-trainer-0.20.28.sha256').write_text(sha(out)+'  '+out.name+'\n','ascii')
(r/'artifacts/validation/android-popup-side-release.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),'utf-8')
print(json.dumps(result,ensure_ascii=False,indent=2),flush=True)
