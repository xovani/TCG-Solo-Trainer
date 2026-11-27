from pathlib import Path
import os,subprocess
root=Path(__file__).resolve().parents[1]
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
testapk=root/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
assert testapk.is_file()
device=[adb,'-s','DEVICE_SERIAL']
x=subprocess.run(device+['install','-r',str(testapk)],capture_output=True,text=True,encoding='utf-8',errors='replace',timeout=120)
print('TEST APK INSTALL',x.returncode,x.stdout[:400],x.stderr[:400],flush=True)
assert x.returncode==0 and 'Success' in x.stdout
args=device+['shell','am','instrument','-w','-e','class','br.com.solotrainer.CardArtworkDeviceTest#everyBundledPrintingDecodesOfflineInNativeAndroid','br.com.solotrainer.test/androidx.test.runner.AndroidJUnitRunner']
r=subprocess.run(args,capture_output=True,encoding='utf-8',errors='replace',timeout=240)
out=root/'artifacts/audits/tablet-0214-artwork-instrumentation.txt'
out.write_text(r.stdout+'\nSTDERR\n'+r.stderr,encoding='utf-8')
print('INSTRUMENT',r.returncode, r.stdout[-4000:].encode('ascii','xmlcharrefreplace').decode('ascii'),r.stderr[:500],flush=True)
assert r.returncode==0 and 'OK (1 test)' in r.stdout,(r.stdout[-3000:],r.stderr)
