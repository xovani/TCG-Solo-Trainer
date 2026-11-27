"""Publish both platforms only after tests, signature, source and bundled-runtime checks."""
from pathlib import Path
import os, json, hashlib, zipfile, shutil, subprocess, ctypes, wave
import xml.etree.ElementTree as ET
R=Path(__file__).resolve().parents[1]; os.chdir(R)
V=R/'artifacts/validation/bot-natural-summary'
sha=lambda p:hashlib.file_digest(Path(p).open('rb'),'sha256').hexdigest()
assert 'BUILD SUCCESSFUL' in (V/'build2.stdout.log').read_text(encoding='utf-8',errors='replace')
backup=json.loads((V/'backup.json').read_text(encoding='utf-8'))
assert sha(backup['path'])==backup['sha256']
with zipfile.ZipFile(backup['path']) as z: assert z.testzip() is None
allowed={'app/build.gradle.kts','desktop/build.gradle.kts','app/src/main/java/br/com/solotrainer/ui/TrainerViewModel.kt',
 'app/src/main/java/br/com/solotrainer/ui/BotTurnNarrator.kt','app/src/main/java/br/com/solotrainer/ui/BotSummarySheet.kt',
 'app/src/main/java/br/com/solotrainer/ui/BotConductionControls.kt','app/src/main/java/br/com/solotrainer/ui/MatchWorkspace.kt',
 'desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopActions.kt','desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopAudio.kt',
 'desktop/src/main/kotlin/br/com/solotrainer/desktop/Main.kt','AGENTS.md','README.md','PROGRESSO.md','CONTEXTO_PROJETO.md'}
unchanged=[]
for name,digest in backup['files'].items():
 if name not in allowed:
  assert sha(R/name)==digest,name
  unchanged.append(name)
for name,digest in backup['stable'].items(): assert sha(name)==digest,name
report={'android':'0.20.23','versionCode':54,'windows':'0.2.14','backup':backup['path'],'unchangedPreviousFiles':len(unchanged),'ruleEngineChanged':False,'botStrategyChanged':False,'roomSchema':3,'desktopSchema':2,'physicalDeviceTested':False}
for label,folder,minimum in [('android','app/build/test-results/testDebugUnitTest',608),('desktop','desktop/build/test-results/test',53),('shared','shared/build/test-results/test',21)]:
 suites=[ET.parse(p).getroot() for p in (R/folder).glob('TEST-*.xml')]
 counts={k:sum(int(s.get(k,'0')) for s in suites) for k in ['tests','failures','errors','skipped']}
 assert counts['tests']>=minimum and all(counts[k]==0 for k in ['failures','errors','skipped']),(label,counts)
 report[label+'Tests']=counts
lint=ET.parse(R/'app/build/reports/lint-results-debug.xml').getroot().findall('issue')
assert not any(i.get('severity') in ['Error','Fatal'] for i in lint)
report['lintWarnings']=sum(i.get('severity')=='Warning' for i in lint)
source=Path('T:/desktop/build/compose/binaries/main/app/PokemonTCGSoloTrainerDesktop')
model=source/'app/resources/piper'
for name in ['worker.py','files.sha256','package-files.sha256']:
 assert (model/name).read_bytes()==(R/'desktop/piper-resources/common/piper'/name).read_bytes(),name
for line in (model/'package-files.sha256').read_text().splitlines():
 digest,name=line.split('  ',1);assert sha(model/name).lower()==digest,name
main=[p for p in (source/'app').glob('desktop-*.jar') if p.stem.removeprefix('desktop-').isalnum()]
assert len(main)==1 and main[0].read_bytes()==(R/'desktop/build/libs/desktop.jar').read_bytes()
assert not any('kokoro' in str(p.relative_to(source)).lower() for p in source.rglob('*'))
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev';java=sdk/'jdk-17/bin/java.exe'
apk=R/'app/build/outputs/apk/debug/app-debug.apk'
metadata=json.loads((apk.parent/'output-metadata.json').read_text())['elements'][0]
assert metadata['versionName']=='0.20.23' and metadata['versionCode']==54
jar=sdk/'build-tools/35.0.0/lib/apksigner.jar'
def cert(p):
 value=subprocess.check_output([str(java),'-jar',str(jar),'verify','--print-certs',str(p)],text=True)
 return next(s for s in value.splitlines() if 'certificate SHA-256 digest:' in s)
assert cert(apk)==cert(R/'artifacts/releases/solo-trainer-0.20.22.apk')
report['androidSignature']=cert(apk)
release=R/'artifacts/releases/desktop-0.2.14';release.mkdir(exist_ok=False)
files=[{'path':p.relative_to(source).as_posix(),'sha256':sha(p),'bytes':p.stat().st_size} for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(row['path'].endswith(('.db','.stsession','.stknowledge')) for row in files)
archive=release/'solo-trainer-desktop-0.2.14-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps({'version':'0.2.14','files':files},ensure_ascii=False,indent=2))
 z.write(R/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows0.2.14\nExtraia todo o ZIP e abra PokemonTCGSoloTrainerDesktop.exe.\nPiper/Faber e runtime incluídos; sem instalar Python ou voz Windows.\nResumo natural do BOT na tela e na voz; detalhes técnicos opcionais.\nDados, regras, estratégia, volume e Ciente preservados.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=release/'solo-trainer-desktop-0.2.14-installer.exe'
shutil.copy2(R/'desktop/build/compose/binaries/main/exe/PokemonTCGSoloTrainerDesktop-0.2.14.exe',installer)
target=R/'artifacts/releases/solo-trainer-0.20.23.apk'
assert not target.exists();shutil.copy2(apk,target)
print('Packages created; verifying relocated portable and natural Faber sample',flush=True)
portable=Path('T:/artifacts/validation/bot-natural-summary/portable-validation');portable.mkdir(exist_ok=False)
with zipfile.ZipFile(archive) as z:
 for name in z.namelist():assert (portable/name).resolve().is_relative_to(portable.resolve())
 z.extractall(portable)
# Run the real formatter from the packaged jars, without opening user databases or the UI.
raw=V/'summary-example-raw.txt'
raw.write_text('Resumo do BOT:\n1. O BOT resolveu uma etapa do efeito da carta.\nCarta revelada na busca: Giovanni da Equipe Rocket.\nCartas no baralho de BOT: 20 → 19.\nCartas na mão de BOT: 2 → 3; identidades ocultas.\n\n2. Jogar Giovanni da Equipe Rocket.\nTreinador Giovanni da Equipe Rocket.\nDescarte de BOT: 1 Giovanni da Equipe Rocket.\n\n3. O BOT resolveu uma etapa do efeito da carta.\nAlvo da etapa rocket-giovanni: Spidops da Equipe Rocket (BOT, Banco 2).\nMewtwo ex da Equipe Rocket (BOT): Ativo → Banco 2.\nSpidops da Equipe Rocket (BOT): Banco 2 → Ativo.',encoding='utf-8')
preview=V/'NarrativePreview.java'
preview.write_text('import java.nio.file.*; import br.com.solotrainer.presentation.BotTurnNarrative; public class NarrativePreview { public static void main(String[] a) throws Exception { Files.writeString(Path.of(a[1]),BotTurnNarrative.INSTANCE.format(Files.readString(Path.of(a[0])))); }}',encoding='ascii')
classpath=os.pathsep.join(str(p) for p in (portable/'app').glob('*.jar'))
subprocess.run([str(sdk/'jdk-17/bin/javac.exe'),'-encoding','UTF-8','-cp',classpath,str(preview)],check=True,timeout=60,creationflags=subprocess.CREATE_NO_WINDOW)
textfile=V/'summary-example-natural.txt'
subprocess.run([str(java),'-cp',str(V)+os.pathsep+classpath,'NarrativePreview',str(raw),str(textfile)],check=True,timeout=60,creationflags=subprocess.CREATE_NO_WINDOW)
text=textfile.read_text(encoding='utf-8');assert 'Cartas no baralho' not in text and 'rocket-giovanni' not in text and 'moveu Mewtwo' in text
# Native synthesis with ONLY the Python and model extracted from the portable.
def short(path):
 api=ctypes.windll.kernel32.GetShortPathNameW
 api.argtypes=[ctypes.c_wchar_p,ctypes.c_wchar_p,ctypes.c_uint32]
 api.restype=ctypes.c_uint32
 buffer=ctypes.create_unicode_buffer(32768)
 assert api(str(path),buffer,len(buffer))>0
 return buffer.value
model=portable/'app/resources/piper'; audio=V/'audio-example';audio.mkdir(exist_ok=False)
env=dict(os.environ);env['PATH']=os.environ.get('SystemRoot','C:/Windows')+'/System32'
request=json.dumps({'id':1,'text':text,'file':'synthesis-1.wav'},ensure_ascii=False)+'\n'
run=subprocess.run([short(model/'runtime/python.exe'),'-I','-u',short(model/'worker.py'),str(audio)],input=request,text=True,encoding='utf-8',stdout=subprocess.PIPE,stderr=subprocess.PIPE,env=env,cwd=short(model),timeout=180,creationflags=subprocess.CREATE_NO_WINDOW)
(V/'portable-voice.stdout.log').write_text(run.stdout,encoding='utf-8');(V/'portable-voice.stderr.log').write_text(run.stderr,encoding='utf-8')
assert run.returncode==0,run.stderr
records=[json.loads(line) for line in run.stdout.splitlines() if line.strip()]
assert records[0]['voice']=='Faber' and records[-1]['ok'] and records[-1]['frames']>10000,records
with wave.open(str(audio/'synthesis-1.wav'),'rb') as w:assert w.getframerate()==22050 and w.getnchannels()==1 and any(w.readframes(w.getnframes()))
report['portableVoiceVerification']=records
report['exampleText']=str(textfile.relative_to(R));report['exampleAudio']=str((audio/'synthesis-1.wav').relative_to(R))
for label,p in [('portable',archive),('installer',installer),('apk',target)]: report[label]={'path':str(p.relative_to(R)),'sha256':sha(p),'bytes':p.stat().st_size}
(release/'SHA256SUMS.txt').write_text(''.join(report[k]['sha256']+'  '+Path(report[k]['path']).name+'\n' for k in ['installer','portable']),encoding='ascii')
(target.parent/(target.name+'.sha256')).write_text(sha(target)+'  '+target.name+'\n',encoding='ascii')
(R/'artifacts/validation/natural-summary-release.json').write_text(json.dumps(report,indent=2,ensure_ascii=False),encoding='utf-8')
print(json.dumps({k:v for k,v in report.items() if k not in ['portableVoiceVerification']},ensure_ascii=False,indent=2),flush=True)
