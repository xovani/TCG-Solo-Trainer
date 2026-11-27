import os,subprocess,time
from pathlib import Path
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
pre=[adb,'-s','DEVICE_SERIAL']
def exec(*a):
 p=subprocess.run(pre+list(a),capture_output=True,encoding='utf-8',errors='replace',timeout=35)
 print('CMD',a[:2],'CODE',p.returncode,'OUT',p.stdout[:350],flush=True)
 return p.stdout
exec('logcat','-c')
exec('shell','am','start','-n','br.com.solotrainer/.MainActivity')
time.sleep(3)
raw=exec('logcat','-d','-v','threadtime','-t','8000')
p=Path(__file__).resolve().parents[1]/'artifacts/audits/tablet-0216-startup-log.txt'
p.write_text(raw,encoding='utf-8')
lines=raw.splitlines()
ix=[i for i,l in enumerate(lines) if 'FATAL EXCEPTION' in l or 'AndroidRuntime' in l]
print('FATAL_LINES',len(ix))
if ix:
 for i in ix[:3]:print('\n'.join(lines[max(0,i-3):i+48]).encode('ascii','xmlcharrefreplace').decode('ascii')[:6000])
else:
 for s in [l for l in lines if 'solotrainer' in l.lower()][-50:]:print(s.encode('ascii','xmlcharrefreplace').decode('ascii')[:450])
exec('shell','dumpsys','activity','activities')
