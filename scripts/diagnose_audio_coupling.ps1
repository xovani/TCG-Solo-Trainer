$ErrorActionPreference='Stop'
Add-Type -Path (Join-Path $PSScriptRoot '../desktop/src/main/resources/windows-session-volume.cs')
Add-Type -AssemblyName System.Windows.Forms
$session=[TrainerSessionVolume]::new()
$music=New-Object -ComObject WMPlayer.OCX
$voice=New-Object -ComObject SAPI.SpVoice
$music.settings.autoStart=$false
$music.settings.volume=0
$trackPath=(Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../app/src/main/res/raw/pokemon_tcg_trainer_music.mp3')).ProviderPath
$music.URL=$trackPath
$music.controls.play()
$rows=@()
try {
 foreach($level in @(0,40,100,0)){
  $music.settings.volume=$level
  for($i=0;$i -lt 12;$i++){[Windows.Forms.Application]::DoEvents();Start-Sleep -Milliseconds 100}
  $voice.Volume=100
  $rows+=@{musicRequested=$level;musicProperty=[int]$music.settings.volume;voiceProperty=[int]$voice.Volume;sessionLevel=[double]$session.Level;sessionMuted=$session.Muted;workerPid=$PID}
 }
 $rows | ConvertTo-Json | Set-Content -Encoding UTF8 (Join-Path $PSScriptRoot '../artifacts/validation/desktop-028-coupling-before.json')
}finally{$music.controls.stop();$music.close();$session.Dispose()}
