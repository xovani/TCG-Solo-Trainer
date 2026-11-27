"""Archive v0.20.13 only after complete green tests and verified 14-deck PT assets."""
from pathlib import Path
import json,hashlib,shutil,zipfile,os,subprocess,xml.etree.ElementTree as ET
from datetime import datetime
root=Path(__file__).resolve().parents[1]
apk=root/'app/build/outputs/apk/debug/app-debug.apk'
testapk=root/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
assert apk.is_file() and testapk.is_file()
modified=max(p.stat().st_mtime for p in (root/'app/src/main').rglob('*') if p.is_file())
assert apk.stat().st_mtime>=modified,'APK build stale'
suites=[ET.parse(f).getroot() for f in (root/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
counts={key:sum(int(s.get(key,0)) for s in suites) for key in ('tests','failures','errors','skipped')}
assert counts['tests']>=560 and all(counts[key]==0 for key in ('failures','errors','skipped')),counts
lint=ET.parse(root/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
assert not any(i.get('severity') in ('Error','Fatal') for i in lint)
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True)
assert "versionCode='44'" in badge and "versionName='0.20.13'" in badge,badge[:200]
assert "name='br.com.solotrainer'" in badge
signer='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
cert=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
assert signer in cert.lower()
manifest=json.loads((root/'app/src/main/assets/presets/deck-library.json').read_text(encoding='utf-8'))
references=json.loads((root/'app/src/main/assets/presets/deck-library-references.json').read_text(encoding='utf-8'))
index=json.loads((root/'app/src/main/assets/card-images/index.json').read_text(encoding='utf-8'))
assert len(manifest['decks'])==14 and len(references)==211 and len(index)==211
status=json.loads((root/'artifacts/audits/two-deck-native-status.json').read_text(encoding='utf-8'))
assert len(status)==19
new_ids={x['id'] for x in status}
assert len(new_ids)==19
for slug in ('basic-box','mega-rayquaza'):
 card=(root/f'app/src/main/assets/presets/{slug}.txt').read_text(encoding='utf-8')
 import re
 rows=[re.fullmatch(r'(\d+)\s+(.+?)\s+([A-Z0-9]+)\s+(\d+)',line) for line in card.splitlines() if line[:1].isdigit()]
 assert rows and sum(int(x.group(1)) for x in rows)==60,slug
for e in references:
 key=e['id']['setCode']+':'+str(int(e['id']['number']))
 assert key in index
 item=index[key]
 assert item['language']=='pt' and 'asset' in item and item['url'].startswith('https://')
 source=root/'app/src/main/assets'/item['asset']
 assert source.is_file() and source.stat().st_size==item['bytes']
before=root/'artifacts/releases/solo-trainer-0.20.12.apk'
with zipfile.ZipFile(apk) as latest,zipfile.ZipFile(before) as old:
 for member in old.namelist():
  if member.startswith('res/raw/') or member.startswith('assets/card-images/pt/'):
   assert member in latest.namelist() and latest.read(member)==old.read(member),member
 for item in manifest['decks']:
  assert 'assets/'+item['asset'] in latest.namelist()
 assert 'assets/presets/deck-library-references.json' in latest.namelist()
backup=root/'artifacts/backups/before-two-decks-20261113-204225.zip'
assert hashlib.sha256(backup.read_bytes()).hexdigest()=='3f02df361ec7df9998e661812d03b90ccb3e8470f29085afdd9daef21b9b63ad'
out=root/'artifacts/releases';saved={}
for source,name in [(apk,'solo-trainer-0.20.13.apk'),(testapk,'solo-trainer-0.20.13-androidTest.apk')]:
 dest=out/name
 with source.open('rb') as f,dest.open('xb') as w:shutil.copyfileobj(f,w)
 saved[name]={'bytes':dest.stat().st_size,'sha256':hashlib.sha256(dest.read_bytes()).hexdigest().upper()}
report={'version':'0.20.13','versionCode':44,'roomSchema':3,'timestamp':datetime.now().isoformat(),
        'tests':counts,'testSuites':len(suites),'lintErrors':0,
        'lintWarnings':sum(i.get('severity')=='Warning' for i in lint),
        'decks':14,'referencesPTEN':211,'artworksPT':211,'newReferences':19,
        'newNativeSupported':sum(x['nativeImplemented'] for x in status),
        'pendingNative': [x for x in status if not x['nativeImplemented']],
        'oldAudioAndArtIdentical':True,'signerSHA256':signer,
        'outputs':saved,'preChangeBackup':str(backup),'instrumentationCompiled':True,
        'instrumentationExecuted':False,'installedOnDevice':False}
with (out/'solo-trainer-0.20.13-validation.json').open('x',encoding='utf-8') as f:json.dump(report,f,ensure_ascii=False,indent=2)
print(json.dumps(report,ensure_ascii=False,indent=2))
