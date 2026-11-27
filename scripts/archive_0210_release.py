"""Validate both embedded songs, preservation guarantees, tests and archive v0.20.10."""
from pathlib import Path
import hashlib,zipfile,json,subprocess,os,shutil,xml.etree.ElementTree as ET
from datetime import datetime

ROOT=Path(__file__).resolve().parents[1]
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def main():
    apk=ROOT/'app/build/outputs/apk/debug/app-debug.apk'
    testapk=ROOT/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
    assert apk.is_file() and testapk.is_file()
    current=max(p.stat().st_mtime for p in (ROOT/'app/src/main').rglob('*') if p.is_file())
    assert apk.stat().st_mtime>=current,'APK predates source code'
    files=list((ROOT/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml'))
    suites=[ET.parse(f).getroot() for f in files]
    tests={key:sum(int(s.get(key,0)) for s in suites) for key in ('tests','failures','errors','skipped')}
    assert tests['tests']>=553 and not any(tests[k] for k in ('failures','errors','skipped')),tests
    assert any('MusicResourcesTest' in s.get('name','') and int(s.get('tests','0'))>=2 for s in suites)
    lint=ET.parse(ROOT/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
    assert not any(e.get('severity') in ('Error','Fatal') for e in lint)
    sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
    badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True)
    assert "versionCode='41'" in badge and "versionName='0.20.10'" in badge
    assert "name='br.com.solotrainer'" in badge
    cert=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
    signer='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
    assert signer in cert.lower()
    previous=ROOT/'artifacts/releases/solo-trainer-0.20.9.apk'
    songs={'Pokémon TCG Trainer Music.mp3':'pokemon_tcg_trainer_music.mp3','POKEMON FUNK.mp3':'pokemon_funk.mp3'}
    music={}
    with zipfile.ZipFile(apk) as actual, zipfile.ZipFile(previous) as old:
        assets={name for name in actual.namelist() if name.startswith('assets/')}
        assert assets=={name for name in old.namelist() if name.startswith('assets/')}
        assert all(actual.read(name)==old.read(name) for name in assets)
        lib=json.loads(actual.read('assets/presets/deck-library.json'))
        assert len(lib['decks'])==12
        assert len(json.loads(actual.read('assets/'+lib['references'])))==192
        assert len(json.loads(actual.read('assets/card-images/index.json')))==192
        for source,filename in songs.items():
            root_song=ROOT/source
            res_song=ROOT/'app/src/main/res/raw'/filename
            path='res/raw/'+filename
            embedded=actual.read(path)
            assert embedded==root_song.read_bytes()==res_song.read_bytes(),path
            music[source]={'inApk':path,'bytes':len(embedded),'sha256':hashlib.sha256(embedded).hexdigest().upper()}
    backup=ROOT/'artifacts/backups/before-music-20261113-192643.zip'
    assert sha(backup)=='8C32775179BDD266685BC97A370C5997F7F132712398FE7A47449483AE74E455'
    out=ROOT/'artifacts/releases'
    saved={}
    for inp,name in ((apk,'solo-trainer-0.20.10.apk'),(testapk,'solo-trainer-0.20.10-androidTest.apk')):
        dst=out/name
        assert not dst.exists()
        with inp.open('rb') as f,dst.open('xb') as g:shutil.copyfileobj(f,g)
        saved[name]={'bytes':dst.stat().st_size,'sha256':sha(dst)}
    result={'version':'0.20.10','code':41,'roomSchema':3,'date':datetime.now().isoformat(),
            'tests':tests,'suites':len(suites),'lintErrors':0,
            'lintWarnings':sum(e.get('severity')=='Warning' for e in lint),
            'decks':12,'references':192,'portugueseImages':192,
            'allPreviousAssetsIdentical':True,
            'musicBundledExactBytes':music,'musicDefaultPercent':40,'musicEnabledDefault':False,
            'tracksRepeatWhileMatchOpen':True,'TtsMusicDuckMultiplier':0.12,
            'signerSHA256':signer,'outputs':saved,'backupSHA256':sha(backup),
            'instrumentationCompiled':True,'instrumentationExecuted':False,
            'installedOnDevice':False,'manualAcceptancePending':True}
    manifest=out/'solo-trainer-0.20.10-validation.json'
    with manifest.open('x',encoding='utf-8') as stream:json.dump(result,stream,ensure_ascii=False,indent=2)
    print(json.dumps(result,ensure_ascii=False,indent=2))
if __name__=='__main__':main()
