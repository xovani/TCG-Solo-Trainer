"""Publish MD1/MD3 for both platforms after three selected Android/Desktop cases."""
from pathlib import Path
import os,json,hashlib,zipfile,shutil,subprocess,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/match-series'
sha=lambda p:hashlib.file_digest(Path(p).open('rb'),'sha256').hexdigest()
assert 'BUILD SUCCESSFUL' in (v/'final2.stdout.log').read_text('utf-8',errors='replace')
b=json.loads((v/'backup.json').read_text('utf-8'));assert sha(b['path'])==b['sha256']
with zipfile.ZipFile(b['path']) as z:assert z.testzip() is None
missing=[n for n in b['files'] if not (r/n).is_file()];assert not missing,missing
modified=[n for n,h in b['files'].items() if sha(r/n)!=h]
for n,h in b['stable'].items():assert sha(n)==h,n
for n,h in b['files'].items():
 if '/schemas/' in n or n.endswith(('DesktopStore.kt','DesktopAudio.kt','AndroidSpeech.kt','RulesSupport.kt','DeckEffects.kt','NovemberEffects.kt','LeagueDeckEffects.kt','.keystore')):assert sha(r/n)==h,n
for n,h in b['files'].items():
 if (n.startswith(('app/src/main/assets/','shared/src/main/')) and n not in {'shared/src/main/kotlin/br/com/solotrainer/domain/TrainingSession.kt','shared/src/main/kotlin/br/com/solotrainer/domain/SessionTransfer.kt','shared/src/main/kotlin/br/com/solotrainer/domain/MatchClock.kt'}) or n.endswith(('/RulesSupport.kt','/DeckEffects.kt','/NovemberEffects.kt','/LeagueDeckEffects.kt')):assert sha(r/n)==h,n
with zipfile.ZipFile(b['path']) as z:
 old=z.read('shared/src/main/kotlin/br/com/solotrainer/domain/KotlinStrategicBot.kt').decode('utf-8').replace('\r\n','\n')
 expected=old.replace('effectKnowledge = v.effectKnowledge)','effectKnowledge = v.effectKnowledge,attackReductions=v.attackReductions,repeatAttackPokemon=v.repeatAttackPokemon)')
 assert (r/'shared/src/main/kotlin/br/com/solotrainer/domain/KotlinStrategicBot.kt').read_text('utf-8')==expected,'Unexpected strategy change'
roots=[ET.parse(r/name).getroot() for name in ['app/build/test-results/testDebugUnitTest/TEST-br.com.solotrainer.ui.MatchSeriesTest.xml','desktop/build/test-results/test/TEST-br.com.solotrainer.desktop.DesktopMatchSeriesTest.xml']]
counts={k:sum(int(x.get(k,0)) for x in roots) for k in ['tests','failures','errors','skipped']}
assert counts==dict(tests=3,failures=0,errors=0,skipped=0),counts
apk=r/'app/build/outputs/apk/debug/app-debug.apk';old=r/'artifacts/releases/solo-trainer-0.20.37.apk'
metadata=json.loads((apk.parent/'output-metadata.json').read_text('utf-8'))['elements'][0]
assert metadata['versionName']=='0.20.38' and metadata['versionCode']==69
changedAssets={'assets/presets/deck-library.json','assets/presets/deck-library-references.json','assets/card-images/index.json'}
with zipfile.ZipFile(apk) as a,zipfile.ZipFile(old) as o:
 assert a.testzip() is None
 previous=[n for n in o.namelist() if n.startswith(('assets/','res/raw/')) and not n.endswith('/')]
 for n in previous:
  if n not in changedAssets:assert a.read(n)==o.read(n),n
 for file in (r/'app/src/main/assets').rglob('*'):
  if file.is_file():assert a.read('assets/'+file.relative_to(r/'app/src/main/assets').as_posix())==file.read_bytes(),str(file)
 manifest=json.loads(a.read('assets/presets/deck-library.json'));assert len(manifest['decks'])==19
 assert not any(x['id']=='preset-lucario-hariyama-v1' for x in manifest['decks'])
 assert len(json.loads(a.read('assets/presets/deck-library-references.json')))==253
 assert len(json.loads(a.read('assets/card-images/index.json')))==253
sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
def cert(p):
 out=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(p)],text=True,encoding='utf-8')
 return next(x for x in out.splitlines() if 'certificate SHA-256 digest:' in x)
assert cert(apk)==cert(old)
build=Path('T:/');assert (build/'settings.gradle.kts').samefile(r/'settings.gradle.kts'),'Build alias points elsewhere'
source=build/'desktop/build/compose/releases/0.2.23/main/app/PokemonTCGSoloTrainerDesktop'
assert (source/'PokemonTCGSoloTrainerDesktop.exe').is_file() and (source/'runtime/bin/java.dll').is_file()
for stem in ['desktop','shared','game-data']:
 jars=[p for p in (source/'app').glob(stem+'-*.jar') if p.stem.removeprefix(stem+'-').isalnum()]
 assert len(jars)==1,(stem,jars)
 assert jars[0].read_bytes()==(r/f'{stem}/build/libs/{stem}.jar').read_bytes(),stem
with zipfile.ZipFile(r/'game-data/build/libs/game-data.jar') as z:
 for f in (r/'app/src/main/assets').rglob('*'):
  if f.is_file():assert z.read(f.relative_to(r/'app/src/main/assets').as_posix())==f.read_bytes(),str(f)
piper=source/'app/resources/piper'
for line in (piper/'package-files.sha256').read_text().splitlines():
 digest,name=line.split('  ',1);assert sha(piper/name).lower()==digest,name
for name in ['worker.py','files.sha256','package-files.sha256']:
 assert (piper/name).read_bytes()==(r/'desktop/piper-resources/common/piper'/name).read_bytes(),name
assert not any('kokoro' in p.relative_to(source).as_posix().lower() for p in source.rglob('*'))
release=r/'artifacts/releases/desktop-0.2.23';assert not release.exists(),'Never overwrite release'
android=r/'artifacts/releases/solo-trainer-0.20.38.apk';assert not android.exists(),'Never overwrite release'
installerSource=r/'desktop/build/compose/releases/0.2.23/main/exe/PokemonTCGSoloTrainerDesktop-0.2.23.exe';assert installerSource.is_file()
files=[dict(path=p.relative_to(source).as_posix(),sha256=sha(p),bytes=p.stat().st_size) for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(row['path'].endswith(('.db','.stsession','.stknowledge')) for row in files)
release.mkdir();archive=release/'solo-trainer-desktop-0.2.23-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps(dict(version='0.2.23',files=files),ensure_ascii=False,indent=2))
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows 0.2.23\nExtraia todo o ZIP e abra PokemonTCGSoloTrainerDesktop.exe.\n19 decks e253 referências/imagens PT. Piper/Faber e runtime incluídos.\nMD1 de30min sem prorrogação. MD3 de50min, placar e prorrogação de3turnos/10min. Histórico por ator, Banco fixo e recursos anteriores preservados.\nNão é necessário instalar Python ou voz do Windows.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=release/'solo-trainer-desktop-0.2.23-installer.exe';shutil.copy2(installerSource,installer)
with android.open('xb') as f:f.write(apk.read_bytes())
report=dict(android='0.20.38',versionCode=69,windows='0.2.23',backup=b['path'],backupSha256=b['sha256'],previousFiles=len(b['files']),modifiedPreviousFiles=modified,missingPreviousFiles=[],tests=counts,distinctTestCases=3,bundledDecks=19,references=253,portugueseArtwork=253,roomSchema=3,desktopSchema=2,strategyWeightsChanged=False,botProjectionChanged=True,sharedEngineChanged=True,signature=cert(android),previousAssetsAndAudioPreserved=len(previous)-len(changedAssets),physicalDeviceTested=False,deviceInstalled=False)
report['newImplementationFiles']=[p.relative_to(r).as_posix() for base in ['shared/src','app/src','desktop/src','scripts','docs'] for p in (r/base).rglob('*') if p.is_file() and p.relative_to(r).as_posix() not in b['files']]
report.update(rulesChanged=True,cardEffectRulesChanged=False,eventMetadataChanged=False,botProjectionChanged=False,sharedEngineChanged=True,existingCardExecutorChanged=False,sessionMetadataChanged=True,matchClockExtended=True,androidLayoutChanged=False,matchSeriesAdded=True)
for key,p in [('apk',android),('portable',archive),('installer',installer)]:report[key]=dict(path=str(p.relative_to(r)),sha256=sha(p),bytes=p.stat().st_size)
(release/'SHA256SUMS.txt').write_text(''.join(report[k]['sha256']+'  '+Path(report[k]['path']).name+'\n' for k in ['installer','portable']),'ascii')
(r/'artifacts/releases/solo-trainer-0.20.38.sha256').write_text(sha(android)+'  '+android.name+'\n','ascii')
(v/'release.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf-8')
(v/'STATUS.txt').write_text('Concluído:3casos aprovados; APK, instalador eZIP publicados. Ver release.json e docs/MD1_MD3_02038.md. Sem instalação em aparelho.\n','utf-8')
print(json.dumps(report,ensure_ascii=False,indent=2),flush=True)
