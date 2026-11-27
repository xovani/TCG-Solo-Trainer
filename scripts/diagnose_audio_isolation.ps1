$ErrorActionPreference='Stop'
$root=Split-Path -Parent $PSScriptRoot
$folder=Join-Path ([IO.Path]::GetTempPath()) ('solo-isolation-'+[Guid]::NewGuid().ToString('N'))
[void][IO.Directory]::CreateDirectory($folder)
[void][IO.Directory]::CreateDirectory((Join-Path $folder 'events'))
Copy-Item -LiteralPath (Join-Path $root 'desktop/src/main/resources/windows-audio.ps1') -Destination (Join-Path $folder 'audio.ps1')
Copy-Item -LiteralPath (Join-Path $root 'desktop/src/main/resources/windows-session-volume.cs') -Destination (Join-Path $folder 'session-volume.cs')
foreach($file in @('pokemon_tcg_trainer_music.mp3','pokemon_funk.mp3','som_vitoria.mp3','som_derrota.mp3')){Copy-Item -LiteralPath (Join-Path $root ('app/src/main/res/raw/'+$file)) -Destination (Join-Path $folder $file)}
$control=@{enabled=$true;active=$true;volume=0;narration=$true;stop=$false}
function WriteControl { [IO.File]::WriteAllText((Join-Path $folder 'control.json'),($control | ConvertTo-Json -Compress)) }
function ReadState {
 try{$m=Get-Content (Join-Path $folder 'telemetry-music.json') -Raw | ConvertFrom-Json;$f=Get-Content (Join-Path $folder 'telemetry-foreground.json') -Raw | ConvertFrom-Json;return @{music=$m;foreground=$f}}catch{return $null}
}
$workers=@();$rows=@()
try {
 WriteControl
 foreach($channel in @('music','foreground')){
  $workers+=Start-Process powershell.exe -ArgumentList @('-NoProfile','-NonInteractive','-STA','-ExecutionPolicy','Bypass','-File',(Join-Path $folder 'audio.ps1'),'-Folder',$folder,'-Channel',$channel) -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $folder ($channel+'.out')) -RedirectStandardError (Join-Path $folder ($channel+'.err'))
 }
 foreach($level in @(0,40,100)){
  $control.volume=$level;WriteControl;$until=(Get-Date).AddSeconds(25);$ok=$false
  do{$s=ReadState;if($null -ne $s){$ok=($s.music.playState -eq 3 -and [Math]::Abs($s.music.musicSessionVolume-$level/100.0) -lt 0.005 -and [Math]::Abs($s.foreground.foregroundSessionVolume-1) -lt 0.005 -and $s.music.musicPid -ne $s.foreground.foregroundPid)};if(-not $ok){Start-Sleep -Milliseconds 100}}while(-not $ok -and (Get-Date) -lt $until)
  if(-not $ok){throw ('Isolation failed at '+$level+'; folder '+$folder)}
  $rows+=@{requestedMusic=$level;music=$s.music;foreground=$s.foreground}
 }
 $control.volume=40;WriteControl
 [IO.File]::WriteAllText((Join-Path $folder 'events/00000000000000000001.json'),'{"serial":1,"speech":"Teste de voz com áudio independente.","forceVoice":true}')
 $until=(Get-Date).AddSeconds(20);$ok=$false
 do{$s=ReadState;if($null -ne $s){$ok=($s.foreground.speaking -and $s.music.duckFactor -eq 0.12 -and [Math]::Abs($s.foreground.foregroundSessionVolume-1) -lt 0.005)};if(-not $ok){Start-Sleep -Milliseconds 60}}while(-not $ok -and (Get-Date) -lt $until)
 if(-not $ok){throw ('Voice/duck failed; folder '+$folder)}
 $rows+=@{phase='voice-with-duck';music=$s.music;foreground=$s.foreground}
 $rows | ConvertTo-Json -Depth 8 | Set-Content -Encoding UTF8 (Join-Path $root 'artifacts/validation/desktop-028-isolation.json')
}finally{
 $control.stop=$true;WriteControl
 foreach($worker in $workers){if(-not $worker.WaitForExit(5000)){$worker.Kill()}}
 # Diagnostics are retained only in this uniquely named temporary folder if a failure needs inspection.
 Write-Output ('Diagnostic folder: '+$folder)
}
