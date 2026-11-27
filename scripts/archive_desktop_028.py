from pathlib import Path
import os,json,zipfile,hashlib,subprocess,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]
sha=lambda data:hashlib.sha256(data).hexdigest().upper()
backup=json.loads((r/'artifacts/validation/desktop-021-backup.json').read_text(encoding='utf-8'))
assert sha((r/backup['sourceBackup']).read_bytes())==backup['sha256']
results={'windowsVersion':'0.2.8','androidVersion':'0.20.19','androidCode':50,'backup':backup}
for name,folder,minimum in [('android','app/build/test-results/testDebugUnitTest',590),('shared','shared/build/test-results/test',8),('desktop','desktop/build/test-results/test',40)]:
 suites=[ET.parse(p).getroot() for p in (r/folder).glob('TEST-*.xml')]
 counts={k:sum(int(s.get(k,'0')) for s in suites) for k in ['tests','failures','errors','skipped']}
 assert counts['tests']>=minimum and all(counts[k]==0 for k in ['failures','errors','skipped']),(name,counts)
 results[name]=dict(suites=len(suites),**counts)
issues=ET.parse(r/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
assert not any(i.get('severity') in ['Fatal','Error'] for i in issues)
results['lintWarnings']=sum(i.get('severity')=='Warning' for i in issues)
allowed={'shared/src/main/kotlin/br/com/solotrainer/domain/Models.kt','shared/src/main/kotlin/br/com/solotrainer/domain/SelectedRulesEngine.kt','shared/src/main/kotlin/br/com/solotrainer/domain/CardTextLocalizer.kt'}
with zipfile.ZipFile(r/backup['sourceBackup']) as z:
 assert z.testzip() is None
 unchanged=[]
 for name in z.namelist():
  if (name.startswith(('shared/src/main/','app/src/main/assets/','app/src/main/res/raw/')) and name not in allowed) or name in ['app/src/main/java/br/com/solotrainer/data/TrainerDatabase.kt','.android/debug.keystore']:
   assert z.read(name)==(r/name).read_bytes(),name
   unchanged.append(name)
 results['preservation']={'verifiedFiles':len(unchanged),'allowedEngineChanges':sorted(allowed),'strategyUnchanged':True,'roomSchema':3,'desktopSchema':2}
apk=r/'app/build/outputs/apk/debug/app-debug.apk';old=r/'artifacts/releases/solo-trainer-0.20.17.apk'
with zipfile.ZipFile(apk) as a,zipfile.ZipFile(old) as b:
 assets=[n for n in b.namelist() if n.startswith(('assets/','res/raw/'))]
 assert all(a.read(n)==b.read(n) for n in assets)
 results['androidAssetsPreserved']=len(assets)
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev';java=sdk/'jdk-17/bin/java.exe';signer=sdk/'build-tools/35.0.0/lib/apksigner.jar'
def cert(p):
 out=subprocess.check_output([str(java),'-jar',str(signer),'verify','--print-certs',str(p)],text=True,encoding='utf-8')
 return next(line for line in out.splitlines() if 'SHA-256 digest:' in line)
assert cert(apk)==cert(old)
badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True,encoding='utf-8',errors='replace')
assert "versionCode='50'" in badge and "versionName='0.20.19'" in badge
source=r/'desktop/build/compose/binaries/main/app/PokemonTCGSoloTrainerDesktop'
assert (source/'PokemonTCGSoloTrainerDesktop.exe').is_file() and (source/'runtime/bin/java.dll').is_file()
installer=r/'desktop/build/compose/binaries/main/exe/PokemonTCGSoloTrainerDesktop-0.2.8.exe';assert installer.is_file()
# Rebuilt payload must be at least as recent as its platform sources.
assert apk.stat().st_mtime>=max(p.stat().st_mtime for base in ['app/src/main','shared/src/main'] for p in (r/base).rglob('*') if p.is_file())
main_jars=[p for p in (source/'app').glob('desktop-*.jar') if p.stem.removeprefix('desktop-').isalnum() and '-' not in p.stem.removeprefix('desktop-')]
assert len(main_jars)==1
assert main_jars[0].read_bytes()==(r/'desktop/build/libs/desktop.jar').read_bytes()
files=[{'path':p.relative_to(source).as_posix(),'sha256':sha(p.read_bytes()),'bytes':p.stat().st_size} for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(row['path'].endswith(('.db','.stsession','.stknowledge','.tar')) for row in files)
out=r/'artifacts/releases/desktop-0.2.8';out.mkdir(exist_ok=False)
archive=out/'solo-trainer-desktop-0.2.8-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps({'version':'0.2.8','files':files},ensure_ascii=False,indent=2))
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Desktop 0.2.8\nExtraia TODO o ZIP e abra PokemonTCGSoloTrainerDesktop.exe, ou use Instalar.cmd. Java incluído.\nMesa adaptável, cartas ampliadas, Treinadores à direita, turno fluido com resumo/Ciente, música e voz offline.\nÁudio: configure volume, música e narração; botões de teste disponíveis. Durante a fala a música baixa automaticamente.\nPara importar partidas novas no Android, atualize também para 0.20.19. Nunca desinstale ou limpe dados para atualizar.\nBanco Windows em %LOCALAPPDATA%/PokemonTCGSoloTrainer/trainer-desktop.db, preservado nas atualizações.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
for key,src,dest in [('apk',apk,r/'artifacts/releases/solo-trainer-0.20.19.apk'),('installer',installer,out/'solo-trainer-desktop-0.2.8-installer.exe')]:
 if dest.exists():assert dest.read_bytes()==src.read_bytes(), 'An existing Android release must never be replaced'
 else:
  with dest.open('xb') as f:f.write(src.read_bytes())
 results[key]={'path':str(dest.relative_to(r)),'sha256':sha(dest.read_bytes()),'bytes':dest.stat().st_size}
results['windows']={'path':str(archive.relative_to(r)),'sha256':sha(archive.read_bytes()),'bytes':archive.stat().st_size}
results['androidSignature']=cert(apk)
results['instrumentation']={'compiled':True,'executed':False}
results['guiScreenshots']=[str(p.relative_to(r)) for p in (r/'artifacts/validation').glob('desktop-021-*.png')]
before=json.loads((r/'artifacts/validation/desktop-028-coupling-before.json').read_text(encoding='utf-8-sig'))
after=json.loads((r/'artifacts/validation/desktop-028-isolation.json').read_text(encoding='utf-8-sig'))
levels=[row for row in after if 'requestedMusic' in row]
assert [row['requestedMusic'] for row in levels]==[0,40,100]
for row in levels:
 assert abs(row['music']['musicSessionVolume']-row['requestedMusic']/100)<0.005
 assert abs(row['foreground']['foregroundSessionVolume']-1)<0.005
 assert row['music']['musicPid']!=row['foreground']['foregroundPid']
assert abs(after[-1]['foreground']['foregroundSessionVolume']-1)<0.005 and after[-1]['music']['duckFactor']==0.12
with zipfile.ZipFile(main_jars[0]) as z:assert z.read('windows-session-volume.cs')==(r/'desktop/src/main/resources/windows-session-volume.cs').read_bytes()
results['audioIsolation']={'before':before,'after':after,'nativeSessionChecks':True}
(r/'artifacts/validation/desktop-028-release.json').write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(results,ensure_ascii=False,indent=2))
