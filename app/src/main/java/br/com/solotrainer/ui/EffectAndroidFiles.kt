package br.com.solotrainer.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import br.com.solotrainer.domain.effects.EffectPackageLimits
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import java.util.UUID

internal object EffectAndroidFiles {
    fun copyPrompt(context: Context, text: String) {
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Prompt Solo Trainer", text))
    }
    fun clipboard(context: Context): String = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
        .primaryClip?.getItemAt(0)?.text?.toString() ?: ""
    fun openChatGPT(context: Context) { context.startActivity(Intent(Intent.ACTION_VIEW, "https://chatgpt.com/".toUri())) }
    suspend fun read(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        require(uri.scheme == "content") { "Selecione um documento pelo seletor Android." }
        context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream(); val buffer = ByteArray(8192)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                require(out.size() + count <= EffectPackageLimits.MAX_BYTES) { "Arquivo excede 2 MiB." }
                out.write(buffer, 0, count)
            }
            out.toByteArray()
        } ?: throw IllegalArgumentException("Não foi possível abrir o documento.")
    }
    suspend fun write(context: Context, uri: Uri, bytes: ByteArray) = withContext(Dispatchers.IO) {
        require(uri.scheme == "content" && bytes.size <= EffectPackageLimits.MAX_BYTES)
        context.contentResolver.openOutputStream(uri, "wt")?.use { stream -> currentCoroutineContext().ensureActive(); stream.write(bytes) }
            ?: throw IllegalArgumentException("Não foi possível salvar o documento.")
    }
    suspend fun share(context: Context, bytes: ByteArray) {
        val uri = withContext(Dispatchers.IO) {
            require(bytes.size <= EffectPackageLimits.MAX_BYTES)
            val folder = java.io.File(context.cacheDir, "knowledge-share").also { it.mkdirs() }
            val file = java.io.File(folder, "solo-trainer-${UUID.randomUUID()}.stknowledge")
            currentCoroutineContext().ensureActive(); file.writeBytes(bytes)
            FileProvider.getUriForFile(context, "${context.packageName}.knowledge.files", file)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"; putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "Conhecimento Solo Trainer", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartilhar conhecimento"))
    }
}
