from pathlib import Path
import subprocess,os
root=Path(__file__).resolve().parents[1]
adb=str(Path(os.environ['USERPROFILE'])/'AndroidDev/platform-tools/adb.exe')
pre=[adb,'-s','DEVICE_SERIAL']
tests=[
'br.com.solotrainer.FourDeckReadinessDeviceTest#allFourDecksAreNativePlayableWithBotActionsAndPortugueseReferences',
'br.com.solotrainer.CardArtworkDeviceTest#everyBundledPrintingDecodesOfflineInNativeAndroid']
for index,fixture in enumerate(tests,1):
 cmd=pre+['shell','am','instrument','-w','-e','class',fixture,'br.com.solotrainer.test/androidx.test.runner.AndroidJUnitRunner']
 x=subprocess.run(cmd,capture_output=True,encoding='utf-8',errors='replace',timeout=220)
 out=root/'artifacts/audits'/f'tablet-0216-instrumentation-{index}.txt'
 out.parent.mkdir(exist_ok=True,parents=True)
 out.write_text(x.stdout+'\nSTDERR:\n'+x.stderr,encoding='utf-8')
 print(index,fixture,'RETURN',x.returncode,'TAIL',x.stdout[-1700:].encode('ascii','xmlcharrefreplace').decode('ascii'),'LOG',out,flush=True)
 assert x.returncode==0 and 'OK (1 test)' in x.stdout,(x.stdout[-2000:],x.stderr)
print('ANDROID 2/2 TESTS PASSED',flush=True)
