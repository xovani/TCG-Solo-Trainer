from pathlib import Path
import subprocess,os,datetime,hashlib
r=Path(__file__).resolve().parents[1]
out=r/'artifacts/device-backups';out.mkdir(parents=True,exist_ok=True)
adb=Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe'
cmd=[str(adb),'exec-out','run-as','br.com.solotrainer','tar','-cf','-','files','databases','shared_prefs']
result=subprocess.run(cmd,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=85)
if result.returncode!=0:
 print('BACKUP FAILED',result.returncode,result.stderr.decode(errors='replace')[:2500])
else:
 target=out/('tablet-pre-testing-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.tar')
 target.write_bytes(result.stdout)
 print('BACKUP',target,len(result.stdout),'SHA256',hashlib.sha256(result.stdout).hexdigest())
