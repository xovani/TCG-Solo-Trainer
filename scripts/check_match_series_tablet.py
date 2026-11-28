"""Check preparation only; do not start a game or change saved sessions."""
from pathlib import Path
import subprocess,xml.etree.ElementTree as ET,json,re,time
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/match-series';adb=Path.home()/'AndroidDev/platform-tools/adb.exe'
def call(*args):return subprocess.check_output([str(adb),'-s','DEVICE_SERIAL',*args])
def screen(label):
 call('shell','uiautomator','dump','/sdcard/window.xml');raw=call('shell','cat','/sdcard/window.xml');(v/(label+'.xml')).write_bytes(raw);return ET.fromstring(raw)
def nodes(x):return [n for n in x.iter('node') if n.get('text')]
def texts(x):return [n.get('text') for n in nodes(x)]
def tap(x,text):
 n=next(n for n in nodes(x) if n.get('text')==text);a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')));call('shell','input','tap',str((a+c)//2),str((b+d)//2))
def selected(x,text):
 parents={c:p for p in x.iter() for c in p}
 n=next(n for n in nodes(x) if n.get('text')==text)
 while n is not None:
  if n.get('checked')=='true' or n.get('selected')=='true':return True
  n=parents.get(n)
 return False
x=screen('ui-initial')
if 'Nova partida' not in texts(x) and 'Voltar ao início' in texts(x):
 tap(x,'Voltar ao início');x=screen('ui-home-before')
assert 'Nova partida' in texts(x),texts(x)

tap(x,'Nova partida');x=screen('ui-format-preparation')
assert 'MD1 · 30 minutos' in texts(x) and 'MD3 · 50 minutos' in texts(x),texts(x)
tap(x,'MD3 · 50 minutos');x=screen('ui-selected-md3')
assert selected(x,'MD3 · 50 minutos'),texts(x)
(v/'preparation-md3.png').write_bytes(call('exec-out','screencap','-p'))
tap(x,'MD1 · 30 minutos');x=screen('ui-selected-md1')
assert selected(x,'MD1 · 30 minutos'),texts(x)
# Use the application's HOME navigation, without creating a match.
home=next((t for t in texts(x) if t in ['Início','Voltar','Voltar ao início']),None)
if home:tap(x,home)
else:call('shell','input','keyevent','4')
x=screen('ui-home-final')
assert 'Nova partida' in texts(x),texts(x)
(v/'tablet-ui.json').write_text(json.dumps(dict(device='DEVICE_SERIAL',formatPreparationVerified=True,md1Selected=True,md3Selected=True,gameStarted=False,gameActionsExecuted=False,leftOnHome=True,physicalOvertimePlayed=False),ensure_ascii=False,indent=2),'utf-8')
print('MD1 e MD3 selecionáveis na preparação. Nenhuma partida iniciada ou jogada executada.')
