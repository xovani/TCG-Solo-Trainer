from pathlib import Path
import subprocess,os,json
root=Path(__file__).resolve().parents[1]
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
pre=[adb,'-s','DEVICE_SERIAL']
apk=root/'artifacts/releases/solo-trainer-0.20.16.apk'
testapk=root/'artifacts/releases/solo-trainer-0.20.16-androidTest.apk'
for kind,path in [('APP',apk),('TEST',testapk)]:
 cmd=pre+['install','-r',str(path)]
 x=subprocess.run(cmd,capture_output=True,encoding='utf-8',errors='replace',timeout=170)
 print(kind,'EXIT',x.returncode,x.stdout.strip(),x.stderr.strip(),flush=True)
 assert x.returncode==0 and 'Success' in x.stdout
version=subprocess.run(pre+['shell','dumpsys','package','br.com.solotrainer'],capture_output=True,encoding='utf-8',errors='replace',timeout=30).stdout
assert 'versionCode=47' in version and 'versionName=0.20.16' in version
print('INSTALLED 0.20.16 CODE 47, previous data untouched',flush=True)
