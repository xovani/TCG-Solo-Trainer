package br.com.solotrainer.ui

import br.com.solotrainer.presentation.BotTurnNarrative

import android.content.Context
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

/** No engine argument: Android resolves the service chosen in the device settings. */
internal fun createSystemSpeech(context: Context, listener: TextToSpeech.OnInitListener) =
    TextToSpeech(context.applicationContext, listener)

/** Split even a single long line, without cutting a Unicode surrogate pair. */
internal fun speechChunks(text: String, limit: Int = 2000): List<String> {
    require(limit >= 2)
    val chunks = mutableListOf<String>()
    var remaining = text.trim()
    while (remaining.isNotEmpty()) {
        if (remaining.length <= limit) { chunks += remaining; break }
        var end = remaining.lastIndexOfAny(charArrayOf(' ', '\n'), limit).takeIf { it >= limit / 2 } ?: limit
        if (remaining[end - 1].isHighSurrogate()) end--
        chunks += remaining.substring(0, end).trim()
        remaining = remaining.substring(end).trimStart()
    }
    return chunks
}

/** Preserve a Portuguese voice already selected by the device; never choose a vendor voice. */
internal fun prepareSystemSpeech(engine: TextToSpeech): Boolean {
    engine.setAudioAttributes(systemSpeechAudioAttributes())
    return engine.voice?.locale?.language == "pt" ||
        engine.setLanguage(Locale("pt", "BR")) >= TextToSpeech.LANG_AVAILABLE
}

/** Android-only narrator. Its lifetime ends on Ciente, which stops the current speech. */
@Composable
internal fun BotTurnNarrator(message: String, voice: Boolean, setVoice: (Boolean) -> Unit, compact: Boolean = false) {
    val context = LocalContext.current
    val focus=remember(context.applicationContext){BotSpeechAudioFocus(context.applicationContext.getSystemService(AudioManager::class.java))}
    val localize = LocalCardText.current
    val spoken = remember(message, localize) { BotTurnNarrative.format(localize(message)) }
    var speech by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var alreadySpoken by remember(message) { mutableStateOf(false) }
    val lastId = remember { AtomicReference<String?>(null) }
    val batch = remember { AtomicReference<String?>(null) }
    fun stop() {
        batch.set(null); lastId.set(null)
        speech?.stop()
        focus.release()
        MusicDucking.voiceIsSpeaking = false
    }
    fun speak() {
        val engine = speech ?: return
        stop()
        if (!prepareSystemSpeech(engine)) {
            error = "A voz padrão do aparelho não possui português disponível. Confira as configurações de voz do Android."
            return
        }
        val chunks = speechChunks(spoken, minOf(2000, TextToSpeech.getMaxSpeechInputLength()))
        if (chunks.isEmpty()) return
        if(!focus.acquire {
                stop()
                error="Leitura interrompida porque outro áudio pediu prioridade. Use Ouvir novamente."
            }) {
            error="Não foi possível obter prioridade de áudio. Tente Ouvir novamente com o aplicativo aberto."
            return
        }
        val prefix = "bot-turn-${System.nanoTime()}-"
        batch.set(prefix); lastId.set(prefix + chunks.lastIndex)
        MusicDucking.voiceIsSpeaking = true
        error = null
        for ((index, chunk) in chunks.withIndex()) {
            if(batch.get()!=prefix)break
            if (engine.speak(chunk, if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                    null, prefix + index) == TextToSpeech.ERROR) {
                stop()
                error = "O serviço de voz do aparelho não conseguiu ler o resumo. Você pode tentar Ouvir novamente."
                break
            }
        }
    }
    DisposableEffect(context) {
        var alive = true
        val engine = createSystemSpeech(context) { result ->
            if (alive) {
                ready = result == TextToSpeech.SUCCESS
                if (!ready) error = "Serviço de voz padrão indisponível. Confira as configurações de voz do Android."
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            private fun current(id: String?) = batch.get()?.let { id?.startsWith(it) == true } == true
            override fun onStart(utteranceId: String?) {
                if (current(utteranceId)) MusicDucking.voiceIsSpeaking = true
            }
            override fun onDone(utteranceId: String?) {
                if (current(utteranceId) && utteranceId == lastId.get()) {
                    batch.set(null);lastId.set(null)
                    focus.release()
                    MusicDucking.voiceIsSpeaking = false
                }
            }
            @Deprecated("Android old TTS callback")
            override fun onError(utteranceId: String?) {
                if (current(utteranceId)) {
                    stop()
                    error = "A voz padrão do aparelho falhou. O resumo escrito continua disponível."
                }
            }
            override fun onError(utteranceId: String?, errorCode: Int) { onError(utteranceId) }
            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (current(utteranceId)) stop()
            }
        })
        speech = engine
        onDispose {
            alive = false
            batch.set(null); lastId.set(null)
            engine.stop(); engine.shutdown()
            focus.release()
            MusicDucking.voiceIsSpeaking = false
            speech = null; ready = false
        }
    }
    LaunchedEffect(spoken, voice, ready) {
        if (voice && ready && !alreadySpoken) { alreadySpoken = true; speak() }
        if (!voice) stop()
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(voice, {
            setVoice(!voice)
            if (voice) stop()
        }, label = { Text(if (compact) if (voice) "Voz ligada" else "Voz desligada" else "Voz do aparelho", maxLines = 1) })
        OutlinedButton(onClick = ::speak, enabled = ready) {
            Text(if (compact) "Ouvir" else "Ouvir novamente", maxLines = 1)
        }
    }
    if (!compact) Text(error ?: if (!ready) "Inicializando a voz padrão do aparelho…" else "Usando o serviço de voz padrão do Android.",
        style = MaterialTheme.typography.bodySmall)
}
