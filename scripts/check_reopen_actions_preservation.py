"""Check all real game data; only the active foreground clock may differ."""
from pathlib import Path
import json,sqlite3
r=Path(__file__).resolve().parents[1]
source=(r/'scripts/install_reopen_actions_tablet.py').read_text('utf-8').split('report=json.loads',1)[0]
ns={'__file__':str(r/'scripts/install_reopen_actions_tablet.py')};exec(compile(source,'local-snapshot-helper','exec'),ns)
v=ns['v'];after=ns['snapshot']('post-ui-reopen');before=json.loads((v/'device-update.json').read_text('utf-8'))['preserved']
assert before['preferences']==after['preferences']
for name,info in before['tables'].items():
 if name!='sessions':assert info==after['tables'][name],name
assert before['tables']['sessions']['rows']==after['tables']['sessions']['rows']
def sessions(folder):
 with sqlite3.connect((folder/'databases/solo-trainer.db').resolve().as_uri()+'?mode=ro',uri=True) as db:
  db.row_factory=sqlite3.Row;return {row['id']:dict(row) for row in db.execute('SELECT * FROM sessions')}
a=sessions(v/'pre-install-reopen');b=sessions(v/'post-ui-reopen');assert a.keys()==b.keys();changed=[]
for id,old in a.items():
 new=b[id];p=json.loads(old.pop('payload'));q=json.loads(new.pop('payload'));assert old==new,id
 c=p.pop('matchClock',None);d=q.pop('matchClock',None);assert p==q,'Game data changed: '+id
 if c!=d:changed.append(id)
assert len(changed)<=1
result=dict(allGameDataPreserved=True,allOtherTablesAndPreferencesIdentical=True,onlyClockMetadataChanged=bool(changed),clockSessionsChanged=len(changed),sessions=len(a),gameActionsExecuted=False)
(v/'post-ui-preservation.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),'utf-8');print(json.dumps(result))
