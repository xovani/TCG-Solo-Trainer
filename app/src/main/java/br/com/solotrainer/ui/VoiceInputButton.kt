package br.com.solotrainer.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private class VoiceLifetime { var generation = 0; var recognizer: SpeechRecognizer? = null
    fun close() { generation++; recognizer?.destroy(); recognizer = null }
}

@Composable
internal fun VoiceInputButton(contextKey: Any, enabled: Boolean, receive: (List<String>) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val receiver by rememberUpdatedState(receive)
    val lifetime = remember { VoiceLifetime() }
    var listening by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(false) }
    var deviceOnly by remember { mutableStateOf(true) }
    var permissionGeneration by remember { mutableStateOf<Int?>(null) }
    val local = remember { Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }
    val standard = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    DisposableEffect(contextKey, enabled, lifecycleOwner) {
        lifetime.close(); listening = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) { lifetime.close(); listening = false }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); lifetime.close() }
    }
    fun begin() {
        if (!enabled || listening) return
        lifetime.close()
        val generation = lifetime.generation
        try {
            val recognizer = if (deviceOnly && Build.VERSION.SDK_INT >= 31 && local)
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context) else {
                check(!deviceOnly && standard) { "Reconhecimento local indisponível. Escolha uma opção de voz ou use a busca digitada." }
                SpeechRecognizer.createSpeechRecognizer(context)
            }
            lifetime.recognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { if (generation == lifetime.generation) message = "Ouvindo em português…" }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() { if (generation == lifetime.generation) message = "Reconhecendo…" }
                override fun onError(error: Int) {
                    if (generation != lifetime.generation) return
                    listening = false
                    message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Não entendi. Tente novamente ou digite."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permita o microfone para usar a voz. A lista continua disponível."
                        else -> "Não foi possível reconhecer a fala. Verifique o português nas configurações de voz, tente Opções de voz ou use a busca digitada."
                    }
                    lifetime.close()
                }
                override fun onResults(results: Bundle?) {
                    if (generation != lifetime.generation) return
                    val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty().filter { it.isNotBlank() }.take(3)
                    listening = false; lifetime.close()
                    message = if (texts.isEmpty()) "Não entendi. Tente novamente ou digite." else "Reconhecido: ${texts.first()}"
                    if (texts.isNotEmpty()) receiver(texts)
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            listening = true; message = "Preparando microfone…"
            recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, deviceOnly)
            })
        } catch (error: Exception) { listening = false; message = error.message ?: "Voz indisponível; use a busca digitada."; lifetime.close() }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        val current = permissionGeneration == lifetime.generation
        permissionGeneration = null
        if (allowed && current && enabled) begin()
        else if (!allowed && current) message = "Microfone não autorizado. Você pode escolher ou digitar normalmente."
    }
    fun request() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) begin()
        else { permissionGeneration = lifetime.generation; permission.launch(Manifest.permission.RECORD_AUDIO) }
    }
    OutlinedButton(onClick = {
        if (listening) { lifetime.close(); listening = false; message = "Escuta cancelada." }
        else if (deviceOnly && !local) options = true else request()
    }, enabled = enabled && (local || standard)) { Text(if (listening) "Cancelar escuta" else "Falar opção") }
    TextButton(onClick = { options = true }, enabled = enabled && !listening) { Text("Opções de voz") }
    if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall)
    if (!local && !standard) Text("Reconhecimento de voz indisponível neste aparelho. Use a busca digitada.", style = MaterialTheme.typography.bodySmall)
    if (options) AlertDialog(onDismissRequest = { options = false }, title = { Text("Reconhecimento de voz") }, text = {
        Text("A voz apenas procura uma opção; você sempre confirma a jogada. O modo local depende do suporte a português no aparelho. O serviço do sistema pode usar internet e enviar o áudio ao provedor de voz configurado. O aplicativo não grava arquivos de áudio.")
    }, confirmButton = {
        TextButton(onClick = { deviceOnly = true; options = false; request() }, enabled = local) { Text("Usar voz local") }
    }, dismissButton = {
        TextButton(onClick = { deviceOnly = false; options = false; request() }, enabled = standard) { Text("Usar serviço do sistema") }
        TextButton(onClick = { options = false }) { Text("Cancelar") }
    })
}
