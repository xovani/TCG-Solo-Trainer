param([Parameter(ValueFromRemainingArguments = $true)][string[]]$GradleArguments)
$ErrorActionPreference = 'Stop'
$physicalProjectPath = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot 'project_paths.ps1')
$projectPath = Get-TrainerBuildRoot
if (-not $env:JAVA_HOME) {
    $candidateJdk = Join-Path $env:USERPROFILE 'AndroidDev\jdk-17'
    if (Test-Path -LiteralPath (Join-Path $candidateJdk 'bin\java.exe')) { $env:JAVA_HOME = $candidateJdk }
}
if (-not $env:ANDROID_HOME) {
    $candidateSdk = Join-Path $env:USERPROFILE 'AndroidDev'
    if (Test-Path -LiteralPath (Join-Path $candidateSdk 'platforms\android-35\android.jar')) { $env:ANDROID_HOME = $candidateSdk }
}
if (-not $env:GRADLE_USER_HOME -or $env:GRADLE_USER_HOME.TrimEnd('\') -ieq (Join-Path $physicalProjectPath '.gradle-user-home')) { $env:GRADLE_USER_HOME = Join-Path $projectPath '.gradle-user-home' }
$env:ANDROID_USER_HOME = Join-Path $projectPath '.android'
$env:DEBUG = ''
Push-Location -LiteralPath $projectPath
try {
    & .\gradlew.bat @GradleArguments
    exit $LASTEXITCODE
} finally { Pop-Location }
