param([int]$PreviousBuildId)
$ErrorActionPreference='Stop'
if(Get-Process -Id $PreviousBuildId -ErrorAction SilentlyContinue){Wait-Process -Id $PreviousBuildId}
& ./scripts/validate_match_series.ps1
exit $LASTEXITCODE
