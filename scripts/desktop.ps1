param(
    [ValidateSet("run","test","verify","portable")][string]$Mode = "run"
)
$ErrorActionPreference = "Stop"
$driver = Join-Path $PSScriptRoot "gradle.ps1"
switch ($Mode) {
    "run"      { $targets = @(":desktop:run") }
    "test"     { $targets = @(":shared:test",":game-data:verifySharedCardAssets",":desktop:test",":app:testDebugUnitTest") }
    "verify"   { $targets = @(":desktop:verifyDesktopOffline") }
    "portable" { $targets = @(":desktop:createDistributable") }
}
& $driver @targets
if ($LASTEXITCODE -ne 0) { throw "Falha ao executar modo Desktop: $Mode" }
