param(
    [ValidateSet('Capture','Tap','FindTap','SwipeUp','SwipeDown','Back','Input','Restart','Logs')][string]$Action = 'Capture',
    [string]$Label = '',
    [string]$Serial = '',
    [ValidatePattern('^[a-zA-Z0-9_-]+$')][string]$Name = 'screen',
    [int]$Index = 0
)
$ErrorActionPreference = 'Stop'
$projectPath = Split-Path -Parent $PSScriptRoot
$adbPath = Join-Path $env:USERPROFILE 'AndroidDev\platform-tools\adb.exe'
$artifactPath = Join-Path $projectPath 'artifacts\device'
New-Item -ItemType Directory -Force -Path $artifactPath | Out-Null
function Invoke-Adb([string[]]$Arguments) {
    $ErrorActionPreference = 'Continue'
    if ($Serial) { $result = & $adbPath -s $Serial @Arguments 2>&1 }
    else { $result = & $adbPath @Arguments 2>&1 }
    if ($LASTEXITCODE -ne 0) { throw ($result -join "`n") }
    return $result
}
function Read-AppUi {
    Invoke-Adb @('shell','uiautomator','dump','/data/local/tmp/solo-trainer-ui.xml') | Out-Null
    $xmlText = Invoke-Adb @('shell','cat','/data/local/tmp/solo-trainer-ui.xml')
    $xml = [xml]($xmlText -join "`n")
    $script:UiRotation = [int]$xml.hierarchy.rotation
    $nodes = @($xml.SelectNodes('//node') | Where-Object { $_.package -eq 'br.com.solotrainer' })
    if ($nodes.Count -eq 0) { throw 'Solo Trainer is not visible. No UI interaction performed.' }
    return $nodes
}
function Move-AppScroll([bool]$Up) {
    $nodes = Read-AppUi
    # Header nodes can be small; derive scroll coordinates from actual display dimensions.
    $screen = Invoke-Adb @('shell','wm','size')
    $sizeMatch = [regex]::Matches(($screen -join ' '),'(\d+)x(\d+)') | Select-Object -Last 1
    $width = [int]$sizeMatch.Groups[1].Value; $height = [int]$sizeMatch.Groups[2].Value
    if ($script:UiRotation % 2 -eq 1) { $swapSize = $width; $width = $height; $height = $swapSize }
    $x = [int]($width / 2); $start = [int]($height * 0.77); $end = [int]($height * 0.3)
    if (-not $Up) { $swap = $start; $start = $end; $end = $swap }
    Invoke-Adb @('shell','input','swipe',"$x","$start","$x","$end",'350') | Out-Null
}
switch ($Action) {
    'Capture' {
        $nodes = Read-AppUi
        Invoke-Adb @('shell','screencap','-p','/data/local/tmp/solo-trainer-screen.png') | Out-Null
        Invoke-Adb @('pull','/data/local/tmp/solo-trainer-screen.png',(Join-Path $artifactPath "$Name.png")) | Out-Null
        $ui = $nodes | Where-Object { $_.text -or $_.'content-desc' -or $_.clickable -eq 'true' } | ForEach-Object {
            [pscustomobject]@{Text=$_.text;Description=$_.'content-desc';Bounds=$_.bounds;Clickable=$_.clickable;Enabled=$_.enabled;Selected=$_.selected;Checked=$_.checked}
        }
        $ui | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath (Join-Path $artifactPath "$Name.json") -Encoding UTF8
        $ui | ConvertTo-Json -Depth 4
    }
    { $_ -eq 'Tap' -or $_ -eq 'FindTap' } {
        $nodes = Read-AppUi
        $matching = @($nodes | Where-Object { $_.text -eq $Label -or $_.'content-desc' -eq $Label })
        if ($Action -eq 'FindTap') {
            $attempt = 0
            while ($matching.Count -le $Index -and $attempt -lt 14) {
                Move-AppScroll $true
                $nodes = Read-AppUi
                $matching = @($nodes | Where-Object { $_.text -eq $Label -or $_.'content-desc' -eq $Label })
                $attempt++
            }
        }
        if ($Index -ge $matching.Count) { throw "UI label not found: $Label (index $Index)." }
        $node = $matching[$Index]
        if ($node.enabled -eq 'false') { throw "UI label disabled: $Label" }
        $numbers = [regex]::Matches($node.bounds,'\d+') | ForEach-Object { [int]$_.Value }
        $x = [int](($numbers[0] + $numbers[2]) / 2)
        $y = [int](($numbers[1] + $numbers[3]) / 2)
        Invoke-Adb @('shell','input','tap',"$x","$y") | Out-Null
        Start-Sleep -Milliseconds 300
        Write-Output "Tapped: $Label"
    }
    'SwipeUp' { Move-AppScroll $true }
    'SwipeDown' { Move-AppScroll $false }
    'Back' { Read-AppUi | Out-Null; Invoke-Adb @('shell','input','keyevent','4') | Out-Null }
    'Input' {
        Read-AppUi | Out-Null
        if ($Label -notmatch '^[a-zA-Z0-9_ .-]+$') { throw 'Input supports simple test text only.' }
        Invoke-Adb @('shell','input','text',($Label.Replace(' ','%s'))) | Out-Null
    }
    'Restart' {
        Invoke-Adb @('shell','am','force-stop','br.com.solotrainer') | Out-Null
        Invoke-Adb @('shell','am','start','-W','-n','br.com.solotrainer/.MainActivity')
        Start-Sleep -Milliseconds 1500
    }
    'Logs' {
        $appProcess = (Invoke-Adb @('shell','pidof','br.com.solotrainer') -join '').Trim()
        Invoke-Adb @('logcat',"--pid=$appProcess",'-d','-t','300','AndroidRuntime:E','*:S')
    }
}
