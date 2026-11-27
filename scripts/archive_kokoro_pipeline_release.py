from pathlib import Path
import hashlib,json,zipfile,shutil
r=Path(__file__).resolve().parents[1]
version='0.2.12'
source=r/'desktop/build/compose/binaries/main/app/PokemonTCGSoloTrainerDesktop'
out=r/'artifacts/releases'/('desktop-'+version);out.mkdir(exist_ok=False)
sha=lambda p:hashlib.file_digest(p.open('rb'),'sha256').hexdigest().upper()
files=[{'path':p.relative_to(source).as_posix(),'sha256':sha(p),'bytes':p.stat().st_size} for p in sorted(source.rglob('*')) if p.is_file()]
archive=out/f'solo-trainer-desktop-{version}-windows.zip'
with zipfile.ZipFile(archive,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for row in files:z.write(source/row['path'],row['path'])
 z.writestr('manifesto-arquivos.json',json.dumps({'version':version,'files':files},ensure_ascii=False,indent=2))
 z.write(r/'scripts/install_desktop_user.ps1','Instalar.ps1')
 z.writestr('Instalar.cmd','@echo off\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar.ps1"\r\npause\r\n')
 z.writestr('LEIA-ME.txt','Pokémon TCG Solo Trainer Windows0.2.12\nExtraia TODO o ZIP e abra PokemonTCGSoloTrainerDesktop.exe. Não copie apenas o EXE.\nJava, Kokoro, modelo e voz pf_dora incluídos para uso offline.\nVoz é preparada silenciosamente ao abrir; primeiro trecho menor e preparação dos próximos durante reprodução. Ciente cancela.\nPreferências e partidas Windows são preservadas em %LOCALAPPDATA%/PokemonTCGSoloTrainer/trainer-desktop.db.\nEsta atualização foi compilada sem executar testes por solicitação do usuário. Não foi instalada automaticamente.\n')
installer=r/f'desktop/build/compose/binaries/main/exe/PokemonTCGSoloTrainerDesktop-{version}.exe'
target=out/f'solo-trainer-desktop-{version}-installer.exe'
with installer.open('rb') as a,target.open('xb') as b:shutil.copyfileobj(a,b)
release={'windowsVersion':version,'androidVersion':'0.20.20','androidCode':51,'testsExecuted':False,'reason':'Dispensados explicitamente pelo usuário nesta atualização. Não reutilizar resultado de655 testes da0.2.11 como validação da0.2.12.','runtimeOrGuiTestExecuted':False,'installed':False,'backup':json.loads((r/'artifacts/validation/kokoro-pipeline-backup.json').read_text()),'changes':['Pré-carregamento silencioso no início','Primeiro trecho limitado a65 caracteres; seguintes150','Um trecho em reprodução e no máximo um preparado simultaneamente','Ciente cancela geração e reprodução sem entregar resultados antigos'],'library':{'decks':17,'references':230,'portugueseArtworks':230}}
for k,p in [('portable',archive),('installer',target)]:release[k]={'path':str(p.relative_to(r)),'bytes':p.stat().st_size,'sha256':sha(p)}
(out/'SHA256SUMS.txt').write_text(''.join(release[k]['sha256']+'  '+Path(release[k]['path']).name+'\n' for k in ['portable','installer']),encoding='ascii')
(r/'artifacts/validation/kokoro-pipeline-release.json').write_text(json.dumps(release,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(release,ensure_ascii=False,indent=2))
