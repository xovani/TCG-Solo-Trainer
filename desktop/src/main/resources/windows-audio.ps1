param([Parameter(Mandatory=$true)][string]$Folder,[Parameter(Mandatory=$true)][ValidateSet('music','foreground')][string]$Channel)
$ErrorActionPreference='Stop'
$music=$null;$effect=$null;$voice=$null;$session=$null
function WriteTelemetry($value){
    $path=Join-Path $Folder ('telemetry-'+$Channel+'.json')
    $pending=$path+'.pending'
    [IO.File]::WriteAllText($pending,($value | ConvertTo-Json -Compress))
    try{
        if([IO.File]::Exists($path)){[IO.File]::Replace($pending,$path,[NullString]::Value)}else{[IO.File]::Move($pending,$path)}
    }catch{
        # Retry sharing violations; never hide invalid arguments or other programming failures.
        if($_.Exception.InnerException -isnot [IO.IOException]){throw}
    }
}
try {
    Add-Type -AssemblyName System.Windows.Forms
    Add-Type -Path (Join-Path $Folder 'session-volume.cs')
    $session=[TrainerSessionVolume]::new()
    if($Channel -eq 'music'){
        $music=New-Object -ComObject WMPlayer.OCX
        $music.settings.mute=$false;$music.settings.autoStart=$false
        $music.settings.volume=40
        $status='Música disponível em sessão independente.'
    }else{
        $effect=New-Object -ComObject WMPlayer.OCX
        $effect.settings.mute=$false;$effect.settings.autoStart=$false;$effect.settings.volume=100
        $voice=New-Object -ComObject WMPlayer.OCX
        $voice.settings.mute=$false;$voice.settings.autoStart=$false;$voice.settings.volume=100
        $session.RestoreOwnSessionGain()
        $status='Reprodução Piper e sons de resultado disponíveis.'
    }
    [IO.File]::WriteAllText((Join-Path $Folder ('status-'+$Channel+'.txt')),$status)
    $track=0;$playing=$false;$lastEvent=0;$requestedAt=0;$speaking=$false;$lastVoiceTelemetry=0
    $timer=[Diagnostics.Stopwatch]::StartNew()
    $voiceFloor=0L;$voiceEvent=0L;$voiceCompleted=0L;$voiceBusy=$false;$voiceRequestedAt=0.0
    $tracks=@('pokemon_tcg_trainer_music.mp3','pokemon_funk.mp3')
    while($true){
        [Windows.Forms.Application]::DoEvents()
        $config=$null
        try{$config=Get-Content -LiteralPath (Join-Path $Folder 'control.json') -Raw -Encoding UTF8 | ConvertFrom-Json}catch{}
        if($null -ne $config){
            if($config.stop){break}
            if($Channel -eq 'foreground'){
                $voice.settings.volume=100
                $queued=@(Get-ChildItem -LiteralPath (Join-Path $Folder 'events') -File | Where-Object { $_.Name -match '^\d{20}\.json$' } | Sort-Object Name)
                foreach($file in $queued){
                    $event=Get-Content -LiteralPath $file.FullName -Raw -Encoding UTF8 | ConvertFrom-Json
                    if($event.serial -gt $lastEvent){
                        if($event.stopSpeech -or ($event.voiceFile -and [long]$event.voiceGeneration -ge $voiceFloor)){
                            $voice.controls.stop();$voice.URL='';$voiceBusy=$false
                            $voiceCompleted=[Math]::Max($voiceCompleted,$voiceEvent)
                            $voiceFloor=[Math]::Max($voiceFloor,[long]$event.voiceGeneration)
                        }
                        # Only locally generated filenames in this worker's owned folder, never arbitrary URLs.
                        if($event.voiceFile -and [long]$event.voiceGeneration -ge $voiceFloor){
                            if($event.voiceFile -notmatch '^voice-\d+-\d+\.wav$'){throw 'Nome de áudio inválido.'}
                            $wave=Join-Path $Folder ([string]$event.voiceFile)
                            if([IO.File]::Exists($wave)){
                                $voice.settings.volume=100;$voice.URL=$wave;$voice.controls.play()
                                $voiceBusy=$true;$voiceRequestedAt=$timer.Elapsed.TotalSeconds;$voiceEvent=[long]$event.serial
                            }else{$voiceCompleted=[Math]::Max($voiceCompleted,[long]$event.serial)}
                        }
                        if($event.outcome -in @('victory','defeat')){
                            $effect.settings.volume=100
                            $effect.URL=Join-Path $Folder $(if($event.outcome -eq 'victory'){'som_vitoria.mp3'}else{'som_derrota.mp3'})
                            $effect.controls.play()
                        }
                        $lastEvent=[long]$event.serial
                    }
                    Remove-Item -LiteralPath $file.FullName
                }
                if($voiceBusy){
                    if($voice.playState -eq 8 -or ($voice.playState -eq 1 -and $timer.Elapsed.TotalSeconds-$voiceRequestedAt -gt 3)){
                        $voice.controls.stop();$voice.URL='';$voiceBusy=$false;$voiceCompleted=$voiceEvent
                    }
                }
                $speaking=$voiceBusy
                $telemetry=@{speaking=$speaking;voiceAvailable=$true;voiceEngine='Piper';voiceName='Faber';voiceVolume=[int]$voice.settings.volume;voicePlayState=[int]$voice.playState;voicePosition=[double]$voice.controls.currentPosition;voiceCompleted=$voiceCompleted;voiceGeneration=$voiceFloor;foregroundSessionVolume=[double]$session.Level;foregroundSessionMuted=$session.Muted;foregroundPid=$PID;effectVolume=[int]$effect.settings.volume;effectPlayState=[int]$effect.playState;effectPosition=[double]$effect.controls.currentPosition;effectTrack=[string]$effect.URL;lastEvent=$lastEvent;timestamp=[DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()}
            }else{
                try{
                    $fore=Get-Content -LiteralPath (Join-Path $Folder 'telemetry-foreground.json') -Raw -Encoding UTF8 | ConvertFrom-Json
                    $speaking=[bool]$fore.speaking;$lastVoiceTelemetry=[long]$fore.timestamp
                }catch{}
                if([DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()-$lastVoiceTelemetry -gt 3000){$speaking=$false}
                $duck=if($speaking){0.12}else{1.0}
                $music.settings.volume=[int]([int]$config.volume*$duck)
                if($config.enabled -and $config.active){
                    $ended=($music.playState -eq 8 -or ($playing -and $music.playState -eq 1 -and $timer.Elapsed.TotalSeconds-$requestedAt -gt 3))
                    if(-not $playing -or $ended){
                        $music.URL=Join-Path $Folder $tracks[$track];$track=1-$track
                        $requestedAt=$timer.Elapsed.TotalSeconds;$music.controls.play();$playing=$true
                    }
                }elseif($playing){$music.controls.stop();$playing=$false}
                $telemetry=@{playState=[int]$music.playState;position=[double]$music.controls.currentPosition;volume=[int]$music.settings.volume;musicSessionVolume=[double]$session.Level;musicSessionMuted=$session.Muted;musicPid=$PID;duckFactor=[double]$duck;muted=[bool]$music.settings.mute;track=[string]$music.URL}
            }
            WriteTelemetry $telemetry
        }
        Start-Sleep -Milliseconds 100
    }
}catch{[IO.File]::WriteAllText((Join-Path $Folder ('status-'+$Channel+'.txt')),'Áudio indisponível: '+$_.Exception.Message)}
finally{
    if($null -ne $music){$music.controls.stop();$music.close()}
    if($null -ne $effect){$effect.controls.stop();$effect.close()}
    if($null -ne $voice){$voice.controls.stop();$voice.close()}
    if($null -ne $session){$session.Dispose()}
}
