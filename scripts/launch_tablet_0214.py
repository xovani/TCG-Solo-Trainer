import subprocess,os,time
from pathlib import Path
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
args=[adb,'-s','TABLET_SERIAL']
p=subprocess.run(args+['shell','am','start','-n','br.com.solotrainer/.MainActivity'],capture_output=True,text=True,encoding='utf-8',errors='replace',timeout=30)
print('START',p.returncode,p.stdout[:1000],p.stderr[:1000])
time.sleep(2)
