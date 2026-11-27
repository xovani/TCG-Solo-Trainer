param([switch]$Launch)
$ErrorActionPreference='Stop'
$source=[IO.Path]::GetFullPath($PSScriptRoot)
$manifestPath=Join-Path $source 'manifesto-arquivos.json'
if(-not(Test-Path -LiteralPath $manifestPath)){throw 'Extraia todo o pacote antes de instalar.'}
$manifest=Get-Content -LiteralPath $manifestPath -Raw -Encoding UTF8 | ConvertFrom-Json
if($manifest.version -ne '0.2.13'){throw 'Versão do pacote incompatível com este instalador.'}
foreach($entry in $manifest.files){
    if([IO.Path]::IsPathRooted($entry.path) -or $entry.path.Contains(':')){throw 'Caminho inseguro no manifesto.'}
    $file=[IO.Path]::GetFullPath((Join-Path $source $entry.path))
    if(-not $file.StartsWith($source.TrimEnd('\')+'\',[StringComparison]::OrdinalIgnoreCase)){throw 'Caminho fora do pacote.'}
    if(-not(Test-Path -LiteralPath $file -PathType Leaf)){throw ('Arquivo ausente: '+$entry.path)}
    if((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $entry.sha256){throw ('Arquivo corrompido: '+$entry.path)}
}
$programRoot=Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Programs\PokemonTCGSoloTrainer'
$destination=Join-Path $programRoot '0.2.13'
New-Item -ItemType Directory -Path $destination -Force | Out-Null
foreach($entry in $manifest.files){
    $target=Join-Path $destination $entry.path
    New-Item -ItemType Directory -Path ([IO.Path]::GetDirectoryName($target)) -Force | Out-Null
    Copy-Item -LiteralPath (Join-Path $source $entry.path) -Destination $target -Force
}
$exe=Join-Path $destination 'PokemonTCGSoloTrainerDesktop.exe'
$menu=Join-Path ([Environment]::GetFolderPath('Programs')) 'Pokemon TCG Solo Trainer'
New-Item -ItemType Directory -Path $menu -Force | Out-Null
$shell=New-Object -ComObject WScript.Shell
$shortcut=$shell.CreateShortcut((Join-Path $menu 'Pokemon TCG Solo Trainer.lnk'))
$shortcut.TargetPath=$exe;$shortcut.WorkingDirectory=$destination;$shortcut.Save()
Write-Host ('Instalado para este usuário em '+$destination)
Write-Host 'Dados e versões anteriores foram preservados. Abra pelo menu Iniciar.'
if($Launch){Start-Process -FilePath $exe -WorkingDirectory $destination}
