"""Authorized in-place tablet update. Compare data; never execute a game move."""
from pathlib import Path
import subprocess,tarfile,io,sqlite3,json,hashlib,time,re
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/bench-vacancy';adb=Path.home()/'AndroidDev/platform-tools/adb.exe';serial='DEVICE_SERIAL'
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

before=json.loads((v/'device-update.json').read_text('utf-8'))['preserved']
after=snapshot('post-ui-complete')
assert before==after,'Data changed during UI navigation; inspect copies.'
ui=json.loads((v/'tablet-ui.json').read_text('utf-8'));ui['tablesAndPreferencesIdenticalAfterNavigation']=True
(v/'tablet-ui.json').write_text(json.dumps(ui,ensure_ascii=False,indent=2),'utf-8')
report=json.loads((v/'release.json').read_text('utf-8'))
report.update(deviceInstalled=True,device='Tab S7 FE / SM-T735',previousVersionCode=64,realGameActionsExecuted=False,tablesAndPreferencesIdentical=True,menuAndVacancyUiVerified=True)
(v/'release.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf-8')
print('Dados da partida e preferências idênticos após a navegação de conferência.')
