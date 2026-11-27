from pathlib import Path
import hashlib, json, zipfile, datetime
root=Path(__file__).resolve().parents[1]
stamp=datetime.datetime.now().strftime('%Y%m%d-%H%M%S')
out=root/'artifacts/backups'/f'before-desktop-foundation-{stamp}.zip'
include=['app/src','app/build.gradle.kts','app/schemas','gradle','gradlew','gradlew.bat','gradle.properties','settings.gradle.kts','build.gradle.kts','AGENTS.md','README.md','PROGRESSO.md','CONTEXTO_PROJETO.md','CODEX_POKEMON_TCG_SOLO_INSTRUCOES.md','scripts/gradle.ps1','scripts/project_paths.ps1']
files=[]
for entry in include:
 p=root/entry
 if p.is_file():files.append(p)
 elif p.is_dir(): files += [f for f in p.rglob('*') if f.is_file()]
assert len(files)>=300,len(files)
manifest={}
with zipfile.ZipFile(out,'x',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for p in sorted(files):
  name=p.relative_to(root).as_posix()
  raw=p.read_bytes()
  z.writestr(name,raw)
  manifest[name]=hashlib.sha256(raw).hexdigest().upper()
 z.writestr('backup-manifest.sha256.json',json.dumps(manifest,indent=2))
with zipfile.ZipFile(out) as z:
 assert z.testzip() is None
 saved=json.loads(z.read('backup-manifest.sha256.json'))
 assert saved==manifest
 for p in ['app/build.gradle.kts','settings.gradle.kts','app/src/main/assets/presets/deck-library.json']:
  assert hashlib.sha256(z.read(p)).hexdigest().upper()==manifest[p]
details={'archive':str(out),'sha256':hashlib.sha256(out.read_bytes()).hexdigest().upper(),
 'items':len(manifest),'bytes':out.stat().st_size,'originalFilesTotalBytes':sum(p.stat().st_size for p in files),
 'androidReleaseVersion':'0.20.16','excluded':['build','gradle caches','installed tablet data','historical backups','release APKs'],
 'reason':'pre-migration backup; no deletion/cleaning of existing user assets'}
report=root/'artifacts/backups'/f'before-desktop-foundation-{stamp}.json'
report.write_text(json.dumps(details,indent=2,ensure_ascii=False),encoding='utf-8')
print(json.dumps(details,ensure_ascii=False,indent=2))
