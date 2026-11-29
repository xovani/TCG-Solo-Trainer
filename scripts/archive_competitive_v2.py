"""Publish complete Windows packages after the pending-action filter regression checks."""
from pathlib import Path
import json,hashlib,zipfile,shutil,subprocess,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/competitive-v2'
sha=lambda p:hashlib.file_digest(p.open('rb'),'sha256').hexdigest()
assert 'BUILD SUCCESSFUL' in (v/'final3.stdout.log').read_text('utf-8',errors='replace')
b=json.loads((v/'backup.json').read_text('utf-8'));assert sha(Path(b['path']))==b['sha256']
with zipfile.ZipFile(b['path']) as z:assert z.testzip() is None
for n,h in b['protected'].items():assert sha(r/n)==h,n
root=ET.parse(r/'shared/build/test-results/test/TEST-br.com.solotrainer.domain.CompetitivePolicyV2Test.xml').getroot()
counts={k:int(root.get(k,'0')) for k in ['tests','failures','errors','skipped']}
assert counts==dict(tests=3,failures=0,errors=0,skipped=0),counts
with zipfile.ZipFile(b['path']) as z:
 old=z.read('shared/src/main/kotlin/br/com/solotrainer/domain/KotlinStrategicBot.kt').decode('utf-8').replace('\r\n','\n')
 expected=old.replace('class KotlinStrategicBot private constructor','internal class LegacyStrategicBot internal constructor').replace('return KotlinStrategicBot(dice, nanoTime, knowledge.lookup)','return LegacyStrategicBot(dice, nanoTime, knowledge.lookup)')
 for f in ['projection','simulate','position','immediate','readyDamage','resourceValue']:expected=expected.replace('private fun '+f+'(', 'internal fun '+f+'(')
 assert (r/'shared/src/main/kotlin/br/com/solotrainer/domain/LegacyStrategicBot.kt').read_text('utf-8')==expected,'Frozen policy changed'
 oldModels=z.read('shared/src/main/kotlin/br/com/solotrainer/domain/Models.kt').decode('utf-8').replace('\r\n','\n')
 assert oldModels.split('data class BotView(')[0]==(r/'shared/src/main/kotlin/br/com/solotrainer/domain/Models.kt').read_text('utf-8').split('data class BotView(')[0],'GameState changed'
apk=r/'app/build/outputs/apk/debug/app-debug.apk';previous=r/'artifacts/releases/solo-trainer-0.20.39.apk'
metadata=json.loads((apk.parent/'output-metadata.json').read_text('utf-8'))['elements'][0]
assert metadata['versionName']=='0.20.40' and metadata['versionCode']==71
with zipfile.ZipFile(apk) as a,zipfile.ZipFile(previous) as old:
 assert a.testzip() is None
 assets=[n for n in old.namelist() if n.startswith(('assets/','res/raw/')) and not n.endswith('/')]
 for n in assets:assert a.read(n)==old.read(n),n
 dex=b''.join(a.read(n) for n in a.namelist() if n.endswith('.dex'))
 for marker in [b'LegacyStrategicBot',b'CompetitiveTurnPlanner',b'botPolicyVersion']:assert marker in dex,marker
sdk=Path.home()/'AndroidDev'
def cert(path):
 out=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(path)],text=True,encoding='utf-8')
 return next(x for x in out.splitlines() if 'certificate SHA-256 digest:' in x)
assert cert(apk)==cert(previous)
android=r/'artifacts/releases/solo-trainer-0.20.40.apk';assert not android.exists()
build=Path('T:/');assert (build/'settings.gradle.kts').samefile(r/'settings.gradle.kts')
source=build/'desktop/build/compose/releases/0.2.25/main/app/PokemonTCGSoloTrainerDesktop'
assert (source/'PokemonTCGSoloTrainerDesktop.exe').is_file() and (source/'runtime/bin/java.dll').is_file()
for stem in ['desktop','shared','game-data']:
 jars=[p for p in (source/'app').glob(stem+'-*.jar') if p.stem.removeprefix(stem+'-').isalnum()]
 assert len(jars)==1,(stem,jars)
 assert jars[0].read_bytes()==(r/f'{stem}/build/libs/{stem}.jar').read_bytes(),stem
with zipfile.ZipFile(r/'game-data/build/libs/game-data.jar') as z:
 for f in (r/'app/src/main/assets').rglob('*'):
  if f.is_file():assert z.read(f.relative_to(r/'app/src/main/assets').as_posix())==f.read_bytes(),str(f)
 assert len(json.loads(z.read('presets/deck-library.json'))['decks'])==19
 assert len(json.loads(z.read('presets/deck-library-references.json')))==253
 assert len(json.loads(z.read('card-images/index.json')))==253
piper=source/'app/resources/piper'
with zipfile.ZipFile(r/'artifacts/releases/desktop-0.2.24/solo-trainer-desktop-0.2.24-windows.zip') as old:
 for name in ['worker.py','files.sha256','package-files.sha256']:
  assert old.read('app/resources/piper/'+name)==(piper/name).read_bytes(),'Voice changed: '+name
for line in (piper/'package-files.sha256').read_text().splitlines():
 digest,name=line.split('  ',1);assert sha(piper/name).lower()==digest,name
for name in ['worker.py','files.sha256','package-files.sha256']:
 assert (piper/name).read_bytes()==(r/'desktop/piper-resources/common/piper'/name).read_bytes(),name
assert not any('kokoro' in p.relative_to(source).as_posix().lower() for p in source.rglob('*'))
release=r/'artifacts/releases/desktop-0.2.25';assert not release.exists(),'Never overwrite a release'
installerSource=r/'desktop/build/compose/releases/0.2.25/main/exe/PokemonTCGSoloTrainerDesktop-0.2.25.exe';assert installerSource.is_file()
files=[dict(path=p.relative_to(source).as_posix(),sha256=sha(p),bytes=p.stat().st_size) for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(row['path'].endswith(('.db','.stsession','.stknowledge')) for row in files)
release.mkdir();archive=release/'solo-trainer-desktop-0.2.25-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps(dict(version='0.2.25',files=files),ensure_ascii=False,indent=2))
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows 0.2.25\nExtraia todo o ZIP e abra PokemonTCGSoloTrainerDesktop.exe.\n19 decks e253 referências/imagens PT. Piper/Faber e runtime completos.\nBOT V2 nas novas partidas: Intermediário utiliza o Competitivo anterior; Competitivo planeja sequências, Prêmios e ameaças públicas. Partidas anteriores preservam a política antiga. MD1/MD3 e demais funcionalidades mantidos.\nNão precisa instalar Python ou voz do Windows. Dados pessoais/partidas não fazem parte deste pacote.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=release/'solo-trainer-desktop-0.2.25-installer.exe';shutil.copy2(installerSource,installer)
with android.open('xb') as out:out.write(apk.read_bytes())
(android.with_suffix('.sha256')).write_text(sha(android)+'  '+android.name+'\n','ascii')
a=dict(status='published',missingPreviousFiles=[n for n in b['files'] if not (r/n).is_file()],modifiedPreviousFiles=[n for n,h in b['files'].items() if (r/n).is_file() and sha(r/n)!=h],windows='0.2.25',android='0.20.40',versionCodeAndroid=71,androidChanged=True,sharedChanged=True,storeChanged=False,desktopSchema=2,botStrategyChanged=True,cardEffectsChanged=False,legacySourceVerified=True,sessionPolicyVersioned=True,policyVersion=2,assetsAudioIdentical=len(assets),signature=cert(android),audioChanged=False,tests=counts,testSeconds=float(root.get('time','0')),backup=b['path'],backupSha256=b['sha256'],protectedFilesVerified=len(b['protected']),bundledDecks=19,references=253,artwork=253,piperFaberIncluded=True,windowsGuiTested=False,installed=False,realGamesUsed=False,fullSuiteExecuted=False)
for key,p in [('portable',archive),('installer',installer),('apk',android)]:a[key]=dict(path=p.relative_to(r).as_posix(),sha256=sha(p),bytes=p.stat().st_size)
(release/'SHA256SUMS.txt').write_text(''.join(a[k]['sha256']+'  '+Path(a[k]['path']).name+'\n' for k in ['installer','portable']),'ascii')
assert not a['missingPreviousFiles']
(v/'release.json').write_text(json.dumps(a,ensure_ascii=False,indent=2),'utf-8')
print(json.dumps(a,ensure_ascii=False,indent=2))
