from pathlib import Path
import json,hashlib,zipfile,subprocess,os,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest().upper()
result={"androidVersion":"0.20.19","androidCode":50,"windowsVersion":"0.2.3","deviceInstalled":False,"instrumentationExecuted":False}
for name,folder,minimum in [("android","app/build/test-results/testDebugUnitTest",590),("shared","shared/build/test-results/test",8),("desktop","desktop/build/test-results/test",35)]:
 suites=[ET.parse(p).getroot() for p in (r/folder).glob("TEST-*.xml")]
 counts={k:sum(int(s.get(k,0)) for s in suites) for k in ["tests","failures","errors","skipped"]}
 assert counts["tests"]>=minimum and not any(counts[k] for k in ["failures","errors","skipped"]),(name,counts)
 result[name]=counts
issues=ET.parse(r/"app/build/reports/lint-results-debug.xml").getroot().findall("issue")
assert not any(i.get("severity") in ["Fatal","Error"] for i in issues)
result["lintWarnings"]=sum(i.get("severity")=="Warning" for i in issues)
apk=r/"app/build/outputs/apk/debug/app-debug.apk"
old=r/"artifacts/releases/solo-trainer-0.20.18.apk"
with zipfile.ZipFile(apk) as a,zipfile.ZipFile(old) as b:
 assert a.testzip() is None
 assets=[n for n in b.namelist() if n.startswith(("assets/","res/raw/"))]
 assert all(a.read(n)==b.read(n) for n in assets)
 result["assetsPreserved"]=len(assets)
sdk=Path(os.environ["USERPROFILE"])/"AndroidDev"
java=sdk/"jdk-17/bin/java.exe";signer=sdk/"build-tools/35.0.0/lib/apksigner.jar"
def cert(path):
 out=subprocess.check_output([str(java),"-jar",str(signer),"verify","--print-certs",str(path)],text=True,encoding="utf-8")
 return next(line for line in out.splitlines() if "SHA-256 digest:" in line)
assert cert(apk)==cert(old)
result["signature"]=cert(apk)
badge=subprocess.check_output([str(sdk/"build-tools/35.0.0/aapt.exe"),"dump","badging",str(apk)],text=True,encoding="utf-8",errors="replace")
assert "versionCode='50'" in badge and "versionName='0.20.19'" in badge
# Shared engine bytecode is identical to the already delivered Windows 0.2.3 payload.
with zipfile.ZipFile(r/"artifacts/releases/desktop-0.2.3/solo-trainer-desktop-0.2.3-windows.zip") as z:
 jars=[n for n in z.namelist() if n.startswith("app/shared-") and n.endswith(".jar")]
 assert len(jars)==1
 assert z.read(jars[0])==(r/"shared/build/libs/shared.jar").read_bytes()
result["sharedEngineUnchanged"]=True
backup=r/"artifacts/backups/before-android-02019-20261114-151313.zip"
assert sha(backup)=="029F070EB853D6B43670F51373384D377F1C7E0A1C33E6A63E59036D8419D773"
with zipfile.ZipFile(backup) as z:assert z.testzip() is None
result["backup"]={"path":str(backup.relative_to(r)),"sha256":sha(backup)}
out=r/"artifacts/releases/solo-trainer-0.20.19.apk"
assert not out.exists(),"Never replace an existing release"
with out.open("xb") as f:f.write(apk.read_bytes())
result["apk"]={"path":str(out.relative_to(r)),"sha256":sha(out),"bytes":out.stat().st_size}
(r/"artifacts/validation/android-02019-release.json").write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding="utf-8")
print(json.dumps(result,ensure_ascii=False,indent=2))
