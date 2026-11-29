from pathlib import Path
import os,subprocess,re,hashlib
r=Path(__file__).resolve().parents[1]
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
apk=r/'app/build/outputs/apk/debug/app-debug.apk'
assert apk.is_file()
badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True)
assert "versionCode='45'" in badge and "versionName='0.20.14'" in badge,badge[:400]
signer=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(apk)],text=True)
assert '832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc' in signer.lower()
adb=str(sdk/'platform-tools/adb.exe')
serial='TABLET_SERIAL'
devices=subprocess.check_output([adb,'devices','-l'],text=True)
assert serial in devices and 'device' in devices
result=subprocess.run([adb,'-s',serial,'install','-r','-t',str(apk)],capture_output=True,text=True,timeout=120)
print('INSTALL',result.returncode,result.stdout,result.stderr)
assert result.returncode==0 and 'Success' in result.stdout
package=subprocess.check_output([adb,'-s',serial,'shell','dumpsys','package','br.com.solotrainer'],text=True)
assert 'versionCode=45' in package and 'versionName=0.20.14' in package
print('PRESERVED APP DATA; NEW VERSION 0.20.14 ON TABLET; APK SHA256',hashlib.sha256(apk.read_bytes()).hexdigest())
