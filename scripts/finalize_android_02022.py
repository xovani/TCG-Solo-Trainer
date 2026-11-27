"""Publish only after successful host/device validation and preservation checks."""
from pathlib import Path
import json, hashlib, subprocess, os, re, sqlite3, tarfile, io, shutil
import xml.etree.ElementTree as ET
ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "artifacts/validation/s23-android-layout"
os.chdir(ROOT)
def sha(path): return hashlib.sha256(Path(path).read_bytes()).hexdigest()
assert "BUILD SUCCESSFUL" in (OUT / "build4.stdout.log").read_text(encoding="utf-8", errors="replace")
device = json.loads((OUT / "device-results.json").read_text(encoding="utf-8"))
assert device.get("passed") and device.get("temporarySettingsRestored"), device
counts = dict(tests=0, failures=0, errors=0, skipped=0)
for path in (ROOT / "app/build/test-results/testDebugUnitTest").glob("TEST-*.xml"):
    suite = ET.parse(path).getroot()
    for key in counts: counts[key] += int(suite.get(key, 0))
assert counts["tests"] >= 608 and not any(counts[k] for k in ["failures", "errors", "skipped"]), counts
lint = ET.parse(ROOT / "app/build/reports/lint-results-debug.xml").getroot()
lint_counts = {}
for issue in lint.findall("issue"): lint_counts[issue.get("severity")] = lint_counts.get(issue.get("severity"),0)+1
assert not lint_counts.get("Error",0) and not lint_counts.get("Fatal",0)
preserved = json.loads((OUT / "source-backup.json").read_text(encoding="utf-8"))["preserved"]
changed = [name for name,digest in preserved.items() if sha(ROOT / name) != digest]
assert not changed, changed
old = ROOT / "artifacts/releases/solo-trainer-0.20.21.apk"
assert sha(old).upper() == "4E14861E8E93DF45303DF9334B780F41EA800AFE6CF4EB87B7EEF7E8F85D6062"
metadata = json.loads((ROOT / "app/build/outputs/apk/debug/output-metadata.json").read_text())
assert metadata["elements"][0]["versionCode"] == 53 and metadata["elements"][0]["versionName"] == "0.20.22"
apk = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
sdk = Path(os.environ["USERPROFILE"]) / "AndroidDev"
java = sdk / "jdk-17/bin/java.exe"
jar = sorted((sdk / "build-tools").glob("*/lib/apksigner.jar"))[-1]
def signature(path):
    value = subprocess.check_output([str(java), "-jar", str(jar), "verify", "--print-certs", str(path)], text=True)
    return re.search(r"Signer #1 certificate SHA-256 digest: (.+)",value).group(1)
certificate = signature(apk)
assert certificate == signature(old)
adb = str(sdk / "platform-tools/adb.exe")
def command(*args, binary=False):
    value = subprocess.check_output([adb,"-s","DEVICE_SERIAL",*args],timeout=120)
    return value if binary else value.decode("utf-8",errors="replace").strip()
backup_bytes = command("exec-out","run-as","br.com.solotrainer","tar","-cf","-","databases","files","shared_prefs",binary=True)
after_path = OUT / "device-after-validation.tar"
after_path.write_bytes(backup_bytes)
folder = OUT / "after-database"; folder.mkdir(exist_ok=True)
old_backup = json.loads((OUT / "device-backup.json").read_text())
with tarfile.open(fileobj=io.BytesIO(backup_bytes)) as archive:
    for entry in archive.getmembers():
        if entry.isfile() and entry.name.startswith("databases/"):
            (folder / Path(entry.name).name).write_bytes(archive.extractfile(entry).read())
    prefs_name = "files/datastore/trainer_preferences.preferences_pb"
    prefs_hash = hashlib.sha256(archive.extractfile(prefs_name).read()).hexdigest()
assert prefs_hash == old_backup["files"][prefs_name], "User preferences changed"
con = sqlite3.connect(str(folder / "solo-trainer.db"))
tables = {}
for (name,) in con.execute("select name from sqlite_master where type='table' order by name"):
    quoted = '"'+name.replace('"','""')+'"'
    rows = con.execute('select * from '+quoted).fetchall()
    encoded = sorted(json.dumps(row,ensure_ascii=False,default=lambda x:x.hex() if isinstance(x,bytes) else str(x)) for row in rows)
    tables[name] = {"rows":len(rows),"sha256":hashlib.sha256('\n'.join(encoded).encode()).hexdigest()}
con.close()
assert tables == json.loads((OUT / "baseline-logical.json").read_text()), "Saved database contents changed"
rotation = json.loads((OUT / "original-orientation.json").read_text())
assert all(command("shell","settings","get","system",key) == value for key,value in rotation.items())
assert command("shell","settings","get","global","stay_on_while_plugged_in") == json.loads((OUT / "original-stay-awake.json").read_text())["stay_on_while_plugged_in"]
release = ROOT / "artifacts/releases/solo-trainer-0.20.22.apk"
if release.exists(): assert sha(release) == sha(apk), "Do not overwrite a different published artifact"
else: shutil.copy2(apk,release)
report = {"android":"0.20.22","versionCode":53,"windowsUnchanged":"0.2.13","unit":counts,
    "deviceTests":sum(device[key]["tests"] for key in ["landscape","portrait"]),"lint":lint_counts,
    "apk":str(release.relative_to(ROOT)),"bytes":release.stat().st_size,"sha256":sha(release),
    "signingCertificateSha256":certificate,"sameSignatureAsPrevious":True,"preservedSourceFiles":len(preserved),
    "userDatabaseUnchanged":True,"userPreferencesUnchanged":True,"tables":tables,
    "device":device,"afterBackupSha256":sha(after_path)}
(ROOT / "artifacts/validation/android-02022-release.json").write_text(json.dumps(report,indent=2,ensure_ascii=False),encoding="utf-8")
print(json.dumps({key:report[key] for key in ["android","unit","deviceTests","lint","apk","sha256","preservedSourceFiles","userDatabaseUnchanged"]},ensure_ascii=False),flush=True)
