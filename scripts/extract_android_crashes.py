import os,subprocess,re
adb=os.path.join(os.environ['USERPROFILE'],'AndroidDev','platform-tools','adb.exe')
s=subprocess.run([adb,'logcat','-b','crash','-d','-v','threadtime'],capture_output=True,encoding='utf-8',errors='replace').stdout.splitlines()
starts=[i for i,x in enumerate(s) if 'FATAL EXCEPTION' in x]
print("RECORDED CRASHES",len(starts))
for st in starts[-4:]:
 print('\n'+'='*70)
 for line in s[st:st+31]:print(line[:230])
