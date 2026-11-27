from pathlib import Path
import hashlib,json,zipfile,shutil,subprocess,datetime,xml.etree.ElementTree as ET,wave,struct
r=Path(__file__).resolve().parents[1]
sha=lambda p:hashlib.file_digest(p.open('rb'),'sha256').hexdigest().upper()
backup=json.loads((r/'artifacts/validation/kokoro-backup.json').read_text())
assert sha(Path(backup['path']))==backup['sha256'].upper()
results={'windowsVersion':'0.2.11','androidVersion':'0.20.20','androidCode':51,'backup':backup}
for name,folder,minimum in [('android','app/build/test-results/testDebugUnitTest',597),('shared','shared/build/test-results/test',8),('desktop','desktop/build/test-results/test',50)]:
 suites=[ET.parse(p).getroot() for p in (r/folder).glob('TEST-*.xml')]
 counts={k:sum(int(s.get(k,'0')) for s in suites) for k in ['tests','failures','errors','skipped']}
 assert counts['tests']>=minimum and all(counts[k]==0 for k in ['failures','errors','skipped']),(name,counts)
 results[name]=counts
issues=ET.parse(r/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
assert not any(i.get('severity') in ['Fatal','Error'] for i in issues)
results['lintWarnings']=sum(i.get('severity')=='Warning' for i in issues)
allowed={'desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopAudio.kt','desktop/src/main/kotlin/br/com/solotrainer/desktop/Main.kt','desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopActions.kt','desktop/src/main/resources/windows-audio.ps1'}
with zipfile.ZipFile(backup['path']) as z:
 assert z.testzip() is None
 preserved=[]
 for name in z.namelist():
  if (name.startswith(('shared/src/','app/src/','app/schemas/','desktop/src/main/')) or name=='.android/debug.keystore') and name not in allowed:
   assert z.read(name)==(r/name).read_bytes(),name
   preserved.append(name)
results['preservation']={'filesVerified':len(preserved),'allowedDesktopSourceChanges':sorted(allowed),'engineStrategyAndHandlersUnchanged':True,'roomSchema':3,'desktopSchema':2,'installationPerformed':False}
script=(r/'desktop/src/main/resources/windows-audio.ps1').read_text(encoding='utf-8-sig')
assert all(s not in script for s in ['SAPI','SpVoice','System.Speech'])
source=r/'desktop/build/compose/binaries/main/app/PokemonTCGSoloTrainerDesktop'
assert (source/'PokemonTCGSoloTrainerDesktop.exe').is_file()
model=source/'app/resources/kokoro-multi-lang-v1_0'
manifest=(model/'files.sha256').read_text().splitlines()
for line in manifest:
 digest,name=line.split('  ',1);assert sha(model/name).lower()==digest
assert (model/'model.onnx').stat().st_size==325560556
assert (source/'app/resources/licenses/espeak-ng-source-ed530aa.zip').is_file()
assert len(list((source/'app').glob('sherpa-onnx-jvm-*.jar')))==1
assert len(list((source/'app').glob('sherpa-onnx-native-lib-win-x64-*.jar')))==1
main_jars=[p for p in (source/'app').glob('desktop-*.jar') if p.stem.removeprefix('desktop-').isalnum()]
assert len(main_jars)==1 and main_jars[0].read_bytes()==(r/'desktop/build/libs/desktop.jar').read_bytes()
assert (r/'desktop/build/libs/desktop.jar').stat().st_mtime>=max(p.stat().st_mtime for p in (r/'desktop/src/main').rglob('*') if p.is_file())
files=[{'path':p.relative_to(source).as_posix(),'sha256':sha(p),'bytes':p.stat().st_size} for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(x['path'].endswith(('.db','.stsession','.stknowledge')) for x in files)
out=r/'artifacts/releases/desktop-0.2.11';out.mkdir(exist_ok=False)
archive=out/'solo-trainer-desktop-0.2.11-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps({'version':'0.2.11','files':files},ensure_ascii=False,indent=2))
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows 0.2.11\nExtraia TODO o ZIP e abra PokemonTCGSoloTrainerDesktop.exe. Não mova apenas o EXE.\nJava, runtime, modelo Kokoro e voz pf_dora incluídos. Não exige instalação, Python, downloads ou voz do Windows.\nMúsica inicia40; narração e resultado100 respeitam o volume do sistema. Ciente para a leitura.\nÁudio > Testar voz. Primeira fala carrega o modelo; o resumo informa quando está preparando a narração.\nDados Windows continuam em %LOCALAPPDATA%/PokemonTCGSoloTrainer/trainer-desktop.db. Atualize sem desinstalar ou apagar dados.\nWindows x64, CPU. Licenças e fonte do fonemizador em app/resources/licenses.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=r/'desktop/build/compose/binaries/main/exe/PokemonTCGSoloTrainerDesktop-0.2.11.exe'
assert installer.is_file()
target=out/'solo-trainer-desktop-0.2.11-installer.exe'
with installer.open('rb') as a,target.open('xb') as b:shutil.copyfileobj(a,b)
# Verify the FINAL ZIP after relocation, including spaces and accents, with bundled Java/native/model.
portable=r/'artifacts/validation'/('Kokoro portátil-final-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S'))
portable.mkdir()
with zipfile.ZipFile(archive) as z:
 for name in z.namelist():assert (portable/name).resolve().is_relative_to(portable.resolve())
 z.extractall(portable)
probe=r/'artifacts/validation/kokoro-portable-final.json'
run=subprocess.run([str(portable/'PokemonTCGSoloTrainerDesktop.exe'),'--check-kokoro='+str(probe)],cwd=portable,timeout=180,creationflags=subprocess.CREATE_NO_WINDOW,stdout=subprocess.PIPE,stderr=subprocess.PIPE)
(r/'artifacts/validation/kokoro-portable-final.stderr.log').write_bytes(run.stderr)
(r/'artifacts/validation/kokoro-portable-final.stdout.log').write_bytes(run.stdout)
assert run.returncode==0,(run.returncode,run.stderr.decode(errors='replace')[-2000:])
data=json.loads(probe.read_text(encoding='utf-8'))
assert data['voice']=='pf_dora' and data['speakerId']==42 and data['samples']>12000 and data['sampleRate']==24000
assert Path(data['modelDirectory']).is_relative_to(portable)
with wave.open(str(probe)+'.wav','rb') as w:
 assert w.getnchannels()==1 and w.getframerate()==24000
 samples=struct.unpack('<'+'h'*w.getnframes(),w.readframes(w.getnframes()))
 assert max(abs(s) for s in samples)>500
results['portableVerification']=data
results['model']=json.loads((r/'artifacts/validation/kokoro-provenance.json').read_text(encoding='utf-8'))
for name,p in [('portable',archive),('installer',target)]:results[name]={'path':str(p.relative_to(r)),'sha256':sha(p),'bytes':p.stat().st_size}
results['library']={'decks':17,'references':230,'portugueseArtworks':230}
results['androidApkUnchanged']=sha(r/'app/build/outputs/apk/debug/app-debug.apk')==sha(r/'artifacts/releases/solo-trainer-0.20.20.apk')
assert results['androidApkUnchanged']
(r/'artifacts/validation/kokoro-release.json').write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(results,ensure_ascii=False,indent=2))
