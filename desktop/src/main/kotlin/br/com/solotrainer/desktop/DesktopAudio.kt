package br.com.solotrainer.desktop

import br.com.solotrainer.presentation.BotTurnNarrative

import br.com.solotrainer.domain.GameResult
import br.com.solotrainer.domain.PlayerId
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.nio.file.Files
import java.util.concurrent.Executors
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Serializable internal data class AudioCommand(val enabled:Boolean,val volume:Int,val narration:Boolean,val active:Boolean,
    val speech:String="",val outcome:String="",val serial:Long=0,val stop:Boolean=false)
@Serializable internal data class AudioEvent(val serial:Long,val speech:String="",val outcome:String="",val forceVoice:Boolean=false,val stopSpeech:Boolean=false,val voiceFile:String="",val voiceGeneration:Long=0)


/** Read just the WAV header: complete summaries may legitimately exceed ninety seconds. */
internal fun narrationPlaybackTimeoutSeconds(file:java.nio.file.Path):Long = runCatching {
    javax.sound.sampled.AudioSystem.getAudioInputStream(file.toFile()).use { audio ->
        val rate=audio.format.frameRate.toDouble()
        require(rate.isFinite() && rate>0 && audio.frameLength>=0)
        (kotlin.math.ceil(audio.frameLength/rate).toLong()+30L).coerceIn(90L,86400L)
    }
}.getOrDefault(90L)

private fun initialMusicVolume(store:DesktopStore):Int {
    if(store.preference("audio.independentSessions.v1","false")!="true") {
        store.preference("music.volume","40",true)
        store.preference("audio.independentSessions.v1","true",true)
    }
    return store.preference("music.volume","40").toIntOrNull()?.coerceIn(0,100) ?: 40
}

/** Durable event queue plus replaceable playback state. Text is data, never PowerShell code. */
class DesktopAudio internal constructor(private val store:DesktopStore,private val fileWriter:(java.nio.file.Path,String)->Unit=::atomicExport):AutoCloseable {
    var enabled=store.preference("music.enabled","true").toBoolean();private set
    var volume=initialMusicVolume(store);private set
    var narration=store.preference("voice.enabled","true").toBoolean();private set
    private val executor=Executors.newSingleThreadExecutor { task->Thread(task,"solo-audio").apply{isDaemon=true} }
    private val folder=Files.createTempDirectory("solo-trainer-audio-")
    private val control=folder.resolve("control.json")
    private val events=Files.createDirectories(folder.resolve("events"))
    private val processes=mutableListOf<Process>()
    private val piper=PiperNarrator(folder,::playVoiceFile)
    private var closed=false
    private var serial=0L;private var active=false;private var preview=false
    init {
        if(System.getProperty("os.name").startsWith("Windows")) {
            listOf("pokemon_tcg_trainer_music.mp3","pokemon_funk.mp3","som_vitoria.mp3","som_derrota.mp3").forEach{file->DesktopGameData.stream("audio/$file").use{Files.copy(it,folder.resolve(file))}}
            DesktopGameData.stream("windows-audio.ps1").use{Files.copy(it,folder.resolve("audio.ps1"))}
            DesktopGameData.stream("windows-session-volume.cs").use{Files.copy(it,folder.resolve("session-volume.cs"))}
            atomicExport(control,Json.encodeToString(command()))
            try { for(channel in listOf("music","foreground"))processes+=ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-STA","-WindowStyle","Hidden","-ExecutionPolicy","Bypass","-File",folder.resolve("audio.ps1").toString(),"-Folder",folder.toString(),"-Channel",channel)
                .redirectOutput(folder.resolve("$channel.log").toFile()).redirectErrorStream(true).start()
            }catch(e:Exception){processes.forEach{it.destroy()};throw e}
            if(narration)piper.preload()
        }
    }
    private fun command()=AudioCommand(enabled || preview,volume,narration,active || preview,serial=serial)
    @Volatile private var deliveryError:String?=null
    private fun publish(path:java.nio.file.Path,text:String) {
        repeat(8){attempt->
            try{fileWriter(path,text);return}catch(e:java.io.IOException){if(attempt==7)throw e;Thread.sleep(15)}
        }
    }
    private fun send(command:AudioCommand,event:AudioEvent?=null) {
        executor.submit {
            var failure:String?=null
            try{publish(control,Json.encodeToString(command))}catch(e:java.io.IOException){failure="Não foi possível atualizar o controle de áudio: ${e.message}"}
            // A busy replaceable control file must NEVER discard a queued speech/stop/outcome.
            event?.let{try{publish(events.resolve("%020d.json".format(it.serial)),Json.encodeToString(it))}catch(e:java.io.IOException){failure="Não foi possível entregar o evento de áudio: ${e.message}"}}
            deliveryError=failure
        }
    }
    @Synchronized fun settings(music:Boolean,loudness:Int,voice:Boolean) {
        val enableVoice=voice && !narration
        enabled=music;volume=loudness.coerceIn(0,100);narration=voice
        if(enableVoice)piper.preload()
        if(!voice)stopSpeech()
        val loud=volume
        executor.submit{store.preference("music.enabled",music.toString(),true);store.preference("music.volume",loud.toString(),true);store.preference("voice.enabled",voice.toString(),true)}
        send(command())
    }
    @Synchronized fun setActive(inMatch:Boolean){if(active!=inMatch){active=inMatch;send(command())}}
    @Synchronized fun previewMusic(){preview=true;send(command())}
    @Synchronized fun stopPreview(){if(preview){preview=false;send(command())}}
    @Synchronized fun speak(text:String,force:Boolean=false){
        if(closed || text.isBlank() || (!narration && !force))return
        val id=piper.cancel()
        send(command(),AudioEvent(++serial,stopSpeech=true,voiceGeneration=id))
        piper.speak(BotTurnNarrative.format(text),id)
    }
    @Synchronized fun stopSpeech(){if(!closed)send(command(),AudioEvent(++serial,stopSpeech=true,voiceGeneration=piper.cancel()))}
    private fun playVoiceFile(file:java.nio.file.Path,id:Long,cancelled:()->Boolean) {
        val timeoutSeconds=narrationPlaybackTimeoutSeconds(file)
        val eventId=synchronized(this) {
            if(closed || cancelled())return
            val event=AudioEvent(++serial,voiceFile=file.fileName.toString(),voiceGeneration=id,forceVoice=true)
            send(command(),event);event.serial
        }
        val deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(timeoutSeconds)
        while(!cancelled() && System.nanoTime()<deadline) {
            val info=telemetry()
            if((info?.get("voiceCompleted")?.jsonPrimitive?.longOrNull ?: -1)>=eventId)return
            if(processes.size!=2 || processes.any{!it.isAlive})error("O reprodutor de áudio não está disponível")
            Thread.sleep(60)
        }
        if(!cancelled())error("O reprodutor não concluiu a narração")
    }
    @Synchronized fun update(inMatch:Boolean,result:GameResult?=null,speech:String="") {
        active=inMatch
        val outcome=if(result==null)"" else if(result.winner==PlayerId.HUMAN)"victory" else if(result.winner==PlayerId.BOT || result.abandoned)"defeat" else ""
        send(command(),if(outcome.isNotBlank())AudioEvent(++serial,outcome=outcome) else null)
        if(speech.isNotBlank())speak(speech)
    }
    fun telemetry():JsonObject?=runCatching {
        val music=Json.parseToJsonElement(Files.readString(folder.resolve("telemetry-music.json"))).jsonObject
        val foreground=Json.parseToJsonElement(Files.readString(folder.resolve("telemetry-foreground.json"))).jsonObject
        JsonObject(music+foreground)
    }.getOrNull()
    fun narrationStatus():String=piper.status
    fun status():String {
        deliveryError?.let{return it}
        val channels=listOf("music","foreground")
        val values=channels.map{runCatching{Files.readString(folder.resolve("status-$it.txt"))}.getOrNull()}
        if(processes.size!=2 || processes.any{!it.isAlive})return values.filterNotNull().joinToString(" ").ifBlank{"Reprodução indisponível neste sistema. A partida funciona sem áudio."}
        if(values.any{it==null})return "Inicializando reprodução de áudio…"
        return values.filterNotNull().joinToString(" ")+" "+piper.status
    }
    @Synchronized override fun close() {
        if(closed)return
        closed=true;piper.close()
        runCatching{executor.submit{atomicExport(control,Json.encodeToString(AudioCommand(false,0,false,false,stop=true)))}.get(3,java.util.concurrent.TimeUnit.SECONDS)}
        executor.shutdown()
        processes.forEach{if(!it.waitFor(3,java.util.concurrent.TimeUnit.SECONDS))it.destroy()}
        runCatching{Files.walk(folder).use{paths->paths.sorted(Comparator.reverseOrder()).forEach{Files.deleteIfExists(it)}}}
    }
}
@Composable internal fun AudioPanel(audio:DesktopAudio,enabled:Boolean) {
    var music by remember{mutableStateOf(audio.enabled)};var voice by remember{mutableStateOf(audio.narration)};var volume by remember{mutableStateOf(audio.volume.toFloat())}
    var status by remember{mutableStateOf(audio.status())};var playing by remember{mutableStateOf(false)};var preview by remember{mutableStateOf(false)}
    LaunchedEffect(Unit){while(true){status=audio.status();playing=audio.telemetry()?.get("playState")?.jsonPrimitive?.intOrNull==3;kotlinx.coroutines.delay(500)}}
    LaunchedEffect(preview){if(preview){audio.previewMusic();kotlinx.coroutines.delay(8000);preview=false}else audio.stopPreview()}
    DisposableEffect(audio){onDispose{audio.stopPreview()}}
    Column(Modifier.widthIn(max=650.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("ÁUDIO OFFLINE",style=MaterialTheme.typography.titleLarge,color=tablePurple)
        Row{Checkbox(music,{music=it;audio.settings(music,volume.toInt(),voice)},enabled=enabled);Text("Música durante a partida")}
        Text("Volume da música ${volume.toInt()}%")
        Slider(volume,{volume=it},valueRange=0f..100f,onValueChangeFinished={audio.settings(music,volume.toInt(),voice)},enabled=enabled)
        Row{Checkbox(voice,{voice=it;audio.settings(music,volume.toInt(),voice)},enabled=enabled);Text("Ler os resumos do BOT • Piper Faber (português)")}
        Text(status)
        Text(if(playing)"Música em reprodução" else "A música acompanha a mesa da partida. Você também pode testá-la aqui.",color=tablePurple)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedButton(enabled=enabled,onClick={preview=!preview}){Text(if(preview)"Parar teste" else "Testar música • 8 segundos")}
            OutlinedButton(enabled=enabled,onClick={audio.speak("Teste de narração do Pokémon TCG Solo Trainer.",force=true)}){Text("Testar voz")}
        }
        Text("A voz e os sons de vitória e derrota usam uma sessão independente em 100%, respeitando o volume geral do Windows. O controle acima ajusta somente a música. A música abaixa durante a leitura e volta ao volume escolhido quando a fala termina.")
    }
}

@Composable internal fun PiperSpeechStatus(audio:DesktopAudio) {
    var text by remember(audio){mutableStateOf(audio.narrationStatus())}
    LaunchedEffect(audio){while(true){text=audio.narrationStatus();kotlinx.coroutines.delay(300)}}
    Text(text,style=MaterialTheme.typography.bodySmall,color=tablePurple)
}
