"""Verify the complete 0.20.1 package, then archive without replacing earlier deliveries."""
from pathlib import Path
import hashlib
import json
import os
import shutil
import subprocess
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[1]


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()


def main():
    apk = ROOT / 'app/build/outputs/apk/debug/app-debug.apk'
    android_test = ROOT / 'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
    assert apk.stat().st_mtime >= max(p.stat().st_mtime for p in (ROOT / 'app/src/main').rglob('*') if p.is_file())
    suites = [ET.parse(p).getroot() for p in (ROOT / 'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
    tests = {k: sum(int(s.get(k, '0')) for s in suites) for k in ('tests', 'failures', 'errors', 'skipped')}
    assert tests == dict(tests=489, failures=0, errors=0, skipped=0), tests
    issues = ET.parse(ROOT / 'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
    assert not any(i.get('severity') in ('Error', 'Fatal') for i in issues)
    sdk = Path(os.environ['USERPROFILE']) / 'AndroidDev'
    badging = subprocess.check_output([str(sdk / 'build-tools/35.0.0/aapt.exe'), 'dump', 'badging', str(apk)], encoding='utf-8')
    assert "versionCode='32'" in badging and "versionName='0.20.1'" in badging
    certificate = subprocess.check_output([str(sdk / 'jdk-17/bin/java.exe'), '-jar', str(sdk / 'build-tools/35.0.0/lib/apksigner.jar'), 'verify', '--print-certs', str(apk)], text=True)
    expected = '832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
    assert expected in certificate.lower()
    old = ROOT / 'artifacts/releases/solo-trainer-0.20.0.apk'
    assert sha(old) == '1095380B3F76E39066EE18CBFC9B6B038713F861222D6ED301EAC2278879044D'
    with zipfile.ZipFile(apk) as z, zipfile.ZipFile(old) as previous:
        library = json.loads(z.read('assets/presets/deck-library.json'))
        assert len(library['decks']) == 7
        assert len(json.loads(z.read('assets/' + library['references']))) == 140
        for path in previous.namelist():
            if path.startswith('assets/presets/'):
                assert z.read(path) == previous.read(path), path
    outputs = {}
    for source, filename in ((apk, 'solo-trainer-0.20.1.apk'), (android_test, 'solo-trainer-0.20.1-androidTest.apk')):
        destination = ROOT / 'artifacts/releases' / filename
        with source.open('rb') as incoming, destination.open('xb') as outgoing:
            shutil.copyfileobj(incoming, outgoing)
        outputs[filename] = sha(destination)
    report = dict(versionName='0.20.1', versionCode=32, room=3, tests=tests, suites=len(suites),
                  lintErrors=0, lintWarnings=sum(i.get('severity') == 'Warning' for i in issues),
                  decks=7, references=140, presetAssetsByteIdentical=True, signerSHA256=expected,
                  artifacts=outputs, deviceResults='See 0201 device preservation report after installation',
                  publicAudit='artifacts/audits/0201-phantom-dive-public-audit.json')
    with (ROOT / 'artifacts/releases/solo-trainer-0.20.1-validation.json').open('x', encoding='utf-8') as output:
        json.dump(report, output, indent=2)
    print(json.dumps(report, indent=2))


if __name__ == '__main__':
    main()
