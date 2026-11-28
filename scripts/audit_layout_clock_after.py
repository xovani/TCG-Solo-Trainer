"""Authorized in-place tablet update. Compare data; never execute a game move."""
from pathlib import Path
import subprocess,tarfile,io,sqlite3,json,hashlib,time,re
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/layout-clock';adb=Path.home()/'AndroidDev/platform-tools/adb.exe';serial='DEVICE_SERIAL'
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

result=snapshot('post-ui-check')
baseline=v/'post-install-names/databases/solo-trainer.db'
current=v/'post-ui-check/databases/solo-trainer.db'
def content(p):
 with sqlite3.connect(p.resolve().as_uri()+'?mode=ro',uri=True) as db:
  sessions={key:json.loads(raw) for key,raw in db.execute('select id,payload from sessions')}
 return sessions
old=content(baseline);new=content(current)
assert old.keys()==new.keys()
clocks={}
for key in old:
 expected=old[key];actual=new[key].copy();clock=actual.pop('matchClock',None);expected.pop('matchClock',None)
 assert expected==actual,'Something besides clock metadata changed: '+key
 clocks[key]=clock
before=json.loads((v/'device-update.json').read_text('utf-8'))['preserved']
for table,record in before['tables'].items():
 if table!='sessions':assert result['tables'][table]==record,table
assert result['preferences']==before['preferences']
(v/'post-ui-preservation.json').write_text(json.dumps(dict(nonClockSessionDataIdentical=True,otherTablesAndPreferencesIdentical=True,clockMetadata=clocks,gameActionsExecuted=False),ensure_ascii=False,indent=2),'utf-8')
print('Cartas, snapshots, histórico, posições, decks e preferências preservados; apenas matchClock foi acrescentado.')
