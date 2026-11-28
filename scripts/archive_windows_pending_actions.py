"""Publish complete Windows packages after the pending-action filter regression checks."""
from pathlib import Path
import json,hashlib,zipfile,shutil,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/windows-pending-actions'
sha=lambda p:hashlib.file_digest(p.open('rb'),'sha256').hexdigest()
assert 'BUILD SUCCESSFUL' in (v/'build.stdout.log').read_text('utf-8',errors='replace')
b=json.loads((v/'backup.json').read_text('utf-8'));assert sha(Path(b['path']))==b['sha256']
with zipfile.ZipFile(b['path']) as z:assert z.testzip() is None
for n,h in b['protected'].items():assert sha(r/n)==h,n
root=ET.parse(r/'desktop/build/test-results/test/TEST-br.com.solotrainer.desktop.DesktopPendingActionsTest.xml').getroot()
counts={k:int(root.get(k,'0')) for k in ['tests','failures','errors','skipped']}
assert counts==dict(tests=3,failures=0,errors=0,skipped=0),counts
build=Path('T:/');assert (build/'settings.gradle.kts').samefile(r/'settings.gradle.kts')
source=build/'desktop/build/compose/releases/0.2.24/main/app/PokemonTCGSoloTrainerDesktop'
assert (source/'PokemonTCGSoloTrainerDesktop.exe').is_file() and (source/'runtime/bin/java.dll').is_file()
for stem in ['desktop','shared','game-data']:
 jars=[p for p in (source/'app').glob(stem+'-*.jar') if p.stem.removeprefix(stem+'-').isalnum()]
 assert len(jars)==1,(stem,jars)
 assert jars[0].read_bytes()==(r/f'{stem}/build/libs/{stem}.jar').read_bytes(),stem
with zipfile.ZipFile(r/'artifacts/releases/desktop-0.2.23/solo-trainer-desktop-0.2.23-windows.zip') as previous:
 for stem in ['shared','game-data']:
  names=[n for n in previous.namelist() if n.startswith('app/'+stem+'-') and n.endswith('.jar') and Path(n).stem.removeprefix(stem+'-').isalnum()]
  assert len(names)==1,(stem,names)
  assert previous.read(names[0])==(r/f'{stem}/build/libs/{stem}.jar').read_bytes(),stem+' changed since 0.2.23'
with zipfile.ZipFile(r/'game-data/build/libs/game-data.jar') as z:
 for f in (r/'app/src/main/assets').rglob('*'):
  if f.is_file():assert z.read(f.relative_to(r/'app/src/main/assets').as_posix())==f.read_bytes(),str(f)
 assert len(json.loads(z.read('presets/deck-library.json'))['decks'])==19
 assert len(json.loads(z.read('presets/deck-library-references.json')))==253
 assert len(json.loads(z.read('card-images/index.json')))==253
piper=source/'app/resources/piper'
for line in (piper/'package-files.sha256').read_text().splitlines():
 digest,name=line.split('  ',1);assert sha(piper/name).lower()==digest,name
for name in ['worker.py','files.sha256','package-files.sha256']:
 assert (piper/name).read_bytes()==(r/'desktop/piper-resources/common/piper'/name).read_bytes(),name
assert not any('kokoro' in p.relative_to(source).as_posix().lower() for p in source.rglob('*'))
release=r/'artifacts/releases/desktop-0.2.24';assert not release.exists(),'Never overwrite a release'
installerSource=r/'desktop/build/compose/releases/0.2.24/main/exe/PokemonTCGSoloTrainerDesktop-0.2.24.exe';assert installerSource.is_file()
files=[dict(path=p.relative_to(source).as_posix(),sha256=sha(p),bytes=p.stat().st_size) for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(row['path'].endswith(('.db','.stsession','.stknowledge')) for row in files)
release.mkdir();archive=release/'solo-trainer-desktop-0.2.24-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps(dict(version='0.2.24',files=files),ensure_ascii=False,indent=2))
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows 0.2.24\nExtraia todo o ZIP e abra PokemonTCGSoloTrainerDesktop.exe.\n19 decks e253 referências/imagens PT. Piper/Faber e runtime completos.\nResoluções pendentes têm prioridade sobre os filtros de busca/categoria. Busca normal, MD1/MD3, Banco fixo e demais funcionalidades preservados.\nNão precisa instalar Python ou voz do Windows. Dados pessoais/partidas não fazem parte deste pacote.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=release/'solo-trainer-desktop-0.2.24-installer.exe';shutil.copy2(installerSource,installer)
a=dict(status='published',windows='0.2.24',android='0.20.39',versionCodeAndroid=70,androidChanged=False,sharedChanged=False,storeChanged=False,desktopSchema=2,botStrategyChanged=False,audioChanged=False,tests=counts,testSeconds=float(root.get('time','0')),backup=b['path'],backupSha256=b['sha256'],protectedFilesVerified=len(b['protected']),bundledDecks=19,references=253,artwork=253,piperFaberIncluded=True,windowsGuiTested=False,installed=False,realGamesUsed=False,fullSuiteExecuted=False)
for key,p in [('portable',archive),('installer',installer)]:a[key]=dict(path=p.relative_to(r).as_posix(),sha256=sha(p),bytes=p.stat().st_size)
(release/'SHA256SUMS.txt').write_text(''.join(a[k]['sha256']+'  '+Path(a[k]['path']).name+'\n' for k in ['installer','portable']),'ascii')
(v/'release.json').write_text(json.dumps(a,ensure_ascii=False,indent=2),'utf-8')
print(json.dumps(a,ensure_ascii=False,indent=2))
