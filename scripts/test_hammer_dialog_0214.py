import subprocess,time,os,xml.etree.ElementTree as ET,re
from pathlib import Path
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
args=[adb,'-s','TABLET_SERIAL']
def run(*a):
 r=subprocess.run(args+list(a),capture_output=True,encoding='utf-8',errors='replace',timeout=30)
 if r.returncode:raise Exception(r.stderr[:300])
 return r.stdout
def nodes():
 run('shell','uiautomator','dump','/sdcard/window.xml')
 return [n.attrib for n in ET.fromstring(run('shell','cat','/sdcard/window.xml')).iter('node')]
def tap(value):
 matches=[n for n in nodes() if value.casefold() in n.get('text','').casefold()]
 assert matches,value
 b=list(map(int,re.findall(r'\d+',matches[0]['bounds'])))
 run('shell','input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2))
 time.sleep(1.2)
 print('TAPPED',value)
run('logcat','-c')
tap('Jogar moeda do Martelo')
for n in nodes():
 txt=n.get('text','')
 if txt and any(word in txt.casefold() for word in ['moeda','martelo','jogar','voltar','cara','coroa','cancelar','resolv']):
  print(txt.encode('ascii','xmlcharrefreplace').decode('ascii')[:150],n.get('bounds'))
logs=run('logcat','-d','-v','threadtime','-t','4000')
p=Path(__file__).resolve().parents[1]/'artifacts/audits/tablet-0214-hammer-dialog.log'
p.write_text(logs,encoding='utf-8')
print('HAS_FATAL','FATAL EXCEPTION' in logs)
