from pathlib import Path
import os,subprocess,sys,time,xml.etree.ElementTree as ET,re
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
device=['-s','TABLET_SERIAL']
def run(*args):return subprocess.run([adb,*device,*args],capture_output=True,encoding='utf-8',errors='replace',timeout=60)
def dump():
 run('shell','uiautomator','dump','/sdcard/solo_tcg_ui.xml')
 result=run('exec-out','cat','/sdcard/solo_tcg_ui.xml')
 text=result.stdout
 start=text.find('<?xml')
 if start<0:raise ValueError(text[:1200])
 root=ET.fromstring(text[start:])
 nodes=[]
 for n in root.iter('node'):
  t=n.get('text','').strip();desc=n.get('content-desc','').strip()
  if t or desc:
   nodes.append((t,desc,n.get('bounds'),n.get('clickable')))
 return nodes
action=sys.argv[1] if len(sys.argv)>1 else 'dump'
if action=='launch':
 print(run('shell','am','start','-n','br.com.solotrainer/.MainActivity').stdout)
 time.sleep(1.4)
if action=='tap':
 label=' '.join(sys.argv[2:])
 nodes=dump()
 matches=[n for n in nodes if n[0].lower()==label.lower() or n[1].lower()==label.lower()]
 if not matches:matches=[n for n in nodes if label.lower() in n[0].lower() or label.lower() in n[1].lower()]
 if not matches:raise ValueError('Button not visible: '+label+'; options: '+str(nodes[:60]))
 target=matches[0]
 coords=list(map(int,re.findall(r'\d+',target[2])))
 x=(coords[0]+coords[2])//2;y=(coords[1]+coords[3])//2
 print('TAPPING',target,'AT',x,y)
 print(run('shell','input','tap',str(x),str(y)).stdout)
 time.sleep(1.5)
for n in dump()[:95]:print((n[0] or n[1])[:115],n[2], 'click='+str(n[3]))
