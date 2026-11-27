import subprocess,os
adb=os.path.join(os.environ['USERPROFILE'],'AndroidDev','platform-tools','adb.exe')
subprocess.run([adb,'-s','DEVICE_SERIAL','shell','input','tap','1280','804'],check=True)
