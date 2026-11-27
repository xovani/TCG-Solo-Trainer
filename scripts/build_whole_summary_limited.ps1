param([int]$PreviousBuildId)
$ErrorActionPreference='Stop'
$prior=Get-CimInstance Win32_Process -Filter "ProcessId = $PreviousBuildId"
if($prior -and $prior.CommandLine -like '*scripts/gradle.ps1*') { Wait-Process -Id $PreviousBuildId -ErrorAction SilentlyContinue }
$PSScriptRoot | Out-Null
. (Join-Path $PSScriptRoot 'project_paths.ps1')
$trainerRoot=Get-TrainerBuildRoot
$env:TEMP=Join-Path $trainerRoot 'jp'
$env:TMP=$env:TEMP
$PID | Set-Content (Join-Path $trainerRoot 'artifacts/validation/piper-whole-summary/build.pid')
$arguments=@(':shared:test','--tests','br.com.solotrainer.presentation.BotTurnNarrativeTest.botOwnershipIsImplicitButPlayerInteractionAlwaysNamesThePlayer',
 ':desktop:test','--tests','br.com.solotrainer.desktop.PiperWholeSummaryTest.wholeSummaryIsSynthesizedExactlyOnceAndPlayedOnlyAfterItIsComplete',
 '--tests','br.com.solotrainer.desktop.DesktopAudioTest.victoryAndDefeatUseSystemGainEvenWhenMusicIsDisabledAtZero',
 ':app:assembleDebug',':desktop:createDistributable',':desktop:packageExe','-x',':app:testDebugUnitTest','--offline','--no-daemon','-Pkotlin.compiler.execution.strategy=in-process')
& (Join-Path $PSScriptRoot 'gradle.ps1') @arguments
exit $LASTEXITCODE
