from pathlib import Path
r=Path(__file__).resolve().parents[1]/'app/src/androidTest/java'
for p in r.rglob('CardArtworkDeviceTest.kt'):
 print(p)
 print(p.read_text(encoding='utf-8')[:3900])
