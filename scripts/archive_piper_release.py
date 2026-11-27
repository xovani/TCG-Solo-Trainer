from pathlib import Path
import hashlib,json,zipfile,shutil,subprocess,datetime,xml.etree.ElementTree as ET,wave,os
r=Path(__file__).resolve().parents[1];version='0.2.13'
sha=lambda p:hashlib.file_digest(p.open('rb'),'sha256').hexdigest().upper()
report={'windowsVersion':version,'androidVersion':'0.20.21','androidCode':52,'installed':False,'backup':json.loads((r/'artifacts/validation/piper-backup.json').read_text()),'articunoBackup':json.loads((r/'artifacts/validation/articuno-backup.json').read_text())}
for label,folder,minimum in [('android','app/build/test-results/testDebugUnitTest',601),('shared','shared/build/test-results/test',8),('desktop','desktop/build/test-results/test',53)]:
 suites=[ET.parse(p).getroot() for p in (r/folder).glob('TEST-*.xml')];counts={key:sum(int(s.get(key,'0')) for s in suites) for key in ['tests','failures','errors','skipped']}
 assert counts['tests']>=minimum and all(counts[k]==0 for k in ['failures','errors','skipped']),(label,counts)
 report[label]=counts
issues=ET.parse(r/'app/build/reports/lint-results-debug.xml').getroot().findall('issue');assert not any(i.get('severity') in ['Error','Fatal'] for i in issues)
report['lintWarnings']=sum(i.get('severity')=='Warning' for i in issues)
source=Path('T:/desktop/build/compose/binaries/main/app/PokemonTCGSoloTrainerDesktop')
model=source/'app/resources/piper'
assert (model/'files.sha256').read_bytes()==(r/'desktop/piper-resources/common/piper/files.sha256').read_bytes()
assert (model/'worker.py').read_bytes()==(r/'desktop/piper-resources/common/piper/worker.py').read_bytes()
assert (model/'package-files.sha256').read_bytes()==(r/'desktop/piper-resources/common/piper/package-files.sha256').read_bytes()
for line in (model/'package-files.sha256').read_text().splitlines():
 digest,name=line.split('  ',1);assert sha(model/name).lower()==digest,name
assert (model/'pt_BR-faber-medium.onnx').stat().st_size==63221984
assert all('kokoro' not in str(p.relative_to(source)).lower() and 'sherpa' not in p.name.lower() for p in source.rglob('*'))
main=[p for p in (source/'app').glob('desktop-*.jar') if p.stem.removeprefix('desktop-').isalnum()];assert len(main)==1
with zipfile.ZipFile(main[0]) as z:assert not any('kokoro' in n.lower() or 'sherpa' in n.lower() for n in z.namelist())
assert main[0].read_bytes()==(r/'desktop/build/libs/desktop.jar').read_bytes()
# Native strategy and all catalog/assets remain byte-identical to the pre-TTS baseline.
old=json.loads((r/'artifacts/validation/kokoro-backup.json').read_text())
with zipfile.ZipFile(old['path']) as z:
 preserved=[]
 for n in z.namelist():
  if n.startswith(('shared/src/main/','app/src/main/assets/','app/schemas/')) and n!='shared/src/main/kotlin/br/com/solotrainer/domain/FourDeckEffects.kt':
   assert z.read(n)==(r/n).read_bytes(),n;preserved.append(n)
report['preservation']={'filesCompared':len(preserved),'engineChange':'Only forced-switch respects existing attack-effect protection, including saved continuation; direct damage unchanged','strategyUnchanged':True,'roomSchema':3,'desktopSchema':2}
files=[{'path':p.relative_to(source).as_posix(),'sha256':sha(p),'bytes':p.stat().st_size} for p in sorted(source.rglob('*')) if p.is_file()]
assert not any(x['path'].endswith(('.db','.stsession','.stknowledge')) for x in files)
out=r/'artifacts/releases'/('desktop-'+version);out.mkdir(exist_ok=False)
archive=out/f'solo-trainer-desktop-{version}-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps({'version':version,'files':files},ensure_ascii=False,indent=2))
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows0.2.13\nExtraia TODO o ZIP e abra PokemonTCGSoloTrainerDesktop.exe. Não mova só o EXE.\nPiper oficial1.8.0 e voz brasileira Faber incluídos. Funciona offline, sem instalar Python, modelo ou voz Windows.\nMúsica e voz independentes; Ciente cancela fala. Dados existentes preservados.\nVéu Repelente protege Básicos Rocket, inclusive Articuno, contra efeitos de ataques, não dano direto.\nLicenças e fontes em app/resources/piper/licenses.\n')
with zipfile.ZipFile(archive) as z:assert z.testzip() is None
installer=r/f'desktop/build/compose/binaries/main/exe/PokemonTCGSoloTrainerDesktop-{version}.exe'
target=out/f'solo-trainer-desktop-{version}-installer.exe'
with installer.open('rb') as a,target.open('xb') as b:shutil.copyfileobj(a,b)
# Final ZIP only, relocated, accents and spaces, using bundled Python + native DLLs + model.
portable=r/('Piper portátil-'+datetime.datetime.now().strftime('%H%M%S'));portable.mkdir()
with zipfile.ZipFile(archive) as z:
 for n in z.namelist():assert (portable/n).resolve().is_relative_to(portable.resolve())
 z.extractall(portable)
probe=r/'artifacts/validation/piper-portable-final.json'
env=dict(os.environ);env['PATH']=os.environ.get('SystemRoot','C:/Windows')+'/System32;'+os.environ.get('SystemRoot','C:/Windows')+'/System32/WindowsPowerShell/v1.0'
run=subprocess.run([str(portable/'PokemonTCGSoloTrainerDesktop.exe'),'--check-piper='+str(probe)],cwd=portable,env=env,timeout=180,creationflags=subprocess.CREATE_NO_WINDOW,capture_output=True)
(r/'artifacts/validation/piper-portable-final.stderr.log').write_bytes(run.stderr)
assert run.returncode==0,(run.returncode,run.stderr.decode(errors='replace')[-2000:])
data=json.loads(probe.read_text(encoding='utf-8'));assert data['voice']=='Faber' and data['sampleRate']==22050 and data['samples']>10000
assert Path(data['modelDirectory']).is_relative_to(portable)
with wave.open(str(probe)+'.wav','rb') as w:assert w.getnchannels()==1 and w.getframerate()==22050 and any(w.readframes(w.getnframes()))
report['portableVerification']=data
apk=r/'app/build/outputs/apk/debug/app-debug.apk';sdk=Path(os.environ['USERPROFILE'])/'AndroidDev'
def cert(p):
 t=subprocess.check_output([str(sdk/'jdk-17/bin/java.exe'),'-jar',str(sdk/'build-tools/35.0.0/lib/apksigner.jar'),'verify','--print-certs',str(p)],encoding='utf-8')
 return next(line for line in t.splitlines() if 'SHA-256 digest:' in line)
assert cert(apk)==cert(r/'artifacts/releases/solo-trainer-0.20.20.apk')
badge=subprocess.check_output([str(sdk/'build-tools/35.0.0/aapt.exe'),'dump','badging',str(apk)],encoding='utf-8',errors='replace')
assert "versionCode='52'" in badge and "versionName='0.20.21'" in badge
apktarget=r/'artifacts/releases/solo-trainer-0.20.21.apk'
if apktarget.exists():assert sha(apktarget)==sha(apk)
else:
 with apk.open('rb') as a,apktarget.open('xb') as b:shutil.copyfileobj(a,b)
for key,p in [('portable',archive),('installer',target),('apk',apktarget)]:report[key]={'path':str(p.relative_to(r)),'sha256':sha(p),'bytes':p.stat().st_size}
report['androidSignature']=cert(apk);report['library']={'decks':17,'references':230,'portugueseArtworks':230}
report['provenance']=json.loads((r/'artifacts/validation/piper-provenance.json').read_text())
report['benchmark']=json.loads((r/'artifacts/validation/piper-benchmark.json').read_text(encoding='utf-8'))
(out/'SHA256SUMS.txt').write_text(''.join(report[k]['sha256']+'  '+Path(report[k]['path']).name+'\n' for k in ['portable','installer']),encoding='ascii')
(r/'artifacts/validation/piper-release.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(report,ensure_ascii=False,indent=2))
