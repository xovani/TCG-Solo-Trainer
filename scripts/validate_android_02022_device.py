"""Focused, non-destructive S23 validation; never launches real sessions or clears data."""
from pathlib import Path
import os, subprocess, json, time, traceback
ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "artifacts/validation/s23-android-layout"
ADB = str(Path(os.environ["USERPROFILE"]) / "AndroidDev/platform-tools/adb.exe")
SERIAL = "DEVICE_SERIAL"
REPORT = {"device": SERIAL, "testsUseSyntheticBoards": True, "roomOpenedByTests": False}
def adb(*args, binary=False, timeout=180):
    value = subprocess.run([ADB, "-s", SERIAL, *args], stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=timeout)
    if value.returncode: raise RuntimeError(value.stderr.decode(errors="replace") or value.stdout.decode(errors="replace"))
    return value.stdout if binary else value.stdout.decode("utf-8", errors="replace")
def run_tests(label, classes, count):
    result = adb("shell", "am", "instrument", "-w", "-r", "-e", "class", classes,
        "br.com.solotrainer.test/androidx.test.runner.AndroidJUnitRunner", timeout=240)
    (OUT / ("instrument-" + label + ".log")).write_text(result, encoding="utf-8")
    if f"OK ({count} tests)" not in result: raise RuntimeError("Device test failure: " + label + "; inspect instrument log")
    REPORT[label] = {"tests": count, "passed": True}
try:
    adb("shell", "settings", "put", "global", "stay_on_while_plugged_in", "2")
    REPORT["installApp"] = adb("install", "-r", str(ROOT / "app/build/outputs/apk/debug/app-debug.apk")).strip()
    REPORT["installTest"] = adb("install", "-r", str(ROOT / "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk")).strip()
    package = adb("shell", "dumpsys", "package", "br.com.solotrainer")
    assert "versionName=0.20.22" in package and "versionCode=53" in package
    REPORT["installedVersion"] = "0.20.22/53"
    adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
    adb("shell", "settings", "put", "system", "user_rotation", "1")
    time.sleep(2)
    run_tests("landscape", "br.com.solotrainer.AndroidPhoneDeviceTest", 5)
    (OUT / "after-landscape.png").write_bytes(adb("exec-out", "run-as", "br.com.solotrainer", "cat", "cache/phone-layout-landscape.png", binary=True))
    adb("shell", "settings", "put", "system", "user_rotation", "0")
    time.sleep(2)
    cls = "br.com.solotrainer.AndroidPhoneDeviceTest"
    run_tests("portrait", cls + "#phoneBoardAndControlsNeverOverlap," + cls + "#largerFontsKeepControlsReachable", 2)
    (OUT / "after-portrait.png").write_bytes(adb("exec-out", "run-as", "br.com.solotrainer", "cat", "cache/phone-layout-portrait.png", binary=True))
    REPORT["defaultSpeechService"] = adb("shell", "settings", "get", "secure", "tts_default_synth").strip()
    REPORT["passed"] = True
except Exception as exc:
    REPORT["passed"] = False
    REPORT["error"] = str(exc)
    traceback.print_exc()
    try: (OUT / "failed-test-screen.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True))
    except Exception: pass
finally:
    try:
        original = json.loads((OUT / "original-orientation.json").read_text())
        for key, value in original.items(): adb("shell", "settings", "put", "system", key, value)
        awake = json.loads((OUT / "original-stay-awake.json").read_text())
        adb("shell", "settings", "put", "global", "stay_on_while_plugged_in", awake["stay_on_while_plugged_in"])
        REPORT["temporarySettingsRestored"] = True
        (OUT / "tts-logcat.log").write_text(adb("logcat", "-d", "-t", "600", "-v", "threadtime", "-s", "TextToSpeech"), encoding="utf-8")
    except Exception as exc: REPORT["restoreError"] = str(exc)
    (OUT / "device-results.json").write_text(json.dumps(REPORT, indent=2, ensure_ascii=False), encoding="utf-8")
print(json.dumps(REPORT, ensure_ascii=False), flush=True)
raise SystemExit(0 if REPORT.get("passed") else 1)
