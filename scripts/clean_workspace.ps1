param([switch]$Apply)
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path -LiteralPath (Split-Path -Parent $PSScriptRoot)).Path
$rootPrefix = $projectRoot.TrimEnd('\') + '\'
$compilationRoots = @('app\build', 'build', '.gradle', '.kotlin', '.gradle-user-home', '.android', 'gradle') |
    ForEach-Object { [IO.Path]::GetFullPath((Join-Path $projectRoot $_)) }

function Assert-WorkspacePath([string]$Path) {
    $absolute = [IO.Path]::GetFullPath($Path)
    if (-not $absolute.StartsWith($rootPrefix, [StringComparison]::OrdinalIgnoreCase)) {
        throw "Path outside workspace: $absolute"
    }
    foreach ($protectedRoot in $compilationRoots) {
        if ($absolute.Equals($protectedRoot, [StringComparison]::OrdinalIgnoreCase) -or
            $absolute.StartsWith($protectedRoot.TrimEnd('\') + '\', [StringComparison]::OrdinalIgnoreCase)) {
            throw "Compilation path protected; cleanup rejected: $absolute"
        }
    }
    if (Test-Path -LiteralPath $absolute) {
        $item = Get-Item -LiteralPath $absolute -Force
        if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw "Link rejected: $absolute" }
        if ($item.PSIsContainer) {
            $links = @(Get-ChildItem -LiteralPath $absolute -Recurse -Force -ErrorAction Stop |
                Where-Object { $_.Attributes -band [IO.FileAttributes]::ReparsePoint })
            if ($links.Count -gt 0) { throw "Directory contains links; not deleting: $absolute" }
        }
    }
    return $absolute
}

# Fixed disposable paths only. Never delete Android signing keys, backup archives,
# wrapper configuration/JAR, source/test assets or catalogue-generator inputs.
$relativeTargets = @(
    # Build outputs, tool distributions, dependencies and caches must be preserved.
    'artifacts\references\litert',
    'artifacts\references\rulebook-current-ptbr.pdf', 'artifacts\references\rulebook-me02.pdf',
    'artifacts\dialga-cached-references.json', 'artifacts\dialga-saved-deck.json'
)
$version = [regex]::Match((Get-Content -LiteralPath (Join-Path $projectRoot 'app\build.gradle.kts') -Raw), 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
if ($version -notmatch '^\d+\.\d+\.\d+$') { throw 'App version unavailable; cleanup aborted.' }
$parts = $version.Split('.')
$capturePrefix = "v$($parts[0])$($parts[1])-"
$deviceFolder = Join-Path $projectRoot 'artifacts\device'
if (Test-Path -LiteralPath $deviceFolder) {
    $captures = @(Get-ChildItem -LiteralPath $deviceFolder -File)
    $hasCurrentCapture = @($captures | Where-Object { $_.Name.StartsWith($capturePrefix) }).Count -gt 0
    $captures | Where-Object {
        $hasCurrentCapture -and
        $_.Extension -in @('.png', '.json') -and -not $_.Name.StartsWith($capturePrefix)
    } | ForEach-Object { $relativeTargets += $_.FullName.Substring($rootPrefix.Length) }
}
$backups = Join-Path $projectRoot 'artifacts\backups'
if (Test-Path -LiteralPath $backups) {
    Get-ChildItem -LiteralPath $backups -Directory | Where-Object {
        $_.Name.EndsWith('-inspection') -and $_.Name -ne 's23-post-04-inspection'
    } | ForEach-Object { $relativeTargets += $_.FullName.Substring($rootPrefix.Length) }
}
$targets = @($relativeTargets | ForEach-Object { Assert-WorkspacePath (Join-Path $projectRoot $_) } |
    Where-Object { Test-Path -LiteralPath $_ })
function Total-Bytes {
    $measure = Get-ChildItem -LiteralPath $projectRoot -Recurse -Force -File -ErrorAction Stop | Measure-Object Length -Sum
    return [long]$measure.Sum
}
$beforeBytes = Total-Bytes
$plannedBytes = [long]0
foreach ($target in $targets) {
    $item = Get-Item -LiteralPath $target -Force
    $size = if ($item.PSIsContainer) { (Get-ChildItem -LiteralPath $target -Recurse -Force -File | Measure-Object Length -Sum).Sum } else { $item.Length }
    $plannedBytes += [long]$size
}
Write-Output ("Workspace: {0:N2} MiB; disposable: {1:N2} MiB; targets: {2}" -f ($beforeBytes / 1MB), ($plannedBytes / 1MB), $targets.Count)
if (-not $Apply) { Write-Output 'Preview only. Build outputs, Gradle/Kotlin distributions, dependencies and caches are preserved. No automatic cleanup is authorized.'; exit 0 }

# Keep hashes of the actual source, signing identity, wrapper and every original backup.
$protectedFiles = @()
foreach ($folder in @('app\src', 'app\schemas', 'gradle', 'scripts', 'docs', '.vscode')) {
    $path = Join-Path $projectRoot $folder
    if (Test-Path -LiteralPath $path) { $protectedFiles += Get-ChildItem -LiteralPath $path -Recurse -Force -File }
}
$protectedFiles += Get-ChildItem -LiteralPath $projectRoot -File | Where-Object { $_.Name -notin @('README.md', 'PROGRESSO.md') }
$protectedFiles += Get-Item -LiteralPath (Join-Path $projectRoot 'app\build.gradle.kts')
$protectedFiles += Get-ChildItem -LiteralPath $backups -File
$key = Join-Path $projectRoot '.android\debug.keystore'
if (Test-Path -LiteralPath $key) { $protectedFiles += Get-Item -LiteralPath $key }
$originalHashes = @{}
foreach ($file in $protectedFiles) { $originalHashes[$file.FullName] = (Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash }

$apk = Join-Path $projectRoot 'app\build\outputs\apk\debug\app-debug.apk'
if (Test-Path -LiteralPath $apk) {
    $releaseFolder = Assert-WorkspacePath (Join-Path $projectRoot 'artifacts\releases')
    New-Item -ItemType Directory -Path $releaseFolder -Force | Out-Null
    $savedApk = Assert-WorkspacePath (Join-Path $releaseFolder "solo-trainer-$version-debug.apk")
    $apkHash = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash
    if ((Test-Path -LiteralPath $savedApk) -and (Get-FileHash -LiteralPath $savedApk -Algorithm SHA256).Hash -ne $apkHash) {
        throw 'An APK with the same version and different content is already archived; cleanup aborted.'
    }
    Copy-Item -LiteralPath $apk -Destination $savedApk -Force
    if ((Get-FileHash -LiteralPath $savedApk -Algorithm SHA256).Hash -ne $apkHash) { throw 'APK verification failed.' }
    Write-Output "APK preserved: $savedApk ($apkHash)"
}
$failures = @()
foreach ($target in $targets) {
    $checked = Assert-WorkspacePath $target
    # The validated absolute target is extended only after the workspace/link checks.
    # Windows PowerShell otherwise fails on Gradle paths longer than MAX_PATH.
    try { Remove-Item -LiteralPath ('\\?\' + $checked) -Recurse -Force -ErrorAction Stop }
    catch { $failures += $checked; Write-Warning "Could not fully remove $checked : $($_.Exception.Message)" }
}
foreach ($path in $originalHashes.Keys) {
    if (-not (Test-Path -LiteralPath $path) -or (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash -ne $originalHashes[$path]) {
        throw "Protected file changed or missing: $path"
    }
}
$afterBytes = Total-Bytes
Write-Output ("After: {0:N2} MiB; freed: {1:N2} MiB. Protected files verified: {2}." -f ($afterBytes / 1MB), (($beforeBytes - $afterBytes) / 1MB), $originalHashes.Count)
if ($failures.Count -gt 0) { throw "Some generated files could not be fully removed: $($failures.Count) target(s)." }
