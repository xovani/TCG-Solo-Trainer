param([switch]$SkipBuild)
$ErrorActionPreference='Stop'
$root=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$folder=Join-Path $root 'artifacts\validation\desktop-foundation'
New-Item -ItemType Directory -Path $folder -Force | Out-Null
$status=Join-Path $folder 'STATUS.txt'
$log=Join-Path $folder 'gradle-build.log'
function Mark([string]$phase,[string]$detail){
  $message=('{0} | {1} | {2}' -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'),$phase,$detail)
  Add-Content -LiteralPath $status -Value $message -Encoding UTF8
  Write-Host $message
}
Mark 'START' 'Validation of approved stages 1-3; no deletion or installation'
$backup=Join-Path $root 'artifacts\backups\before-desktop-foundation-20261114-091415.zip'
if(-not (Test-Path -LiteralPath $backup)){ Mark 'FAILED' 'Foundation backup not found'; exit 2 }
$hash=(Get-FileHash -LiteralPath $backup -Algorithm SHA256).Hash
if($hash -ne '6F07DD73C5AE9840517E84CE102087CDB8CC3881FF1A068B498997D81672E6F6'){Mark 'FAILED' 'Backup SHA mismatch';exit 3}
Mark 'BACKUP_OK' $hash
if(-not $SkipBuild){
  Mark 'BUILD_START' 'One Gradle invocation; persistent log to disk'
  $tasks=@(':shared:verifySingleEngineSources',':shared:test',':game-data:verifySharedCardAssets',':desktop:test',':desktop:verifyDesktopOffline',':app:testDebugUnitTest',':app:assembleDebug')
  # Gradle's nonfatal SDK XML warning is written to stderr. Do not promote a
  # warning into a terminating PowerShell exception; inspect Gradle's exit code.
  try{
    $ErrorActionPreference='Continue'
    & (Join-Path $root 'scripts\gradle.ps1') @tasks *>&1 | Tee-Object -FilePath $log -Append
    $result=$LASTEXITCODE
    $ErrorActionPreference='Stop'
  }catch{
    $ErrorActionPreference='Stop'
    Mark 'BUILD_EXCEPTION' $_.Exception.Message
    exit 4
  }
  if($result -ne 0){ Mark 'BUILD_FAILED' "Exit code $result; inspect $log"; exit $result }
  Mark 'BUILD_OK' "All requested tasks successful, log $log"
}
$desktop=Join-Path $root 'desktop\src\main\kotlin\br\com\solotrainer\desktop\Main.kt'
$engine=Join-Path $root 'shared\src\main\kotlin\br\com\solotrainer\domain'
$apk=Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
if(-not ((Test-Path $desktop) -and (Test-Path $engine) -and (Test-Path $apk))){
  Mark 'VALIDATION_FAILED' 'Missing desktop source, shared source, or APK'; exit 5
}
Mark 'FOUNDATION_OK' 'Desktop, unique shared engine, unified assets and Android APK present'
Mark 'DONE' 'Stages 1-3 build validation completed'
