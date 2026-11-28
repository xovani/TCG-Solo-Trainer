$ErrorActionPreference='Stop'
. ./scripts/project_paths.ps1
$trainerRoot=Get-TrainerBuildRoot
$env:TEMP=Join-Path $trainerRoot 'jp'
$env:TMP=$env:TEMP
& ./scripts/gradle.ps1 :desktop:test --tests br.com.solotrainer.desktop.DesktopPendingActionsTest :game-data:verifySharedCardAssets :desktop:verifyDesktopOffline :desktop:createDistributable :desktop:packageExe --offline --no-daemon '-Pkotlin.compiler.execution.strategy=in-process'
exit $LASTEXITCODE
