from pathlib import Path
import hashlib,json
r=Path(__file__).resolve().parents[1];base=r/'desktop/piper-resources/common/piper'
sha=lambda p:hashlib.file_digest(p.open('rb'),'sha256').hexdigest()
files=[p for p in sorted(base.rglob('*')) if p.is_file() and p.name not in ['files.sha256','package-files.sha256']]
required={'worker.py','pt_BR-faber-medium.onnx','pt_BR-faber-medium.onnx.json','runtime/python313.zip'}
critical=[]
for p in files:
 name=p.relative_to(base).as_posix()
 if name in required or p.suffix in ['.dll','.pyd','.exe'] or (name.startswith('runtime/Lib/site-packages/piper/') and p.suffix=='.py') or ('espeak-ng-data/' in name and (p.name in ['phondata','phontab','phonindex','pt_dict'] or '/lang/roa/pt' in name)):
  critical.append(p)
entries={p:sha(p)+'  '+p.relative_to(base).as_posix() for p in files}
(base/'package-files.sha256').write_text('\n'.join(entries[p] for p in files)+'\n',encoding='utf-8')
(base/'files.sha256').write_text('\n'.join(entries[p] for p in critical)+'\n',encoding='utf-8')
p=r/'artifacts/validation/piper-provenance.json';metadata=json.loads(p.read_text());metadata['startupVerification']={'criticalFiles':len(critical),'fullPackageFiles':len(files),'criticalManifestSha256':sha(base/'files.sha256'),'packageManifestSha256':sha(base/'package-files.sha256')};metadata['resourceBytes']=sum(p.stat().st_size for p in base.rglob('*') if p.is_file());p.write_text(json.dumps(metadata,indent=2))
print('Startup:',len(critical),'critical files; complete portable verification:',len(files),'files.')
