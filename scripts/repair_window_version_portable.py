from pathlib import Path
import json,zipfile,hashlib
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/window-version';a=json.loads((v/'release.json').read_text('utf-8'))
sha=lambda p:hashlib.file_digest(p.open('rb'),'sha256').hexdigest()
p=r/a['portable']['path'];assert sha(p)==a['portable']['sha256']
saved=v/'portable-long-path-incomplete.zip';assert not saved.exists()
assert p.resolve().is_relative_to(r.resolve()) and saved.resolve().is_relative_to(r.resolve())
p.rename(saved)
source=Path('T:/desktop/build/compose/releases/0.2.27/main/app/PokemonTCGSoloTrainerDesktop')
assert (Path('T:/')/'desktop/build.gradle.kts').read_bytes()==(r/'desktop/build.gradle.kts').read_bytes()
files=[dict(path=x.relative_to(source).as_posix(),bytes=x.stat().st_size,sha256=sha(x)) for x in sorted(source.rglob('*')) if x.is_file()]
with zipfile.ZipFile(r/'artifacts/releases/desktop-0.2.26/solo-trainer-desktop-0.2.26-windows.zip') as old:
 current={x['path'] for x in files};expected=set(old.namelist())-{'manifesto-arquivos.json','Instalar.ps1','Instalar.cmd','LEIA-ME.txt'}
 missing=sorted(expected-current)
 assert all(n.startswith(('app/desktop-','app/skiko-awt-runtime-windows-x64-')) and n.endswith('.jar') for n in missing),missing
 for row in files:
  n=row['path']
  if n.startswith(('app/resources/','runtime/')):assert old.read(n)==(source/n).read_bytes(),n
piper=source/'app/resources/piper'
for line in (piper/'package-files.sha256').read_text().splitlines():
 digest,n=line.split('  ',1);assert sha(piper/n)==digest,n
with zipfile.ZipFile(saved) as old,zipfile.ZipFile(p,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps(dict(version='0.2.27',files=files),ensure_ascii=False,indent=2))
 for n in ['Instalar.ps1','Instalar.cmd','LEIA-ME.txt']:z.writestr(n,old.read(n))
with zipfile.ZipFile(p) as z:assert z.testzip() is None
assert not any(row['path'].endswith(('.db','.stsession','.stknowledge')) for row in files)
a['portable']=dict(path=p.relative_to(r).as_posix(),bytes=p.stat().st_size,sha256=sha(p))
a['portableFilesVerified']=len(files);a['portableLongPathCorrected']=True;a['piperPackageManifestVerified']=True
(v/'release.json').write_text(json.dumps(a,ensure_ascii=False,indent=2),'utf-8')
(p.parent/'SHA256SUMS.txt').write_text(''.join(a[k]['sha256']+'  '+Path(a[k]['path']).name+'\n' for k in ['installer','portable']),'ascii')
print(json.dumps(a,ensure_ascii=False,indent=2))
