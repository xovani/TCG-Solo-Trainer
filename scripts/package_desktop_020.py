from pathlib import Path
import hashlib,json,zipfile,shutil,xml.etree.ElementTree as ET,subprocess,os
r=Path(__file__).resolve().parents[1]
version='0.2.0'
source=r/'desktop/build/compose/binaries/main/app/PokemonTCGSoloTrainerDesktop'
assert (source/'PokemonTCGSoloTrainerDesktop.exe').is_file()
assert (source/'runtime/bin/java.dll').is_file()
results={}
for name,folder in [('android','app/build/test-results/testDebugUnitTest'),('shared','shared/build/test-results/test'),('desktop','desktop/build/test-results/test')]:
 suites=[ET.parse(p).getroot() for p in (r/folder).glob('TEST-*.xml')]
 counts={key:sum(int(s.get(key,'0')) for s in suites) for key in ['tests','failures','errors','skipped']}
 assert counts['tests']>0 and not any(counts[k] for k in ['failures','errors','skipped']), (name,counts)
 results[name]=dict(suites=len(suites),**counts)
lint=ET.parse(r/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
assert not any(i.get('severity') in ['Error','Fatal'] for i in lint)
results['lintWarnings']=sum(i.get('severity')=='Warning' for i in lint)
# Preserve every pre-existing engine file, native assets, Android database and signing key.
backup=json.loads((r/'artifacts/validation/desktop-stages-4-7-backup.json').read_text())
assert hashlib.sha256((r/backup['path']).read_bytes()).hexdigest().lower()==backup['sha256'].lower()
with zipfile.ZipFile(r/backup['path']) as z:
 assert z.testzip() is None
 for name in z.namelist():
  if name.startswith(('shared/src/main/','app/src/main/assets/','app/src/main/res/raw/')) or name in ['app/src/main/java/br/com/solotrainer/data/TrainerDatabase.kt','.android/debug.keystore']:
   assert z.read(name)==(r/name).read_bytes(),f'Pre-existing rule/asset/database/signature changed: {name}'
results['preservedExistingEngineAssetsRoomKey']=True
files=[]
for p in sorted(source.rglob('*')):
 if p.is_file():files.append({'path':p.relative_to(source).as_posix(),'sha256':hashlib.sha256(p.read_bytes()).hexdigest().upper(),'bytes':p.stat().st_size})
manifest=json.dumps({'version':version,'files':files},ensure_ascii=False,indent=2)
# Unique release directory; never overwrite previously delivered packages.
out=r/'artifacts/releases'/('desktop-'+version)
out.mkdir(exist_ok=False)
archive=out/('solo-trainer-desktop-'+version+'-windows.zip')
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',manifest)
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Desktop 0.2.0\nExtraia TODO o ZIP. Abra PokemonTCGSoloTrainerDesktop.exe para usar portátil, ou Instalar.cmd para instalar somente para seu usuário.\nNão requer Java instalado. Banco em %LOCALAPPDATA%/PokemonTCGSoloTrainer/trainer-desktop.db.\nWindows 64 bits. Voz PT-BR instalada e Windows Media Player necessários somente para áudio.\nTransferência Android/Windows: Histórico/Partidas, arquivo .stsession. Ele inclui zonas privadas do BOT.\nConhecimento: Meus Decks > Central de Efeitos, .stknowledge. Sem API, ChatGPT ou scripts de efeitos.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=r/'desktop/build/compose/binaries/main/exe/PokemonTCGSoloTrainerDesktop-0.2.0.exe'
assert installer.is_file() and installer.stat().st_size>1000000
installer_out=out/'solo-trainer-desktop-0.2.0-installer.exe'
with installer_out.open('xb') as f:f.write(installer.read_bytes())
results['installer']={'path':str(installer_out.relative_to(r)),'sha256':hashlib.sha256(installer_out.read_bytes()).hexdigest().upper(),'bytes':installer_out.stat().st_size}
apk=r/'app/build/outputs/apk/debug/app-debug.apk';stable=r/'artifacts/releases/solo-trainer-0.20.16.apk'
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
java=sdk/'jdk-17/bin/java.exe';signer=sdk/'build-tools/35.0.0/lib/apksigner.jar'
def cert(p):
 output=subprocess.check_output([str(java),'-jar',str(signer),'verify','--print-certs',str(p)],text=True,encoding='utf-8')
 return next(line for line in output.splitlines() if 'SHA-256 digest:' in line)
assert cert(apk)==cert(stable)
badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True,encoding='utf-8',errors='replace')
assert "versionCode='48'" in badge and "versionName='0.20.17'" in badge
apkout=r/'artifacts/releases/solo-trainer-0.20.17.apk'
with apkout.open('xb') as f:f.write(apk.read_bytes())
results.update({'windowsVersion':version,'androidVersion':'0.20.17','androidCode':48,'backup':backup,'windows':{'path':str(archive.relative_to(r)),'sha256':hashlib.sha256(archive.read_bytes()).hexdigest().upper(),'bytes':archive.stat().st_size},'apk':{'path':str(apkout.relative_to(r)),'sha256':hashlib.sha256(apkout.read_bytes()).hexdigest().upper(),'bytes':apkout.stat().st_size,'signature':cert(apk)}})
(r/'artifacts/validation/desktop-stages-4-7.json').write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(results,ensure_ascii=False,indent=2))
