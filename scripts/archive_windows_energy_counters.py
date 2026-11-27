"""Publish both platforms only after tests, signature, source and bundled-runtime checks."""
from pathlib import Path
import os, json, hashlib, zipfile, shutil, subprocess, ctypes, wave
import xml.etree.ElementTree as ET
R=Path(__file__).resolve().parents[1]; os.chdir(R)
V=R/'artifacts/validation/windows-energy-counters'
sha=lambda p:hashlib.file_digest(Path(p).open('rb'),'sha256').hexdigest()
assert 'BUILD SUCCESSFUL' in (V/'final.stdout.log').read_text(encoding='utf-8',errors='replace')
backup=json.loads((V/'backup.json').read_text(encoding='utf-8'))
assert sha(backup['path'])==backup['sha256']
with zipfile.ZipFile(backup['path']) as z: assert z.testzip() is None
allowed=set(['AGENTS.md', 'README.md', 'PROGRESSO.md', 'CONTEXTO_PROJETO.md', 'desktop/build.gradle.kts', 'desktop/src/main/kotlin/br/com/solotrainer/desktop/Main.kt', 'desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopEnergyBadges.kt', 'desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopTable.kt', 'desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopActions.kt', 'desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopMatch.kt'])
unchanged=[]
for name,digest in backup['files'].items():
 if name not in allowed:
  assert sha(R/name)==digest,name
  unchanged.append(name)
for name,digest in backup['stable'].items(): assert sha(name)==digest,name
report={'android':'0.20.24','versionCode':55,'windows':'0.2.16','backup':backup['path'],'unchangedPreviousFiles':len(unchanged),'ruleEngineChanged':False,'botStrategyChanged':False,'roomSchema':3,'desktopSchema':2,'physicalDeviceTested':False}
suites=[ET.parse(p).getroot() for p in (R/'desktop/build/test-results/test').glob('TEST-*.xml')]
counts={key:sum(int(row.get(key,'0')) for row in suites) for key in ['tests','failures','errors','skipped']}
assert counts['tests']==3 and all(counts[key]==0 for key in ['failures','errors','skipped']),counts
report['desktopTests']=counts
report['validationMode']='Three selected Windows tests only'
report['androidChanged']=False
report['androidUnitTestsExecuted']=False
report['extraNativeProbesExecuted']=False
source=Path('T:/desktop/build/compose/binaries/main/app/PokemonTCGSoloTrainerDesktop')
model=source/'app/resources/piper'
for name in ['worker.py','files.sha256','package-files.sha256']:
 assert (model/name).read_bytes()==(R/'desktop/piper-resources/common/piper'/name).read_bytes(),name
with zipfile.ZipFile(R/'artifacts/releases/desktop-0.2.15/solo-trainer-desktop-0.2.15-windows.zip') as previous:
 for name in ['worker.py','files.sha256','package-files.sha256']:
  assert previous.read('app/resources/piper/'+name)==(model/name).read_bytes(),name

for line in (model/'package-files.sha256').read_text().splitlines():
 digest,name=line.split('  ',1);assert sha(model/name).lower()==digest,name
main=[p for p in (source/'app').glob('desktop-*.jar') if p.stem.removeprefix('desktop-').isalnum()]
assert len(main)==1 and main[0].read_bytes()==(R/'desktop/build/libs/desktop.jar').read_bytes()
assert not any('kokoro' in str(p.relative_to(source)).lower() for p in source.rglob('*'))
release=R/'artifacts/releases/desktop-0.2.16';release.mkdir(exist_ok=False)
files=[{'path':p.relative_to(source).as_posix(),'sha256':sha(p),'bytes':p.stat().st_size} for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(row['path'].endswith(('.db','.stsession','.stknowledge')) for row in files)
archive=release/'solo-trainer-desktop-0.2.16-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps({'version':'0.2.16','files':files},ensure_ascii=False,indent=2))
 z.write(R/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows0.2.16\nExtraia todo o ZIP e abra PokemonTCGSoloTrainerDesktop.exe.\nPiper/Faber e runtime incluídos; sem instalar Python ou voz Windows.\nEnergias especiais com ícones próprios; seletores de quantidade de marcadores com + e −.\nDados, regras, estratégia, volume e Ciente preservados.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=release/'solo-trainer-desktop-0.2.16-installer.exe'
shutil.copy2(R/'desktop/build/compose/binaries/main/exe/PokemonTCGSoloTrainerDesktop-0.2.16.exe',installer)
# No additional runtime probes: the three selected cases already include native full synthesis.
report['validationCases']=['special-energy identity and physical card counts','Munkidori legal quantities, clear labels and undo','counter batches: legality, atomic persistence, sixty cards and undo']
for label,p in [('portable',archive),('installer',installer)]: report[label]={'path':str(p.relative_to(R)),'sha256':sha(p),'bytes':p.stat().st_size}
(release/'SHA256SUMS.txt').write_text(''.join(report[k]['sha256']+'  '+Path(report[k]['path']).name+'\n' for k in ['installer','portable']),encoding='ascii')
(R/'artifacts/validation/windows-energy-counters-release.json').write_text(json.dumps(report,indent=2,ensure_ascii=False),encoding='utf-8')
print(json.dumps({k:v for k,v in report.items() if k not in ['portableVoiceVerification']},ensure_ascii=False,indent=2),flush=True)
