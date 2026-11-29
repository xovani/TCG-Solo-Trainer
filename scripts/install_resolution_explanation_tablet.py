"""Authorized in-place tablet update. Compare data; never execute a game move."""
from pathlib import Path
import subprocess,tarfile,io,sqlite3,json,hashlib,time,re
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/resolution-explanation';adb=Path.home()/'AndroidDev/platform-tools/adb.exe';serial='TABLET_SERIAL'
def call(*args):return subprocess.check_output([str(adb),'-s',serial,*args])
def snapshot(label):
 raw=call('exec-out','run-as','br.com.solotrainer','tar','-cf','-','databases','files/datastore')
 folder=v/label;folder.mkdir(exist_ok=False);(folder/'data.tar').write_bytes(raw)
 with tarfile.open(fileobj=io.BytesIO(raw)) as z:
  for m in z.getmembers():
   path=Path(m.name)
   if m.isfile() and not path.is_absolute() and '..' not in path.parts:
    out=folder/path;out.parent.mkdir(exist_ok=True,parents=True);out.write_bytes(z.extractfile(m).read())
 result={'tables':{},'preferences':{}}
 with sqlite3.connect((folder.resolve()/'databases/solo-trainer.db').as_uri()+'?mode=ro',uri=True) as db:
  assert db.execute('PRAGMA quick_check').fetchone()[0]=='ok'
  for table, in db.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'"):
   rows=db.execute('SELECT * FROM "'+table.replace('"','""')+'"').fetchall()
   result['tables'][table]=dict(rows=len(rows),sha256=hashlib.sha256(json.dumps(sorted(rows,key=repr),ensure_ascii=False,default=str).encode('utf-8')).hexdigest())
 for p in (folder/'files/datastore').rglob('*'):
  if p.is_file():result['preferences'][p.relative_to(folder/'files/datastore').as_posix()]=hashlib.sha256(p.read_bytes()).hexdigest()
 return result
report=json.loads((v/'release.json').read_text('utf-8'));apk=r/report['apk']['path'];assert hashlib.sha256(apk.read_bytes()).hexdigest()==report['apk']['sha256']
package=call('shell','dumpsys','package','br.com.solotrainer').decode('utf-8','replace');oldCode=int(re.search(r'versionCode=(\d+)',package).group(1));assert oldCode<=72
before=snapshot('pre-install-explanation')
install=call('install','-r',str(apk)).decode('utf-8','replace');assert 'Success' in install,install
call('shell','am','start','-n','br.com.solotrainer/.MainActivity');time.sleep(3)
after=snapshot('post-install-explanation')
assert before==after,'Data changed; inspect copies before further interaction.'
windows=call('shell','dumpsys','window').decode('utf-8','replace')
flags=[line.strip() for line in windows.splitlines() if ('mHoldScreenWindow=' in line or 'mCurrentFocus=' in line) and 'br.com.solotrainer' in line]
result=dict(device=serial,model='Tab S7 FE / SM-T735',version='0.20.41',versionCode=72,previousVersionCode=oldCode,install=install.strip(),tablesAndPreferencesIdentical=True,preserved=before,windowEvidence=flags,gameActionsExecuted=False,clockTestNavigationOnly=True,uninstalled=False)
(v/'device-update.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),'utf-8')
print(json.dumps(result,ensure_ascii=False,indent=2),flush=True)
