# Caminhos derivados da localização do script; não dependem da pasta aberta no terminal.
function Get-TrainerBuildRoot {
    $projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..')).TrimEnd('\')
    if ($projectRoot -match '^[A-Za-z]:$') { $projectRoot += '\' }
    if ($projectRoot.Length -lt 60) { return $projectRoot }
    # Alias reversível para evitar limites legados de caminho do Windows/Gradle.
    # Não move arquivos, não limpa caches e não substitui unidades existentes.
    $mappings = @(& subst.exe)
    foreach ($entry in $mappings) {
        if ($entry -match '^([A-Z]):\\: => (.+)$' -and $Matches[2].TrimEnd('\') -ieq $projectRoot) {
            return "$($Matches[1]):\"
        }
    }
    foreach ($letter in @('T','U','V','W','X','Y','Z')) {
        $driveRoot = "${letter}:\"
        if ((Test-Path -LiteralPath $driveRoot) -or (Get-PSDrive -Name $letter -ErrorAction SilentlyContinue)) { continue }
        & subst.exe "${letter}:" $projectRoot
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $driveRoot)) { continue }
        Write-Host "Compilação usa $driveRoot como alias da pasta $projectRoot"
        return $driveRoot
    }
    throw 'Não há letra livre para o caminho curto. Libere uma unidade virtual ou abra o projeto por um caminho menor.'
}
