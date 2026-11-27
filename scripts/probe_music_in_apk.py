from pathlib import Path
import zipfile,hashlib
r=Path(__file__).resolve().parents[1]
apk=r/'app/build/outputs/apk/debug/app-debug.apk'
with zipfile.ZipFile(apk) as z:
 for f in z.namelist():
  if 'music' in f.lower() or 'funk' in f.lower():
   print(f,len(z.read(f)),hashlib.sha256(z.read(f)).hexdigest())
