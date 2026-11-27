"""Publish both platforms only after tests, signature, source and bundled-runtime checks."""
from pathlib import Path
import os, json, hashlib, zipfile, shutil, subprocess, ctypes, wave
import xml.etree.ElementTree as ET
R=Path(__file__).resolve().parents[1]; os.chdir(R)
V=R/'artifacts/validation/piper-whole-summary'
sha=lambda p:hashlib.file_digest(Path(p).open('rb'),'sha256').hexdigest()
assert 'BUILD SUCCESSFUL' in (V/'final-limited.stdout.log').read_text(encoding='utf-8',errors='replace')
backup=json.loads((V/'backup.json').read_text(encoding='utf-8'))
assert sha(backup['path'])==backup['sha256']
with zipfile.ZipFile(backup['path']) as z: assert z.testzip() is None
allowed=set(['AGENTS.md', 'README.md', 'PROGRESSO.md', 'CONTEXTO_PROJETO.md', 'app/build.gradle.kts', 'desktop/build.gradle.kts', 'desktop/src/main/kotlin/br/com/solotrainer/desktop/PiperNarrator.kt', 'desktop/src/main/kotlin/br/com/solotrainer/desktop/PiperModel.kt', 'desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopAudio.kt', 'desktop/src/main/kotlin/br/com/solotrainer/desktop/Main.kt', 'desktop/src/test/kotlin/br/com/solotrainer/desktop/PiperNarratorTest.kt', 'shared/src/main/kotlin/br/com/solotrainer/presentation/BotTurnNarrative.kt', 'shared/src/test/kotlin/br/com/solotrainer/presentation/BotTurnNarrativeTest.kt', 'desktop/piper-resources/common/piper/worker.py', 'desktop/piper-resources/common/piper/files.sha256', 'desktop/piper-resources/common/piper/package-files.sha256', 'artifacts/validation/piper-provenance.json', 'desktop/src/test/kotlin/br/com/solotrainer/desktop/DesktopAudioTest.kt'])
unchanged=[]
for name,digest in backup['files'].items():
 if name not in allowed:
  assert sha(R/name)==digest,name
  unchanged.append(name)
for name,digest in backup['stable'].items(): assert sha(name)==digest,name
with zipfile.ZipFile(backup['path']) as z:
 old=dict((name,digest) for digest,name in (line.split('  ',1) for line in z.read('desktop/piper-resources/common/piper/package-files.sha256').decode().splitlines()))
 new=dict((name,digest) for digest,name in (line.split('  ',1) for line in (R/'desktop/piper-resources/common/piper/package-files.sha256').read_text().splitlines()))
 assert old.keys()==new.keys()
 assert all(old[name]==new[name] for name in old if name!='worker.py')

report={'android':'0.20.24','versionCode':55,'windows':'0.2.15','backup':backup['path'],'unchangedPreviousFiles':len(unchanged),'ruleEngineChanged':False,'botStrategyChanged':False,'roomSchema':3,'desktopSchema':2,'physicalDeviceTested':False}
for label,folder,expected in [('desktop','desktop/build/test-results/test',2),('shared','shared/build/test-results/test',1)]:
 suites=[ET.parse(p).getroot() for p in (R/folder).glob('TEST-*.xml')]
 counts={k:sum(int(row.get(k,'0')) for row in suites) for k in ['tests','failures','errors','skipped']}
 assert counts['tests']==expected and all(counts[k]==0 for k in ['failures','errors','skipped']),(label,counts)
 report[label+'Tests']=counts
report['validationMode']='Limited to three selected cases at user request'
report['androidUnitTestsExecuted']=False
report['extraNativeProbesExecuted']=False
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
assert metadata['versionName']=='0.20.24' and metadata['versionCode']==55
jar=sdk/'build-tools/35.0.0/lib/apksigner.jar'
def cert(p):
 value=subprocess.check_output([str(java),'-jar',str(jar),'verify','--print-certs',str(p)],text=True)
 return next(s for s in value.splitlines() if 'certificate SHA-256 digest:' in s)
assert cert(apk)==cert(R/'artifacts/releases/solo-trainer-0.20.23.apk')
report['androidSignature']=cert(apk)
release=R/'artifacts/releases/desktop-0.2.15';release.mkdir(exist_ok=False)
files=[{'path':p.relative_to(source).as_posix(),'sha256':sha(p),'bytes':p.stat().st_size} for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(row['path'].endswith(('.db','.stsession','.stknowledge')) for row in files)
archive=release/'solo-trainer-desktop-0.2.15-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps({'version':'0.2.15','files':files},ensure_ascii=False,indent=2))
 z.write(R/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows0.2.15\nExtraia todo o ZIP e abra PokemonTCGSoloTrainerDesktop.exe.\nPiper/Faber e runtime incluídos; sem instalar Python ou voz Windows.\nResumo natural do BOT na tela e na voz; detalhes técnicos opcionais.\nDados, regras, estratégia, volume e Ciente preservados.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=release/'solo-trainer-desktop-0.2.15-installer.exe'
shutil.copy2(R/'desktop/build/compose/binaries/main/exe/PokemonTCGSoloTrainerDesktop-0.2.15.exe',installer)
target=R/'artifacts/releases/solo-trainer-0.20.24.apk'
assert not target.exists();shutil.copy2(apk,target)
print('Packages created; no additional tests or native probes executed',flush=True)
# No additional runtime probes: the three selected cases already include native full synthesis.
report['validationCases']=['full summary: one native synthesis/WAV and Ciente cancellation','existing victory/defeat audio gain regression','shared wording: implicit BOT ownership and explicit Jogador']
for label,p in [('portable',archive),('installer',installer),('apk',target)]: report[label]={'path':str(p.relative_to(R)),'sha256':sha(p),'bytes':p.stat().st_size}
(release/'SHA256SUMS.txt').write_text(''.join(report[k]['sha256']+'  '+Path(report[k]['path']).name+'\n' for k in ['installer','portable']),encoding='ascii')
(target.parent/(target.name+'.sha256')).write_text(sha(target)+'  '+target.name+'\n',encoding='ascii')
(R/'artifacts/validation/whole-summary-release.json').write_text(json.dumps(report,indent=2,ensure_ascii=False),encoding='utf-8')
print(json.dumps({k:v for k,v in report.items() if k not in ['portableVoiceVerification']},ensure_ascii=False,indent=2),flush=True)
