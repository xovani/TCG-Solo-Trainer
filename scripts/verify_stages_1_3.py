from pathlib import Path
import os,zipfile,hashlib,json,xml.etree.ElementTree as ET,subprocess
root=Path(__file__).resolve().parents[1]
results={}
for key,path in [("android",root/"app/build/test-results/testDebugUnitTest"),("shared",root/"shared/build/test-results/test"),("desktop",root/"desktop/build/test-results/test")]:
 suites=[ET.parse(p).getroot() for p in path.glob("TEST-*.xml")]
 results[key]={"suites":len(suites)}
 for k in ("tests","failures","errors","skipped"):results[key][k]=sum(int(s.attrib.get(k,"0")) for s in suites)
 assert results[key]["suites"]>0 and results[key]["tests"]>0
 assert all(results[key][k]==0 for k in ("failures","errors","skipped")),results
lint=ET.parse(root/"app/build/reports/lint-results-debug.xml").getroot().findall("issue")
results["lint"]={"errors":sum(x.get("severity") in ("Error","Fatal") for x in lint),"warnings":sum(x.get("severity")=="Warning" for x in lint)}
assert results["lint"]["errors"]==0
apk=root/"app/build/outputs/apk/debug/app-debug.apk"
old=root/"artifacts/releases/solo-trainer-0.20.16.apk"
assert apk.is_file() and old.is_file()
with zipfile.ZipFile(apk) as current,zipfile.ZipFile(old) as previous:
 files=[name for name in previous.namelist() if name.startswith("assets/") or name.startswith("res/raw/")]
 assert all(name in current.namelist() and current.read(name)==previous.read(name) for name in files), "Android assets modified!"
 results["androidAssetsUnchanged"]=len(files)
sdk=Path(os.environ["USERPROFILE"])/"AndroidDev"
aapt=sdk/"build-tools/35.0.0/aapt.exe"
badge=subprocess.check_output([str(aapt),"dump","badging",str(apk)],text=True,encoding="utf-8",errors="replace")
assert "versionCode='47'" in badge and "versionName='0.20.16'" in badge and "name='br.com.solotrainer'" in badge
def signature(path):
 cmd=[str(sdk/"jdk-17/bin/java.exe"),"-jar",str(sdk/"build-tools/35.0.0/lib/apksigner.jar"),"verify","--print-certs",str(path)]
 out=subprocess.check_output(cmd,text=True,encoding="utf-8",errors="replace")
 return next(x for x in out.splitlines() if "SHA-256 digest:" in x)
assert signature(apk)==signature(old)
results["androidApk"]={"sha256":hashlib.sha256(apk.read_bytes()).hexdigest().upper(),"bytes":apk.stat().st_size,"originalSignaturePreserved":True}
engine=root/"shared/src/main/kotlin/br/com/solotrainer/domain"
sources=list(engine.rglob("*.kt"))
assert len(sources)==60 and not list((root/"app/src/main/java/br/com/solotrainer/domain").rglob("*.kt"))
results["singleSharedEngineSources"]=len(sources)
windows=root/"desktop/build/compose/binaries/main/app/PokemonTCGSoloTrainerDesktop"
exe=windows/"PokemonTCGSoloTrainerDesktop.exe"
assert exe.is_file() and (windows/"runtime/bin/java.dll").is_file() and (windows/"runtime/release").is_file()
results["desktopPortable"]={"path":str(exe),"sizeBytes":sum(p.stat().st_size for p in windows.rglob("*") if p.is_file())}
archive=root/"artifacts/backups/before-desktop-foundation-20261114-091415.zip"
assert hashlib.sha256(archive.read_bytes()).hexdigest().upper()=="6F07DD73C5AE9840517E84CE102087CDB8CC3881FF1A068B498997D81672E6F6"
results["backupSha256"]=hashlib.sha256(archive.read_bytes()).hexdigest().upper()
out=root/"artifacts/validation";out.mkdir(exist_ok=True,parents=True)
(out/"desktop-stages-1-3.json").write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding="utf-8")
print(json.dumps(results,ensure_ascii=False,indent=2))
