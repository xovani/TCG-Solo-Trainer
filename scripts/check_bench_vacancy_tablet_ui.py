"""Read-only game validation: navigate and choose a UI position, never a game action."""
from pathlib import Path
import subprocess,xml.etree.ElementTree as ET,re,json
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/bench-vacancy';adb=Path.home()/'AndroidDev/platform-tools/adb.exe'
def call(*args):return subprocess.check_output([str(adb),'-s','TABLET_SERIAL',*args])
def screen(label):
 call('shell','uiautomator','dump','/sdcard/window.xml')
 raw=call('shell','cat','/sdcard/window.xml');(v/(label+'.xml')).write_bytes(raw)
 return ET.fromstring(raw)
def texts(tree):return [n.get('text','') for n in tree.iter('node') if n.get('text')]
def tapNode(n):
 x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds')));call('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
def tapText(tree,text):
 n=next(n for n in tree.iter('node') if n.get('text')==text);tapNode(n)
x=screen('ui-start')
if 'Continuar partida' in texts(x):tapText(x,'Continuar partida');x=screen('ui-open-session')
if 'Voltar à mesa' in texts(x):tapText(x,'Voltar à mesa');x=screen('ui-table')
assert 'Minha jogada' in texts(x),texts(x)
tapText(x,'Minha jogada');x=screen('ui-menu')
assert 'Posição para baixar Pokémon' in texts(x) and 'Primeira vaga' in texts(x) and 'Banco 4' in texts(x),texts(x)
tapText(x,'Pokémon');x=screen('ui-menu-pokemon')
tapText(x,'Banco 4');x=screen('ui-menu-position4')
assert any(t.startswith('Jogar ') and 'Banco 4' in t for t in texts(x)),texts(x)
tapText(x,'Voltar à mesa');x=screen('ui-before-vacant-tap')
tapText(x,'4');x=screen('ui-vacant-position4')
assert 'Baixar Pokémon · Banco 4' in texts(x),texts(x)
assert any(t.startswith('Jogar ') and 'Banco 4' in t for t in texts(x)),texts(x)
tapText(x,'Voltar à mesa');x=screen('ui-final-table')
assert any(t.startswith('Turno 26') for t in texts(x)),texts(x)
(v/'tablet-ui.json').write_text(json.dumps(dict(menuVerified=True,menuDestination='Banco 4',emptySlotTapVerified=True,basicChoicesDisplayed=True,realGameActionsExecuted=False,turn=26),ensure_ascii=False,indent=2),'utf-8')
print('Interface verificada pelo menu e pelo toque no Banco4. Nenhuma jogada executada.')
