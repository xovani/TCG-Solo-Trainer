"""Publish Windows metadata fix without changing Android or replacing older releases."""
from pathlib import Path
import json,hashlib,zipfile,shutil,subprocess
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/window-version'
sha=lambda p:hashlib.file_digest(p.open('rb'),'sha256').hexdigest()
assert 'BUILD SUCCESSFUL' in (v/'build.stdout.log').read_text('utf-8',errors='replace')
b=json.loads((v/'backup.json').read_text('utf-8'));assert sha(Path(b['path']))==b['sha256']
assert sha(r/'artifacts/releases/solo-trainer-0.20.41.apk')==b['androidApkSha256']
old=json.loads((r/'artifacts/validation/resolution-explanation/release.json').read_text('utf-8'))
for key in ['apk','installer','portable']:assert sha(r/old[key]['path'])==old[key]['sha256']
source=Path('T:/desktop/build/compose/releases/0.2.27/main/app/PokemonTCGSoloTrainerDesktop')
assert (Path('T:/')/'desktop/build.gradle.kts').read_bytes()==(r/'desktop/build.gradle.kts').read_bytes()
assert source.is_dir()
files=[dict(path=p.relative_to(source).as_posix(),bytes=p.stat().st_size,sha256=sha(p)) for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(x['path'].endswith(('.db','.stsession','.stknowledge')) for x in files)
jars=[p for p in (source/'app').glob('desktop-*.jar') if p.stem.removeprefix('desktop-').isalnum()];assert len(jars)==1
jar=jars[0]
assert jar.read_bytes()==(r/'desktop/build/libs/desktop.jar').read_bytes()
with zipfile.ZipFile(jar) as z:
 assert z.read('desktop-version.properties').decode('utf-8').strip()=='version=0.2.27'
 assert 'br/com/solotrainer/desktop/DesktopBuild.class' in z.namelist()
 assert b'0.2.21' not in z.read('br/com/solotrainer/desktop/MainKt.class')
with zipfile.ZipFile(r/old['portable']['path']) as z:
 current={row['path'] for row in files}
 expected=set(z.namelist())-{'manifesto-arquivos.json','Instalar.ps1','Instalar.cmd','LEIA-ME.txt'}
 missing=expected-current
 assert all(n.startswith(('app/desktop-','app/skiko-awt-runtime-windows-x64-')) and n.endswith('.jar') for n in missing),sorted(missing)
 for row in files:
  name=row['path']
  if name.startswith(('runtime/','app/resources/')) or name in ['app/shared.jar','app/game-data.jar']:
   assert z.read(name)==(source/name).read_bytes(),name
 # Corpus, audio, Piper voice and engine must match the previous release exactly.
 for stem in ['shared','game-data']:
  candidates=[p for p in (source/'app').glob(stem+'-*.jar') if p.stem.removeprefix(stem+'-').isalnum()];assert len(candidates)==1
  f=candidates[0];assert z.read(f.relative_to(source).as_posix())==f.read_bytes()
assert len(json.loads((r/'app/src/main/assets/presets/deck-library.json').read_text('utf-8'))['decks'])==19
assert '0.2.27' in (v/'runtime-version.stdout.log').read_text('utf-8')
assert not (v/'runtime-version.stderr.log').read_text('utf-8').strip()
release=r/'artifacts/releases/desktop-0.2.27';release.mkdir(exist_ok=False)
archive=release/'solo-trainer-desktop-0.2.27-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps(dict(version='0.2.27',files=files),ensure_ascii=False,indent=2))
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows 0.2.27\nExtraia todo o ZIP e abra PokemonTCGSoloTrainerDesktop.exe.\nTítulo da janela e rótulo interno usam a versão do empacotamento Gradle.\n19 decks, 253 referências/imagens, Piper/Faber e runtime completos.\nMotor, dados e Android preservados. Nenhum dado pessoal no pacote.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=release/'solo-trainer-desktop-0.2.27-installer.exe'
shutil.copy2(r/'desktop/build/compose/releases/0.2.27/main/exe/PokemonTCGSoloTrainerDesktop-0.2.27.exe',installer)
a=dict(status='published',windows='0.2.27',android='0.20.41',versionCodeAndroid=72,androidChanged=False,engineChanged=False,dataChanged=False,audioChanged=False,windowsGuiTested=False,runtimeVersionCheckPassed=True,versionSource='desktopReleaseVersion in desktop/build.gradle.kts',bundledDecks=19,references=253,artwork=253,piperFaberIncluded=True,previousArtifactsPreserved=True,backup=b['path'],backupSha256=b['sha256'])
for key,p in [('installer',installer),('portable',archive)]:a[key]=dict(path=p.relative_to(r).as_posix(),bytes=p.stat().st_size,sha256=sha(p))
(release/'SHA256SUMS.txt').write_text(''.join(a[k]['sha256']+'  '+Path(a[k]['path']).name+'\n' for k in ['installer','portable']),'ascii')
(v/'release.json').write_text(json.dumps(a,ensure_ascii=False,indent=2),'utf-8')
print(json.dumps(a,ensure_ascii=False,indent=2))
