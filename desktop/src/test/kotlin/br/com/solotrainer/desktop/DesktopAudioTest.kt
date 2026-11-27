package br.com.solotrainer.desktop

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class DesktopAudioTest {
    // Windows may transiently deny a read while the worker atomically replaces its telemetry.
    private fun snapshot(audio:DesktopAudio):JsonObject {
        val deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(2)
        while(System.nanoTime()<deadline){audio.telemetry()?.let{return it};Thread.sleep(20)}
        throw AssertionError("Telemetria de áudio indisponível: "+audio.status())
    }

    @Test fun audioCommandsAreSerializedAsDataWithNoScriptInterpolation() {
        val command=AudioCommand(false,40,true,false,"Teste: \"aspas\"; texto português.")
        val encoded=Json.encodeToString(command)
        assertEquals(command,Json.decodeFromString<AudioCommand>(encoded))
        assertTrue(encoded.contains("português"))
    }
    @Test fun actualAudioBridgeStartsWithoutClosingDatabaseAndSettingsPersist() {
        val path=Files.createTempDirectory("audio-test-").resolve("isolated.db")
        DesktopStore(path).use{store->
            store.preference("music.volume","7",true)
            DesktopAudio(store).use{audio->
                assertEquals(40,audio.volume) // One-time repair of the old coupled preference.

                audio.settings(false,35,false)
                audio.update(false)
                var status=audio.status()
                repeat(140){if(status.contains("Inicializando")){Thread.sleep(100);status=audio.status()}}
                if(System.getProperty("os.name").startsWith("Windows"))assertTrue(status,status.startsWith("Música"))
                assertEquals("35",store.preference("music.volume","missing"))
                assertTrue(store.sessions().isEmpty())
            }
            assertEquals("35",store.preference("music.volume","missing"))
            DesktopAudio(store).use{assertEquals(35,it.volume)} // Later explicit changes persist.
        }
    }    @Test fun realPlaybackDucksWhileVoiceUsesFullGainEvenWithMusicAtZero() {
        if(!System.getProperty("os.name").startsWith("Windows"))return
        DesktopStore(Files.createTempDirectory("audio-playback-").resolve("test.db")).use{store->DesktopAudio(store).use{audio->
            audio.settings(true,0,true);audio.update(true)
            fun await(label:String,timeout:Long=120000,predicate:()->Boolean){val until=System.currentTimeMillis()+timeout;while(System.currentTimeMillis()<until){if(predicate())return;Thread.sleep(80)};fail(label+": "+audio.status()+" "+audio.telemetry())}
            await("O áudio deve realmente avançar"){audio.telemetry()?.let{it["playState"]?.jsonPrimitive?.intOrNull==3 && (it["position"]?.jsonPrimitive?.doubleOrNull ?: 0.0)>0.15}==true}
            assertEquals(false,snapshot(audio)["muted"]!!.jsonPrimitive.boolean)
            audio.speak("Sua vez de jogar.",force=true)
            // A state refresh must not erase a queued narration event.
            audio.setActive(true)
            await("A fala deve reduzir a música"){audio.telemetry()?.let{it["speaking"]?.jsonPrimitive?.booleanOrNull==true && it["duckFactor"]?.jsonPrimitive?.doubleOrNull==0.12}==true}
            await("O WAV Piper deve estar tocando"){audio.telemetry()?.let{it["voicePlayState"]?.jsonPrimitive?.intOrNull==3 && (it["voicePosition"]?.jsonPrimitive?.doubleOrNull ?: 0.0)>0.05}==true}
            val speaking=snapshot(audio)
            assertEquals("Piper",speaking["voiceEngine"]!!.jsonPrimitive.content)
            assertEquals("Faber",speaking["voiceName"]!!.jsonPrimitive.content)
            assertEquals(100,speaking["voiceVolume"]!!.jsonPrimitive.int)
            assertEquals(1.0,speaking["foregroundSessionVolume"]!!.jsonPrimitive.double,0.005)
            assertEquals(0.0,speaking["musicSessionVolume"]!!.jsonPrimitive.double,0.005)
            assertNotEquals(speaking["musicPid"],speaking["foregroundPid"])
            assertEquals(0,speaking["volume"]!!.jsonPrimitive.int)
            await("A música deve recuperar o volume após a fala",20000){audio.telemetry()?.let{it["speaking"]?.jsonPrimitive?.booleanOrNull==false && it["duckFactor"]?.jsonPrimitive?.doubleOrNull==1.0 && (it["lastEvent"]?.jsonPrimitive?.longOrNull ?: 0)>0}==true}
            audio.settings(true,3,true)
            await("Alterar a música não deve reduzir a voz"){audio.telemetry()?.let{it["voiceVolume"]?.jsonPrimitive?.intOrNull==100 && it["volume"]?.jsonPrimitive?.intOrNull==3}==true}
            audio.update(false)
            await("A música deve parar fora da mesa"){audio.telemetry()?.get("playState")?.jsonPrimitive?.intOrNull!=3}
        }}
    }

    @Test fun victoryAndDefeatUseSystemGainEvenWhenMusicIsDisabledAtZero() {
        if(!System.getProperty("os.name").startsWith("Windows"))return
        DesktopStore(Files.createTempDirectory("audio-outcome-").resolve("isolated.db")).use{store->DesktopAudio(store).use{audio->
            audio.settings(false,0,false)
            // Establish the bridge first; cold PowerShell/C# startup is not part of effect playback time.
            val initializationDeadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(45)
            while(audio.telemetry()==null && System.nanoTime()<initializationDeadline)Thread.sleep(60)
            snapshot(audio)
            for((winner,file) in listOf(br.com.solotrainer.domain.PlayerId.HUMAN to "som_vitoria.mp3",br.com.solotrainer.domain.PlayerId.BOT to "som_derrota.mp3")) {
                val previous=audio.telemetry()?.get("lastEvent")?.jsonPrimitive?.longOrNull ?: 0L
                audio.update(false,br.com.solotrainer.domain.GameResult(winner,"Teste isolado"))
                audio.settings(false,0,false) // Updating music must not erase the outcome event.
                val until=System.currentTimeMillis()+15000
                var played=false
                while(System.currentTimeMillis()<until && !played) {
                    val t=audio.telemetry()
                    played=t?.let{it["effectVolume"]?.jsonPrimitive?.intOrNull==100 &&
                        it["effectPlayState"]?.jsonPrimitive?.intOrNull==3 &&
                        (it["effectPosition"]?.jsonPrimitive?.doubleOrNull ?: 0.0)>0.03 &&
                        it["effectTrack"]?.jsonPrimitive?.content?.endsWith(file)==true &&
                        (it["lastEvent"]?.jsonPrimitive?.longOrNull ?: 0L)>previous}==true
                    if(!played)Thread.sleep(60)
                }
                assertTrue("Outcome $file must play at full application gain: "+audio.telemetry(),played)
                assertEquals(0,snapshot(audio)["volume"]!!.jsonPrimitive.int)
                assertEquals(1.0,snapshot(audio)["foregroundSessionVolume"]!!.jsonPrimitive.double,0.005)
            }
            assertTrue(store.sessions().isEmpty())
        }}
    }

    @Test fun actualWindowsSessionsRemainIndependentAcrossTheMusicSliderRange() {
        if(!System.getProperty("os.name").startsWith("Windows"))return
        DesktopStore(Files.createTempDirectory("audio-session-").resolve("isolated.db")).use{store->DesktopAudio(store).use{audio->
            assertEquals(40,audio.volume)
            for(level in listOf(0,40,100)) {
                audio.settings(true,level,false);audio.update(true)
                val until=System.currentTimeMillis()+120000
                var independent=false
                while(System.currentTimeMillis()<until && !independent) {
                    independent=audio.telemetry()?.let{t->
                        t["playState"]?.jsonPrimitive?.intOrNull==3 &&
                        kotlin.math.abs((t["musicSessionVolume"]?.jsonPrimitive?.doubleOrNull ?: -2.0)-level/100.0)<0.005 &&
                        kotlin.math.abs((t["foregroundSessionVolume"]?.jsonPrimitive?.doubleOrNull ?: -2.0)-1.0)<0.005 &&
                        t["musicPid"]!=t["foregroundPid"]}==true
                    if(!independent)Thread.sleep(80)
                }
                assertTrue("Real session isolation at music $level: "+audio.status()+" "+audio.telemetry(),independent)
            }
        }}
    }

    @Test fun acknowledgingStopsCurrentAndQueuedSpeechAndRestoresMusicWithoutStoppingIt() {
        if(!System.getProperty("os.name").startsWith("Windows"))return
        val rejectControl=java.util.concurrent.atomic.AtomicBoolean(false)
        DesktopStore(Files.createTempDirectory("audio-stop-").resolve("isolated.db")).use{store->DesktopAudio(store,{path,text->
            if(path.fileName.toString()=="control.json" && rejectControl.get())throw java.nio.file.AccessDeniedException(path.toString())
            atomicExport(path,text)
        }).use{audio->
            audio.settings(true,0,true);audio.update(true)
            fun await(label:String,predicate:()->Boolean){val until=System.currentTimeMillis()+120000;while(System.currentTimeMillis()<until){if(predicate())return;Thread.sleep(60)};fail(label+": "+audio.status()+" "+audio.telemetry())}
            audio.speak("Teste da interrupção da narração. ".repeat(12),force=true)
            await("A narração deve iniciar"){audio.telemetry()?.let{it["speaking"]?.jsonPrimitive?.booleanOrNull==true && it["duckFactor"]?.jsonPrimitive?.doubleOrNull==0.12}==true}
            val serial=snapshot(audio)["lastEvent"]!!.jsonPrimitive.long
            rejectControl.set(true) // Reproduce Windows sharing failures in the control file.
            audio.stopSpeech()
            audio.setActive(true) // Navigation/state refresh must not erase the stop event.
            await("Ciente deve parar a leitura e restaurar a música"){audio.telemetry()?.let{it["speaking"]?.jsonPrimitive?.booleanOrNull==false && it["duckFactor"]?.jsonPrimitive?.doubleOrNull==1.0 && it["playState"]?.jsonPrimitive?.intOrNull==3 && (it["lastEvent"]?.jsonPrimitive?.longOrNull ?: 0L)>serial}==true}
            rejectControl.set(false)
            // Cancellation must also win over older speech that is still queued.
            val previous=snapshot(audio)["lastEvent"]!!.jsonPrimitive.long
            audio.speak("Esta leitura pendente deve ser cancelada. ".repeat(8),force=true)
            audio.stopSpeech()
            await("A fala anterior ao cancelamento não deve reaparecer"){audio.telemetry()?.let{it["speaking"]?.jsonPrimitive?.booleanOrNull==false && (it["lastEvent"]?.jsonPrimitive?.longOrNull ?: 0L)>=previous+2}==true}
            assertTrue(store.sessions().isEmpty())
        }}
    }

}
