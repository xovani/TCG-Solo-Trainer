$ErrorActionPreference='Stop'
. ./scripts/project_paths.ps1
$trainerRoot=Get-TrainerBuildRoot
$env:TEMP=Join-Path $trainerRoot 'jp'
$env:TMP=$env:TEMP
& ./scripts/gradle.ps1 :app:testDebugUnitTest --tests br.com.solotrainer.ui.AndroidFixedBenchTest :game-data:verifySharedCardAssets :desktop:verifyDesktopOffline :app:assembleDebug :desktop:createDistributable :desktop:packageExe --offline --no-daemon '-Pkotlin.compiler.execution.strategy=in-process'
exit $LASTEXITCODE
