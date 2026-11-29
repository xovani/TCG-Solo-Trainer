"""Navigate only: compare table layout and clock pause without playing the real game."""
from pathlib import Path
import subprocess,xml.etree.ElementTree as ET,json,re,time,sqlite3
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/layout-clock';adb=Path.home()/'AndroidDev/platform-tools/adb.exe'
def call(*args):return subprocess.check_output([str(adb),'-s','TABLET_SERIAL',*args])
def screen(label):
 call('shell','uiautomator','dump','/sdcard/window.xml');raw=call('shell','cat','/sdcard/window.xml');(v/(label+'.xml')).write_bytes(raw);return ET.fromstring(raw)
def nodes(x):return [n for n in x.iter('node') if n.get('text')]
def texts(x):return [n.get('text') for n in nodes(x)]
def bounds(n):return list(map(int,re.findall(r'\d+',n.get('bounds'))))
def tap(x,text):
 n=next(n for n in nodes(x) if n.get('text')==text);x1,y1,x2,y2=bounds(n);call('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
x=screen('ui-initial')
if 'Continuar partida' in texts(x):tap(x,'Continuar partida');x=screen('ui-table-after')
assert any('⏱' in t for t in texts(x)),texts(x)
assert 'Pokémon TCG Solo Trainer' in texts(x),texts(x)
(v/'android-after.png').write_bytes(call('exec-out','screencap','-p'))
main=next(n for n in nodes(x) if n.get('text')=='Minha jogada')
parents={c:p for p in x.iter() for c in p}
button=parents[main]
while button.get('clickable')!='true' and button in parents:button=parents[button]
controlTop=bounds(button)[1]
footers=[n for n in nodes(x) if n.get('text','').startswith('Descarte ') and 'Zona Perdida' in n.get('text','')]
assert len(footers)>=2 and all(bounds(n)[3]<=controlTop for n in footers),[(n.get('text'),bounds(n),controlTop) for n in footers]
clock=next(t for t in texts(x) if '⏱' in t);tap(x,clock);x=screen('ui-clock-explanation')
assert 'Cronômetro do treino' in texts(x);tap(x,'Entendi');x=screen('ui-table-ready')
tool=next((n for n in x.iter('node') if n.get('content-desc','').startswith('Imagem de Balão de Ar') and bounds(n)[3]>bounds(n)[1]),None)
if tool is not None:
 x1,y1,x2,y2=bounds(tool);call('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));x=screen('ui-tool-popup')
 assert 'Fechar' in texts(x);tap(x,'Fechar');x=screen('ui-tool-returned')
# Inspect details without choosing any move.
detail=next(t for t in texts(x) if t.startswith('Detalhes, anexos'))
tap(x,detail);x=screen('ui-table-details');call('shell','input','keyevent','4');x=screen('ui-table-returned')
exitText=next(t for t in texts(x) if t in ['Sair','Sair da mesa']);tap(x,exitText);x=screen('ui-home-paused')
assert 'Continuar partida' in texts(x)
(v/'tablet-ui.json').write_text(json.dumps(dict(bothBoardFootersVisible=True,controlsTop=controlTop,footerBounds=[bounds(n) for n in footers],clockVisible=True,clockExplanationVerified=True,detailsAccessible=True,leftOnHomeToPauseClock=True,gameActionsExecuted=False),ensure_ascii=False,indent=2),'utf-8')
print('Duas mesas completas acima da barra; relógio, explicação e detalhes conferidos. Nenhuma jogada executada; relógio pausado no início.')
