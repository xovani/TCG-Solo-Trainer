package br.com.solotrainer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import br.com.solotrainer.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.*
import java.io.File
import java.net.URL
import java.security.MessageDigest
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import javax.net.ssl.HttpsURLConnection

/** Artes públicas PT: assets offline primeiro; cache privado e download limitado para cartas futuras. */
class CardArtworkRepository internal constructor(private val context: Context) {
    private val memory = object : LruCache<String, Bitmap>(8 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = (value.byteCount / 1024).coerceAtLeast(1)
    }
    private val semaphore = Semaphore(2)
    private val index: JsonObject by lazy {
        runCatching { context.assets.open("card-images/index.json").bufferedReader().use { Json.parseToJsonElement(it.readText()).jsonObject } }.getOrElse { JsonObject(emptyMap()) }
    }
    suspend fun load(id: CardId, providerId: String?, width: Int): Bitmap? = withContext(Dispatchers.IO) {
        val key = catalogKey(id) + ":" + width
        memory.get(key)?.let { return@withContext it }
        semaphore.withPermit {
            memory.get(key)?.let { return@withPermit it }
            try {
                val entry = index[catalogKey(id)]?.jsonObject
                val asset = entry?.get("asset")?.jsonPrimitive?.content
                var bytes: ByteArray? = if (asset != null && Regex("card-images/pt/[A-Z0-9-]+-[A-Za-z0-9-]+\\.webp").matches(asset))
                    runCatching { context.assets.open(asset).use { it.readBytes() } }.getOrNull() else null
                if (bytes == null) {
                    val digest = MessageDigest.getInstance("SHA-256").digest(catalogKey(id).toByteArray()).joinToString("") { "%02x".format(it) }
                    val folder = File(context.filesDir, "card-artwork-pt").also { it.mkdirs() }
                    val file = File(folder, "$digest.img")
                    if (file.exists() && file.length() <= 2_000_000) bytes = file.readBytes()
                    if (bytes == null) {
                        var url = entry?.get("url")?.jsonPrimitive?.content
                        if (url == null && providerId != null && Regex("[A-Za-z0-9.-]{1,80}").matches(providerId)) {
                            val body = TcgdexRemote().get("pt/cards/$providerId")
                            url = body?.let { Json.parseToJsonElement(it).jsonObject["image"]?.jsonPrimitive?.content }?.let { "$it/high.webp" }
                        }
                        if (url != null) bytes = download(url)
                        if (bytes != null) {
                            val decoded = decode(bytes!!, width)
                            if (decoded != null) {
                                val temporary = File(folder, "$digest.part")
                                temporary.writeBytes(bytes!!)
                                if (!temporary.renameTo(file) && !file.exists()) throw java.io.IOException("Não foi possível guardar a imagem.")
                                memory.put(key, decoded)
                                return@withPermit decoded
                            }
                        }
                    }
                }
                bytes?.let { decode(it, width) }?.also { memory.put(key, it) }
            } catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { null }
        }
    }
    private fun decode(bytes: ByteArray, width: Int): Bitmap? {
        if (bytes.size > 2_000_000) return null
        val bounds = BitmapFactory.Options().also { it.inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth !in 1..2000 || bounds.outHeight !in 1..3000) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= width) sample *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().also { it.inSampleSize = sample })
    }
    private fun download(value: String): ByteArray? {
        val url = URL(value)
        if (url.protocol != "https" || url.host !in setOf("assets.tcgdex.net", "limitlesstcg.nyc3.cdn.digitaloceanspaces.com")) return null
        if (!url.path.contains("/pt/") && !url.path.contains("_PT_")) return null
        val connection = url.openConnection() as HttpsURLConnection
        return try {
            connection.connectTimeout = 8_000; connection.readTimeout = 10_000; connection.instanceFollowRedirects = false
            if (connection.responseCode != 200) null else connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream(); val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer); if (count < 0) break
                    if (out.size() + count > 2_000_000) return@use null
                    out.write(buffer, 0, count)
                }; out.toByteArray()
            }
        } finally { connection.disconnect() }
    }
    companion object {
        private val instances = WeakHashMap<Context, WeakReference<CardArtworkRepository>>()
        fun get(context: Context): CardArtworkRepository = synchronized(instances) {
            val app = context.applicationContext
            instances[app]?.get() ?: CardArtworkRepository(app).also { instances[app] = WeakReference(it) }
        }
    }
}
