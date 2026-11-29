$ErrorActionPreference='Stop'
. ./scripts/project_paths.ps1
$trainerRoot=Get-TrainerBuildRoot
$env:TEMP=Join-Path $trainerRoot 'jp'
$env:TMP=$env:TEMP
& ./scripts/gradle.ps1 :shared:test --tests br.com.solotrainer.domain.CompetitivePolicyV2Test :game-data:verifySharedCardAssets :desktop:verifyDesktopOffline :app:assembleDebug :desktop:createDistributable :desktop:packageExe -x :app:testDebugUnitTest --offline --no-daemon '-Pkotlin.compiler.execution.strategy=in-process'
exit $LASTEXITCODE
