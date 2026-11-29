import subprocess,xml.etree.ElementTree as ET,os
adb=os.path.join(os.environ['USERPROFILE'],'AndroidDev','platform-tools','adb.exe')
dev='TABLET_SERIAL'
def run(*args):
 x=subprocess.run([adb,'-s',dev,*args],capture_output=True,text=True,encoding='utf-8',errors='replace',timeout=30)
 if x.returncode: print('CMD FAILED',args,x.stderr[:300])
 return x.stdout
print(run('shell','uiautomator','dump','/sdcard/window.xml').strip())
raw=run('shell','cat','/sdcard/window.xml')
p=ET.fromstring(raw)
for node in p.iter('node'):
 x=node.attrib
 if x.get('text') or x.get('content-desc'):
  print((' '.join([x.get('text','')[:90],x.get('content-desc','')[:60],x.get('bounds',''),str(x.get('clickable'))])).encode('ascii','xmlcharrefreplace').decode('ascii'))
