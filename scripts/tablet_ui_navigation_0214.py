from pathlib import Path
import os,subprocess,re,time,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
pre=[adb,'-s','DEVICE_SERIAL']
def call(*args):
 r=subprocess.run(pre+list(args),capture_output=True,timeout=45,encoding='utf-8',errors='replace')
 if r.returncode:raise Exception(str(args)+r.stderr[:500])
 return r.stdout
def nodes():
 call('shell','uiautomator','dump','/sdcard/window.xml')
 t=ET.fromstring(call('shell','cat','/sdcard/window.xml'))
 return [n.attrib for n in t.iter('node')]
def tap(text):
 candidates=[n for n in nodes() if text.casefold() in n.get('text','').casefold()]
 if not candidates: print('NOT FOUND',text);return False
 n=candidates[0]; x1,y1,x2,y2=map(int,re.findall(r'\d+',n['bounds']))
 print('TAP',text,(x1+x2)//2,(y1+y2)//2)
 call('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
 time.sleep(1.3)
 return True
def report(label):
 print('---',label)
 x=nodes()
 for n in x:
  t=n.get('text','')
  if any(q in t.casefold() for q in ['resolver','moeda','martelo','outras resolu','jogada','voltar','a\u00e7\u00f5es','ciente','partida','encerrar','jogar']):
   print(t.encode('ascii','xmlcharrefreplace').decode('ascii')[:170],n.get('bounds'))
 print('TOTAL NODES',len(x))
call('logcat','-c')
report('home')
assert tap('Continuar partida')
report('partida')
if any('Resolver ação' in n.get('text','') for n in nodes()):
 assert tap('Resolver ação')
 report('resolver ação')
 if any('Jogar moeda do Martelo' in n.get('text','') for n in nodes()):
  assert tap('Jogar moeda do Martelo')
  report('dialogo da moeda do Martelo')
 if any('Outras resoluções e controles' in n.get('text','') for n in nodes()):
  assert tap('Outras resoluções e controles')
  report('outras resoluções')
raw=call('logcat','-d','-v','threadtime','-t','5500')
out=root/'artifacts/audits/tablet-0214-ui-navigation.log'
out.write_text(raw,encoding='utf-8')
fatal='FATAL EXCEPTION' in raw
print('FATAL',fatal,'LOG',out)
if fatal:
 at=raw.find('FATAL EXCEPTION')
 print(raw[at:at+4200].encode('ascii','xmlcharrefreplace').decode('ascii'))
