"""Read-only build verification and separate candidate/evidence archiving; run with Windows python.

Requires a successful full testDebugUnitTest + assembleDebug/AndroidTest + lintDebug.
Never connects to a device, removes files, or overwrites a prior release.
"""
from pathlib import Path
import hashlib
import json
import os
import shutil
import subprocess
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[1]
RELEASES = ROOT / "artifacts/releases"
PREFIX = "solo-trainer-0.20.0"
EXPECTED_CERT = "832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc"


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()


def main():
    baseline_path = ROOT / "artifacts/audits/before-stage67-20261017-190010.json"
    baseline = json.loads(baseline_path.read_text(encoding="utf-8"))
    assert sha(ROOT / baseline["backup"]) == baseline["sha256"]
    missing = [p for p in baseline["files"] if not (ROOT / p).is_file()]
    assert not missing, missing
    changed = [p for p, h in baseline["files"].items() if sha(ROOT / p) != h]
    protected = [p for p in baseline["files"] if p.startswith((
        "app/src/main/java/br/com/solotrainer/domain/", "app/src/main/java/br/com/solotrainer/data/",
        "app/src/main/assets/", "app/src/test/", "app/src/androidTest/", "app/schemas/", "artifacts/releases/"))
        or p in (".android/debug.keystore", "app/src/main/AndroidManifest.xml", "app/src/main/java/br/com/solotrainer/ui/Theme.kt")]
    assert not set(changed).intersection(protected), "Engine/schema/signature/previous release changed"
    assert sha(ROOT / "artifacts/releases/solo-trainer-0.19.0-debug.apk") == "5C86E8E6D05B0FA25BC7B4EDF3C6774D1879C7554E380E72B5D806F3A09E5D93"
    suites = [ET.parse(p).getroot() for p in (ROOT / "app/build/test-results/testDebugUnitTest").glob("TEST-*.xml")]
    totals = {key: sum(int(s.get(key, "0")) for s in suites) for key in ("tests", "failures", "errors", "skipped")}
    assert totals["tests"] >= 434 and not (totals["failures"] + totals["errors"] + totals["skipped"]), totals
    lint_file = ROOT / "app/build/reports/lint-results-debug.xml"
    issues = ET.parse(lint_file).getroot().findall("issue")
    lint = {severity: sum(i.get("severity") == severity for i in issues) for severity in ("Fatal", "Error", "Warning")}
    assert lint["Fatal"] + lint["Error"] == 0, lint
    apk = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
    test_apk = ROOT / "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
    assert apk.is_file() and test_apk.is_file()
    sdk = Path(os.environ["USERPROFILE"]) / "AndroidDev"
    environment = dict(os.environ, JAVA_HOME=str(sdk / "jdk-17"))
    signing = subprocess.check_output([str(sdk / "jdk-17/bin/java.exe"), "-jar", str(sdk / "build-tools/35.0.0/lib/apksigner.jar"), "verify", "--print-certs", str(apk)], env=environment, text=True)
    assert EXPECTED_CERT in signing.lower(), signing
    badging = subprocess.check_output([str(sdk / "build-tools/35.0.0/aapt.exe"), "dump", "badging", str(apk)], env=environment, text=True, encoding="utf-8")
    assert "name='br.com.solotrainer'" in badging and "versionCode='30'" in badging and "versionName='0.20.0'" in badging
    assert "sdkVersion:'26'" in badging
    with zipfile.ZipFile(apk) as archive:
        library = json.loads(archive.read("assets/presets/deck-library.json"))
        refs = json.loads(archive.read("assets/" + library["references"]))
        assert len(library["decks"]) == 4 and len(refs) == 98 and all(r.get("portuguese") for r in refs)
        for deck in library["decks"]:
            assert "assets/" + deck["asset"] in archive.namelist()
    # Copy only after all assertions. Exclusive creation protects earlier artifacts.
    for source, name in ((apk, PREFIX + "-debug.apk"), (test_apk, PREFIX + "-androidTest.apk")):
        target = RELEASES / name
        if target.exists():
            assert sha(target) == sha(source), "Refusing to overwrite " + str(target)
        else:
            with source.open("rb") as incoming, target.open("xb") as outgoing:
                shutil.copyfileobj(incoming, outgoing)
    report = dict(versionName="0.20.0", versionCode=30, room=3, packageFormatVersion=1, effectSchemaVersion=1,
        tests=totals, suites=len(suites), lint=lint, decks=4, references=98, signerSHA256=EXPECTED_CERT,
        apk={"path": "artifacts/releases/" + PREFIX + "-debug.apk", "sha256": sha(apk)},
        androidTestAPK={"path": "artifacts/releases/" + PREFIX + "-androidTest.apk", "sha256": sha(test_apk)},
        deviceInstallation="NOT AUTHORIZED / NOT PERFORMED", realDeviceValidation="PENDING",
        baseline=baseline_path.relative_to(ROOT).as_posix(), backupSHA256=baseline["sha256"],
        preservation={"missing": missing, "changed": changed, "protectedFilesUnchanged": len(protected)})
    destination = RELEASES / (PREFIX + "-validation.json")
    if not destination.exists():
        with destination.open("x", encoding="utf-8") as output:
            json.dump(report, output, indent=2, ensure_ascii=False)
    else:
        assert json.loads(destination.read_text(encoding="utf-8")) == report
    print(json.dumps(report, indent=2, ensure_ascii=True))


if __name__ == "__main__":
    main()
