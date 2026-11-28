"""Reopen the actual pending sheet without executing any game action."""
from pathlib import Path
import subprocess,xml.etree.ElementTree as ET,re,json
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/reopen-actions';a=Path.home()/'AndroidDev/platform-tools/adb.exe'
def adb(*args):return subprocess.check_output([str(a),'-s','DEVICE_SERIAL',*args])
def screen(label):
 adb('shell','uiautomator','dump','/sdcard/window.xml');raw=adb('shell','cat','/sdcard/window.xml');(v/(label+'.xml')).write_bytes(raw);return ET.fromstring(raw)
def texts(x):return [n.get('text') for n in x.iter('node') if n.get('text')]
def tap(x,t):
 n=next(n for n in x.iter('node') if n.get('text')==t);b=list(map(int,re.findall(r'\d+',n.get('bounds'))));adb('shell','input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2))
x=screen('installed-home');tap(x,'Continuar partida');x=screen('installed-pending-table')
tap(x,'Resolver ação');x=screen('installed-pending-actions')
assert '0 ações' not in texts(x),texts(x)
choices=[t for t in texts(x) if t.startswith('Traga ') or t.startswith('Trazer ') or t.startswith('Confirmar escolha do efeito') or 'como Ativo' in t]
assert choices,texts(x)
tap(x,'Voltar à mesa');x=screen('closed-pending-actions')
# Reproduce the old stale-Pokemon filter via the human card's own action button.
tap(x,'Ações');x=screen('focused-pending-actions')
assert '0 ações' not in texts(x) and all(t in texts(x) for t in choices),texts(x)
tap(x,'Voltar à mesa');x=screen('closed-focused-actions');tap(x,'Resolver ação');x=screen('reopened-pending-actions')
assert '0 ações' not in texts(x) and all(t in texts(x) for t in choices),texts(x)
(v/'reopened-actions.png').write_bytes(adb('exec-out','screencap','-p'))
tap(x,'Voltar à mesa');x=screen('pending-table-final');tap(x,'Sair da mesa');x=screen('pending-home-final')
assert 'Continuar partida' in texts(x),texts(x)
(v/'tablet-ui.json').write_text(json.dumps(dict(device='DEVICE_SERIAL',pendingTargetsVisible=True,pokemonFocusReopenVerified=True,sameTargetsAfterReopen=True,targetCount=len(choices),gameActionsExecuted=False,leftOnHome=True),ensure_ascii=False,indent=2),'utf-8')
print('Alvos pendentes visíveis após reabrir. Nenhuma ação executada; partida pausada.')
