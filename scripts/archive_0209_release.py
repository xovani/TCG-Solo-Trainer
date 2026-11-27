"""Archive a validated table-first APK without replacing earlier releases or device data."""
from pathlib import Path
from datetime import datetime
import hashlib,json,os,subprocess,shutil,zipfile,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def main():
    apk=ROOT/'app/build/outputs/apk/debug/app-debug.apk'
    testapk=ROOT/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
    assert apk.is_file() and testapk.is_file()
    newest=max(p.stat().st_mtime for p in (ROOT/'app/src/main').rglob('*') if p.is_file())
    assert apk.stat().st_mtime>=newest,"APK older than code"
    reports=list((ROOT/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml'))
    suites=[ET.parse(f).getroot() for f in reports]
    tests={k:sum(int(e.get(k,0)) for e in suites) for k in ('tests','failures','errors','skipped')}
    assert tests['tests']>=551 and all(tests[k]==0 for k in ('failures','errors','skipped')),tests
    assert any(e.get('name')=='br.com.solotrainer.ui.VirtualConductionUiTest' and int(e.get('tests',0))>=5 for e in suites)
    lint=ET.parse(ROOT/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
    assert not any(e.get('severity') in ('Error','Fatal') for e in lint)
    sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
    badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True)
    assert "versionCode='40'" in badge and "versionName='0.20.9'" in badge
    assert "name='br.com.solotrainer'" in badge
    cert=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
    signer='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
    assert signer in cert.lower()
    old=ROOT/'artifacts/releases/solo-trainer-0.20.8.apk'
    with zipfile.ZipFile(apk) as a, zipfile.ZipFile(old) as b:
        assets={k for k in a.namelist() if k.startswith('assets/')}
        assert assets=={k for k in b.namelist() if k.startswith('assets/')}
        assert all(a.read(k)==b.read(k) for k in assets)
        library=json.loads(a.read('assets/presets/deck-library.json'))
        assert len(library['decks'])==12
        assert len(json.loads(a.read('assets/'+library['references'])))==192
        assert len(json.loads(a.read('assets/card-images/index.json')))==192
    backup=ROOT/'artifacts/backups/before-actions-direct-20261113-191209.zip'
    assert sha(backup)=='DC4F3B578C56D49F0AEDAD55F7BC2EFBDABC0BAA2DD4563CC4694089EC43E387'
    out=ROOT/'artifacts/releases'
    files={}
    for source,name in ((apk,'solo-trainer-0.20.9.apk'),(testapk,'solo-trainer-0.20.9-androidTest.apk')):
        dest=out/name
        with source.open('rb') as input_file,dest.open('xb') as output_file:shutil.copyfileobj(input_file,output_file)
        files[name]={'sha256':sha(dest),'bytes':dest.stat().st_size}
    report={'version':'0.20.9','code':40,'roomSchema':3,'date':datetime.now().isoformat(),
            'tests':tests,'suites':len(suites),'lintErrors':0,
            'lintWarnings':sum(e.get('severity')=='Warning' for e in lint),
            'decks':12,'references':192,'portugueseImages':192,
            'assetsIdenticalTo0208':True,'signerSHA256':signer,
            'outputs':files,'backupSHA256':sha(backup),
            'instrumentationCompiled':True,'instrumentationExecuted':False,
            'deviceInstalled':False,'manualAcceptancePending':True}
    with (out/'solo-trainer-0.20.9-validation.json').open('x',encoding='utf-8') as handle:
        json.dump(report,handle,indent=2,ensure_ascii=False)
    print(json.dumps(report,indent=2,ensure_ascii=False))
if __name__=='__main__':main()
