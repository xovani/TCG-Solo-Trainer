"""Verify and archive this complete 0.20.0 delivery without overwriting older releases."""
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET
import zipfile

ROOT=Path(__file__).resolve().parents[1]
PREFIX='solo-trainer-0.20.0-central-codex-decks'
CERT='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
def sha(path):return hashlib.sha256(path.read_bytes()).hexdigest().upper()

def main():
    baseline_path=ROOT/'artifacts/audits/before-central-codex-gameplay-20261017-213520.json'
    baseline=json.loads(baseline_path.read_text(encoding='utf-8'))
    assert sha(ROOT/baseline['path'])==baseline['sha256']
    missing=[p for p in baseline['files'] if not (ROOT/p).is_file()]
    assert not missing,missing
    changed=[p for p,h in baseline['files'].items() if sha(ROOT/p)!=h]
    protected=[p for p in baseline['files'] if p.startswith(('app/schemas/','artifacts/releases/','gradle/wrapper/')) or p in (
        '.android/debug.keystore','app/build.gradle.kts','app/src/main/AndroidManifest.xml','app/src/main/java/br/com/solotrainer/ui/Theme.kt')]
    assert not set(protected)&set(changed),'A protected artifact changed'
    assert sha(ROOT/'artifacts/releases/solo-trainer-0.19.0-debug.apk')=='5C86E8E6D05B0FA25BC7B4EDF3C6774D1879C7554E380E72B5D806F3A09E5D93'
    suites=[ET.parse(p).getroot() for p in (ROOT/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
    tests={key:sum(int(s.get(key,'0')) for s in suites) for key in ['tests','failures','errors','skipped']}
    assert tests['tests']>=473 and tests['failures']+tests['errors']+tests['skipped']==0,tests
    issues=ET.parse(ROOT/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
    lint={key:sum(i.get('severity')==key for i in issues) for key in ['Fatal','Error','Warning']}
    assert lint['Fatal']+lint['Error']==0,lint
    sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
    apk=ROOT/'app/build/outputs/apk/debug/app-debug.apk'
    test_apk=ROOT/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
    signing=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
    assert CERT in signing.lower()
    badging=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True,encoding='utf-8')
    assert "versionCode='30'" in badging and "versionName='0.20.0'" in badging and "name='br.com.solotrainer'" in badging
    latest_input=max(p.stat().st_mtime for p in (ROOT/'app/src/main').rglob('*') if p.is_file())
    assert apk.stat().st_mtime>=latest_input,'APK is older than production sources'
    with zipfile.ZipFile(apk) as archive:
        manifest=json.loads(archive.read('assets/presets/deck-library.json'))
        refs=json.loads(archive.read('assets/'+manifest['references']))
        assert len(manifest['decks'])==7 and len(refs)==140 and all(r.get('portuguese') for r in refs)
        for deck in manifest['decks']:
            lines=archive.read('assets/'+deck['asset']).decode('utf-8').splitlines()
            assert sum(int(m[1]) for line in lines if (m:=re.fullmatch(r'(\d+)\s+.+?\s+[A-Z0-9-]+\s+[A-Za-z0-9/-]+',line.strip())))==60,deck['id']
    outputs={}
    for source,suffix in [(apk,'-debug.apk'),(test_apk,'-androidTest.apk')]:
        target=ROOT/'artifacts/releases'/(PREFIX+suffix)
        if target.exists():assert sha(target)==sha(source),'Refusing to overwrite a release'
        else:
            with source.open('rb') as incoming,target.open('xb') as outgoing:shutil.copyfileobj(incoming,outgoing)
        outputs[suffix]={'path':target.relative_to(ROOT).as_posix(),'sha256':sha(target)}
    report=dict(versionName='0.20.0',versionCode=30,room=3,tests=tests,suites=len(suites),lint=lint,
        decks=7,references=140,signerSHA256=CERT,artifacts=outputs,
        baseline=baseline_path.relative_to(ROOT).as_posix(),backupSHA256=baseline['sha256'],
        preservation=dict(missing=missing,changed=changed,protectedFilesUnchanged=len(protected)))
    target=ROOT/'artifacts/releases'/(PREFIX+'-validation.json')
    with target.open('x',encoding='utf-8') as output:json.dump(report,output,ensure_ascii=False,indent=2)
    print(json.dumps(report,ensure_ascii=True,indent=2))

if __name__=='__main__':main()
