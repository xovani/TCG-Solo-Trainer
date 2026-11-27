"""Archive the UI-only compact BOT action release; preserve every older APK."""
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
    assert apk.stat().st_mtime >= max(p.stat().st_mtime for p in (ROOT / 'app/src/main').rglob('*') if p.is_file())
    suites = [ET.parse(p).getroot() for p in (ROOT / 'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
    tests = {k: sum(int(s.get(k, '0')) for s in suites) for k in ['tests', 'failures', 'errors', 'skipped']}
    assert tests['tests'] == 475 and not tests['failures'] + tests['errors'] + tests['skipped'], tests
    issues = ET.parse(ROOT / 'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
    assert not any(i.get('severity') in ('Error', 'Fatal') for i in issues)
    sdk = Path(os.environ['USERPROFILE']) / 'AndroidDev'
    badging = subprocess.check_output([str(sdk / 'build-tools/35.0.0/aapt.exe'), 'dump', 'badging', str(apk)], text=True, encoding='utf-8')
    assert "versionCode='30'" in badging and "versionName='0.20.0'" in badging
    cert = subprocess.check_output([str(sdk / 'jdk-17/bin/java.exe'), '-jar', str(sdk / 'build-tools/35.0.0/lib/apksigner.jar'), 'verify', '--print-certs', str(apk)], text=True)
    expected_cert = '832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
    assert expected_cert in cert.lower()
    old = ROOT / 'artifacts/releases/solo-trainer-0.20.0-central-codex-decks-debug.apk'
    assert sha(old) == '279468ABA6DE66F9C7ACD0733039D76E02B601BA694A02DFA84018BC4CF5EAEE'
    with zipfile.ZipFile(apk) as z:
        library = json.loads(z.read('assets/presets/deck-library.json'))
        assert len(library['decks']) == 7
        assert len(json.loads(z.read('assets/' + library['references']))) == 140
        with zipfile.ZipFile(old) as previous:
            for path in previous.namelist():
                if path.startswith('assets/presets/'):
                    assert z.read(path) == previous.read(path), path
    prefix = 'solo-trainer-0.20.0-compact-bot-actions'
    target = ROOT / 'artifacts/releases' / (prefix + '-debug.apk')
    with apk.open('rb') as source, target.open('xb') as output:
        shutil.copyfileobj(source, output)
    report = dict(versionName='0.20.0', versionCode=30, sha256=sha(target), tests=tests,
                  suites=len(suites), lintErrors=0, lintWarnings=sum(i.get('severity') == 'Warning' for i in issues),
                  decks=7, references=140, presetAssetsByteIdentical=True, signerSHA256=expected_cert,
                  deviceTestsExecuted=False, installed=False, scope='UI presentation only; engine, strategy, persistence unchanged')
    with (target.parent / (prefix + '-validation.json')).open('x', encoding='utf-8') as output:
        json.dump(report, output, indent=2)
    print(json.dumps(report, indent=2))


if __name__ == '__main__':
    main()
