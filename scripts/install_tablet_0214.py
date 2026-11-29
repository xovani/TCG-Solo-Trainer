import subprocess,os,hashlib,json
from pathlib import Path
p=Path(__file__).resolve().parents[1]
apk=p/'app/build/outputs/apk/debug/app-debug.apk'
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
device='TABLET_SERIAL'
r=subprocess.run([adb,'-s',device,'install','-r',str(apk)],capture_output=True,text=True,encoding='utf-8',errors='replace',timeout=180)
print('INSTALL EXIT',r.returncode,'STDOUT',r.stdout[:1500],'STDERR',r.stderr[:1500],flush=True)
assert r.returncode==0 and 'Success' in r.stdout,(r.stdout,r.stderr)
dump=subprocess.run([adb,'-s',device,'shell','dumpsys','package','br.com.solotrainer'],capture_output=True,text=True,encoding='utf-8',errors='replace',timeout=30).stdout
lines=[x.strip() for x in dump.splitlines() if 'versionCode=' in x or 'versionName=' in x]
assert any('versionCode=45' in x for x in lines),lines
assert any('versionName=0.20.14' in x for x in lines),lines
print('INSTALLED',lines[:4],flush=True)
