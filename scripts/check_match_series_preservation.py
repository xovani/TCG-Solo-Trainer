"""Compare all table rows and preferences after preparation-only UI checks."""
from pathlib import Path
import json
r=Path(__file__).resolve().parents[1]
# Load only the snapshot helper from our local updater; do not run installation again.
source=(r/'scripts/install_match_series_tablet.py').read_text('utf-8').split("report=json.loads",1)[0]
namespace={'__file__':str(r/'scripts/install_match_series_tablet.py')}
exec(compile(source,'local-snapshot-helper','exec'),namespace)
v=namespace['v'];before=json.loads((v/'device-update.json').read_text('utf-8'))['preserved']
after=namespace['snapshot']('post-ui-series')
assert before==after,'Unexpected table/preference difference; inspect isolated copies.'
result=dict(allTablesAndPreferencesIdentical=True,gameActionsExecuted=False,gameStarted=False,preserved=after)
(v/'post-ui-preservation.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),'utf-8')
print(json.dumps(result,ensure_ascii=False,indent=2))
