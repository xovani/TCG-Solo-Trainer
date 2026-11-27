from pathlib import Path
import subprocess,os
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
log=subprocess.run([adb,'-s','DEVICE_SERIAL','logcat','-d','-v','threadtime','-t','45000'],capture_output=True,encoding='utf-8',errors='replace',timeout=40).stdout
lines=log.splitlines()
hits=[i for i,l in enumerate(lines) if ' 9651 ' in l and (' E ' in l or ' F ' in l or 'Exception' in l or 'Error' in l or 'fatal' in l.lower())]
for i in hits[-25:]:
 print('----',i)
 print('\n'.join(lines[max(0,i-1):i+8]).encode('ascii','xmlcharrefreplace').decode('ascii')[:1400])
print('hitcount',len(hits),'total',len(lines))
