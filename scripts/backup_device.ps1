param([Parameter(Mandatory=$true)][ValidatePattern('^[a-zA-Z0-9_-]+$')][string]$Name)
$ErrorActionPreference = 'Stop'
$adbPath = Join-Path $env:USERPROFILE 'AndroidDev\platform-tools\adb.exe'
$target = Join-Path (Split-Path -Parent $PSScriptRoot) 'artifacts\backups'
New-Item -ItemType Directory -Path $target -Force | Out-Null
& $adbPath shell am force-stop br.com.solotrainer
if ($LASTEXITCODE -ne 0) { throw 'Could not stop app for consistent backup.' }
& $adbPath shell run-as br.com.solotrainer tar -cf cache/codex-backup.tar databases files
if ($LASTEXITCODE -ne 0) { throw 'Could not create app-owned backup.' }
$encoded = & $adbPath shell run-as br.com.solotrainer base64 cache/codex-backup.tar
if ($LASTEXITCODE -ne 0) { throw 'Could not read app-owned backup.' }
$destination = Join-Path $target "$Name.tar"
[System.IO.File]::WriteAllBytes($destination, [Convert]::FromBase64String(($encoded -join '')))
& $adbPath shell run-as br.com.solotrainer rm cache/codex-backup.tar
if ($LASTEXITCODE -ne 0) { throw 'Could not remove temporary app-cache archive.' }
Get-FileHash -LiteralPath $destination -Algorithm SHA256
