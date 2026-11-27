$ErrorActionPreference = 'Stop'
$missing = @()
. (Join-Path $PSScriptRoot 'project_paths.ps1')
Write-Output "Projeto: $(Split-Path -Parent $PSScriptRoot)"
Write-Output "Caminho de compilação: $(Get-TrainerBuildRoot)"
$pythonCommand = Get-Command python -ErrorAction SilentlyContinue
if ($pythonCommand) { Write-Output "Python Windows: $($pythonCommand.Source)" }
$javaCommand = Get-Command java -ErrorAction SilentlyContinue
if (-not $env:JAVA_HOME) {
    $candidateJdk = Join-Path $env:USERPROFILE 'AndroidDev\jdk-17'
    if (Test-Path -LiteralPath (Join-Path $candidateJdk 'bin\java.exe')) { $env:JAVA_HOME = $candidateJdk }
}
if ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    $javaPath = Join-Path $env:JAVA_HOME 'bin\java.exe'
} elseif ($javaCommand) {
    $javaPath = $javaCommand.Source
} else {
    $javaPath = $null
    $missing += 'JDK 17: instale e configure JAVA_HOME.'
}
if ($javaPath) {
    Write-Output "Java encontrado: $javaPath"
    & $javaPath -version
}
$sdkPath = $env:ANDROID_HOME
if (-not $sdkPath) { $sdkPath = $env:ANDROID_SDK_ROOT }
if (-not $sdkPath -and (Test-Path -LiteralPath (Join-Path $env:USERPROFILE 'AndroidDev\platforms\android-35\android.jar'))) { $sdkPath = Join-Path $env:USERPROFILE 'AndroidDev' }
if (-not $sdkPath) { $sdkPath = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
Write-Output "SDK consultado: $sdkPath"
foreach ($component in @('platforms\android-35\android.jar', 'build-tools\35.0.0\aapt2.exe', 'platform-tools\adb.exe')) {
    if (-not (Test-Path -LiteralPath (Join-Path $sdkPath $component))) {
        $missing += "SDK: componente ausente $component"
    }
}
$wrapperPath = Join-Path $PSScriptRoot '..\gradle\wrapper\gradle-wrapper.jar'
if (-not (Test-Path -LiteralPath $wrapperPath)) { $missing += 'Gradle Wrapper JAR ausente.' }
if ($missing.Count -gt 0) {
    $missing | ForEach-Object { Write-Output "PENDENTE: $_" }
    Write-Output 'Consulte os comandos de instalacao no README.md.'
    exit 1
}
Write-Output 'Ferramentas encontradas. Execute .\scripts\gradle.ps1 assembleDebug e confira a compatibilidade do JDK.'
