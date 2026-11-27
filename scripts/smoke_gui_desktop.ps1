$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$exe = Join-Path $root "desktop\build\compose\binaries\main\app\PokemonTCGSoloTrainerDesktop\PokemonTCGSoloTrainerDesktop.exe"
if (-not (Test-Path -LiteralPath $exe)) { throw "EXE Desktop não encontrado." }
$p = Start-Process -FilePath $exe -PassThru
try {
    $title = ""
    for ($i = 0; $i -lt 12; $i++) {
        Start-Sleep -Milliseconds 650
        $live = Get-Process -Id $p.Id -ErrorAction SilentlyContinue
        if (-not $live) { throw "O aplicativo fechou antes de abrir a janela." }
        $title = $live.MainWindowTitle
        if ($title -like "*Pokémon TCG Solo Trainer Desktop*") { break }
    }
    if ($title -notlike "*Pokémon TCG Solo Trainer Desktop*") { throw "Janela não encontrada: $title" }
    Write-Output "GUI_OK PID=$($p.Id) TITLE=$title"
} finally {
    $live = Get-Process -Id $p.Id -ErrorAction SilentlyContinue
    if ($live) {
        [void]$live.CloseMainWindow()
        Start-Sleep -Milliseconds 500
    }
}
