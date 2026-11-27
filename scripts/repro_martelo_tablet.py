import os,subprocess,time
from pathlib import Path
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
device='DEVICE_SERIAL'
prefix=[adb,'-s',device]
subprocess.run(prefix+['logcat','-c'],check=True,timeout=15)
subprocess.run(prefix+['shell','input','tap','620','1240'],check=True,timeout=15)
time.sleep(2)
logs=subprocess.run(prefix+['logcat','-d','-v','threadtime','-t','6000'],capture_output=True,encoding='utf-8',errors='replace',timeout=30).stdout
destination=Path(__file__).resolve().parents[1]/'artifacts/audits/repro-crash-martelo-02013.log'
destination.parent.mkdir(parents=True,exist_ok=True);destination.write_text(logs,encoding='utf-8')
tokens=('FATAL EXCEPTION','AndroidRuntime','Exception','Compose','solotrainer')
lines=logs.splitlines()
indices=[i for i,line in enumerate(lines) if 'FATAL EXCEPTION' in line or 'AndroidRuntime' in line]
if indices:
 start=max(0,indices[0]-4);end=min(len(lines),indices[0]+75)
 for line in lines[start:end]:print(line.encode('ascii','xmlcharrefreplace').decode('ascii')[:450])
else:
 print('NO FATAL FOUND; last app logs')
 for line in [l for l in lines if 'solotrainer' in l.lower()][-50:]:print(line.encode('ascii','xmlcharrefreplace').decode('ascii')[:450])
print('LOG SAVED',destination)
