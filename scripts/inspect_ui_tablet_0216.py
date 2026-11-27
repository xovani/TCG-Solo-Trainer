import os,subprocess,time,xml.etree.ElementTree as ET
from pathlib import Path
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
pre=[adb,'-s','DEVICE_SERIAL']
def run(*a):
 p=subprocess.run(pre+list(a),capture_output=True,encoding='utf-8',errors='replace',timeout=40)
 if p.returncode:raise Exception((a,p.stderr[:400]))
 return p.stdout
print('START',run('shell','am','start','-n','br.com.solotrainer/.MainActivity').strip())
time.sleep(1.5)
def snap(label):
 run('shell','uiautomator','dump','/sdcard/window.xml')
 doc=ET.fromstring(run('shell','cat','/sdcard/window.xml'))
 entries=[]
 for node in doc.iter('node'):
  a=node.attrib
  if a.get('text') or a.get('content-desc'):
   entries.append((a.get('text',''),a.get('content-desc',''),a.get('bounds','')))
 print('SCREEN',label,'NODES',len(entries))
 for text,desc,bounds in entries[:100]:
  v=(text or desc).encode('ascii','xmlcharrefreplace').decode('ascii')
  print(v[:95],bounds)
 return entries
snap('HOME')
