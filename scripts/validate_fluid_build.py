from pathlib import Path
from xml.etree import ElementTree as ET
import json
ROOT=Path(__file__).resolve().parents[1]
files=list((ROOT/'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml'))
assert files, 'No unit test XMLs found'
totals={k:0 for k in ('tests','skipped','failures','errors')}
for file in files:
    suite=ET.parse(file).getroot()
    for k in totals: totals[k]+=int(suite.get(k,'0'))
assert totals['failures']==0 and totals['errors']==0 and totals['skipped']==0,totals
assert totals['tests']>=546,totals
apk=ROOT/'app/build/outputs/apk/debug/app-debug.apk'
assert apk.exists(), 'APK missing'
gradle=(ROOT/'app/build.gradle.kts').read_text(encoding='utf-8')
assert 'versionCode = 38' in gradle and 'versionName = "0.20.7"' in gradle
print(json.dumps({'unitSuites':len(files),'unit':totals,'apkBytes':apk.stat().st_size},ensure_ascii=False))
