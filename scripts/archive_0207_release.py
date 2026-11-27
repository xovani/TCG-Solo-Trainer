"""Validate and archive full version 0.20.7 without replacing old releases."""
from pathlib import Path
import hashlib, shutil, json, zipfile, os, subprocess, xml.etree.ElementTree as ET
from datetime import datetime
ROOT = Path(__file__).resolve().parents[1]
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def main():
    apk = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
    test_apk = ROOT / "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
    assert apk.is_file() and test_apk.is_file()
    src_latest=max(f.stat().st_mtime for f in (ROOT/"app/src/main").rglob("*") if f.is_file())
    assert apk.stat().st_mtime >= src_latest, "APK predates source changes"
    suitefiles=list((ROOT/"app/build/test-results/testDebugUnitTest").glob("TEST-*.xml"))
    suites=[ET.parse(f).getroot() for f in suitefiles]
    totals={key:sum(int(s.get(key,"0")) for s in suites) for key in ("tests","failures","errors","skipped")}
    assert totals["tests"] >= 550 and all(totals[k]==0 for k in ("failures","errors","skipped")),totals
    assert len(suites)>=49
    lint=ET.parse(ROOT/"app/build/reports/lint-results-debug.xml").getroot().findall("issue")
    assert not any(e.get("severity") in ("Error","Fatal") for e in lint)
    sdk=Path(os.environ["USERPROFILE"])/"AndroidDev"
    badge=subprocess.check_output([str(sdk/"build-tools/35.0.0/aapt.exe"),"dump","badging",str(apk)],text=True)
    assert "versionName='0.20.7'" in badge and "versionCode='38'" in badge
    assert "name='br.com.solotrainer'" in badge
    signer='832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc'
    cert=subprocess.check_output([str(sdk/"jdk-17/bin/java.exe"),"-jar",str(sdk/"build-tools/35.0.0/lib/apksigner.jar"),"verify","--print-certs",str(apk)],text=True)
    assert signer in cert.lower(), "Signing certificate unexpectedly changed"
    old=ROOT/"artifacts/releases/solo-trainer-0.20.6.apk"
    with zipfile.ZipFile(apk) as z, zipfile.ZipFile(old) as previous:
        assets={f for f in z.namelist() if f.startswith("assets/")}
        assert assets=={f for f in previous.namelist() if f.startswith("assets/")}
        assert all(z.read(f)==previous.read(f) for f in assets)
        lib=json.loads(z.read("assets/presets/deck-library.json"))
        assert len(lib["decks"])==12
        assert len(json.loads(z.read("assets/"+lib["references"])))==192
        assert len(json.loads(z.read("assets/card-images/index.json")))==192
    out=ROOT/"artifacts/releases"
    outputs={}
    for inp,name in ((apk,"solo-trainer-0.20.7.apk"),(test_apk,"solo-trainer-0.20.7-androidTest.apk")):
        dest=out/name
        with inp.open("rb") as fin,dest.open("xb") as fout:shutil.copyfileobj(fin,fout)
        outputs[name]={"sha256":sha(dest),"bytes":dest.stat().st_size}
    report={
        "versionName":"0.20.7","versionCode":38,"room":3,
        "generatedAt":datetime.now().isoformat(),"tests":totals,"suites":len(suites),
        "lintErrors":0,"lintWarnings":sum(e.get("severity")=="Warning" for e in lint),
        "decks":12,"references":192,"portugueseImages":192,
        "allAssetsByteIdenticalTo0206":True,
        "signerSHA256":signer,"outputs":outputs,
        "instrumentedAPKCompiled":True,"instrumentedTestsExecuted":False,"deviceInstalled":False,
        "backup":"artifacts/backups/before-fluid-round-20261113-174718.zip",
        "backupSHA256":"69db7960386db492200387db6ffbc1156ac36c0fb743bc9309ca7bf0ad8099c1",
        "notes":"Functional UX build. Real voice playback and full physical matches not device-tested. No app data was modified."
    }
    with (out/"solo-trainer-0.20.7-validation.json").open("x",encoding="utf-8") as f:
        json.dump(report,f,indent=2,ensure_ascii=False)
    print(json.dumps(report,indent=2,ensure_ascii=False))
if __name__=="__main__":main()
