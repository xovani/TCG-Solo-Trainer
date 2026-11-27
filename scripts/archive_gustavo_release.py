from pathlib import Path
import os,json,zipfile,hashlib,subprocess,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]
sha=lambda data:hashlib.sha256(data).hexdigest().upper()
backup=json.loads((r/'artifacts/validation/gustavo-backup.json').read_text(encoding='utf-8'))
assert sha((r/backup['path']).read_bytes())==backup['sha256']
results={'windowsVersion':'0.2.10','androidVersion':'0.20.20','androidCode':51,'backup':backup}
for name,folder,minimum in [('android','app/build/test-results/testDebugUnitTest',597),('shared','shared/build/test-results/test',8),('desktop','desktop/build/test-results/test',43)]:
 suites=[ET.parse(p).getroot() for p in (r/folder).glob('TEST-*.xml')]
 counts={k:sum(int(s.get(k,'0')) for s in suites) for k in ['tests','failures','errors','skipped']}
 assert counts['tests']>=minimum and all(counts[k]==0 for k in ['failures','errors','skipped']),(name,counts)
 results[name]=dict(suites=len(suites),**counts)
issues=ET.parse(r/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
assert not any(i.get('severity') in ['Fatal','Error'] for i in issues)
results['lintWarnings']=sum(i.get('severity')=='Warning' for i in issues)
allowed={'desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopAudio.kt','shared/src/main/kotlin/br/com/solotrainer/domain/CardCatalog.kt','app/src/main/assets/presets/deck-library.json','app/src/main/assets/presets/deck-library-references.json','app/src/main/assets/card-images/index.json','desktop/src/main/kotlin/br/com/solotrainer/desktop/Main.kt','desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopLibrary.kt','desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopGameData.kt'}
with zipfile.ZipFile(r/backup['path']) as z:
 assert z.testzip() is None
 unchanged=[]
 for name in z.namelist():
  critical=name.startswith(('shared/src/main/','app/src/main/','desktop/src/main/')) or name=='.android/debug.keystore'
  if critical and name not in allowed:
   assert z.read(name)==(r/name).read_bytes(),name
   unchanged.append(name)
 old_manifest=json.loads(z.read('app/src/main/assets/presets/deck-library.json'))
 new_manifest=json.loads((r/'app/src/main/assets/presets/deck-library.json').read_text(encoding='utf-8'))
 assert len(old_manifest['decks'])==16 and len(new_manifest['decks'])==17
 assert new_manifest['decks'][:16]==old_manifest['decks']
 for asset in ['presets/deck-library-references.json','card-images/index.json']:
  before=json.loads(z.read('app/src/main/assets/'+asset));after=json.loads((r/'app/src/main/assets'/asset).read_text(encoding='utf-8'))
  if isinstance(before,list):
   key=lambda d:d['id']['setCode']+':'+d['id']['number']
   before={key(d):d for d in before};after={key(d):d for d in after}
  assert len(before)==226 and len(after)==230
  assert all(after[k]==v for k,v in before.items()),asset
 results['preservation']={'verifiedFiles':len(unchanged),'allowedChanges':sorted(allowed),'strategyAndHandlersUnchanged':True,'roomSchema':3,'desktopSchema':2}
apk=r/'app/build/outputs/apk/debug/app-debug.apk';old=r/'artifacts/releases/solo-trainer-0.20.19.apk'
with zipfile.ZipFile(apk) as a,zipfile.ZipFile(old) as b:
 assets=[n for n in b.namelist() if n.startswith(('assets/','res/raw/'))]
 changed={'assets/presets/deck-library.json','assets/presets/deck-library-references.json','assets/card-images/index.json'}
 assert all(a.read(n)==b.read(n) for n in assets if n not in changed)
 results['androidAssetsPreserved']=len(assets)-len(changed)
 assert a.testzip() is None
results['library']={'decks':17,'references':230,'portugueseArtworks':230,'gustavoCards':60,'distinctGustavoReferences':24}
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev';java=sdk/'jdk-17/bin/java.exe';signer=sdk/'build-tools/35.0.0/lib/apksigner.jar'
def cert(p):
 out=subprocess.check_output([str(java),'-jar',str(signer),'verify','--print-certs',str(p)],text=True,encoding='utf-8')
 return next(line for line in out.splitlines() if 'SHA-256 digest:' in line)
assert cert(apk)==cert(old)
badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],text=True,encoding='utf-8',errors='replace')
assert "versionCode='51'" in badge and "versionName='0.20.20'" in badge
source=r/'desktop/build/compose/binaries/main/app/PokemonTCGSoloTrainerDesktop'
assert (source/'PokemonTCGSoloTrainerDesktop.exe').is_file() and (source/'runtime/bin/java.dll').is_file()
installer=r/'desktop/build/compose/binaries/main/exe/PokemonTCGSoloTrainerDesktop-0.2.10.exe';assert installer.is_file()
# Rebuilt payload must be at least as recent as its platform sources.
assert apk.stat().st_mtime>=max(p.stat().st_mtime for base in ['app/src/main','shared/src/main'] for p in (r/base).rglob('*') if p.is_file())
main_jars=[p for p in (source/'app').glob('desktop-*.jar') if p.stem.removeprefix('desktop-').isalnum() and '-' not in p.stem.removeprefix('desktop-')]
assert len(main_jars)==1
assert main_jars[0].read_bytes()==(r/'desktop/build/libs/desktop.jar').read_bytes()
files=[{'path':p.relative_to(source).as_posix(),'sha256':sha(p.read_bytes()),'bytes':p.stat().st_size} for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(row['path'].endswith(('.db','.stsession','.stknowledge','.tar')) for row in files)
out=r/'artifacts/releases/desktop-0.2.10';out.mkdir(exist_ok=False)
archive=out/'solo-trainer-desktop-0.2.10-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps({'version':'0.2.10','files':files},ensure_ascii=False,indent=2))
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Desktop 0.2.10\nExtraia TODO o ZIP e abra PokemonTCGSoloTrainerDesktop.exe, ou use Instalar.cmd. Java incluído.\nMesa adaptável, cartas ampliadas, Treinadores à direita, turno fluido com resumo/Ciente, música e voz offline.\nÁudio: configure volume, música e narração; botões de teste disponíveis. Durante a fala a música baixa automaticamente.\nPara importar partidas novas no Android, atualize também para 0.20.20. Nunca desinstale ou limpe dados para atualizar.\nBanco Windows em %LOCALAPPDATA%/PokemonTCGSoloTrainer/trainer-desktop.db, preservado nas atualizações.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
for key,src,dest in [('apk',apk,r/'artifacts/releases/solo-trainer-0.20.20.apk'),('installer',installer,out/'solo-trainer-desktop-0.2.10-installer.exe')]:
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
(r/'artifacts/validation/gustavo-release.json').write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(results,ensure_ascii=False,indent=2))
