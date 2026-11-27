package br.com.solotrainer.data

import java.io.IOException
import java.io.ByteArrayOutputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Only public collection/card IDs leave the device. No decks, sessions, hands or API secrets. */
class TcgdexRemote : CatalogRemote {
    override suspend fun get(path: String): String? = withContext(Dispatchers.IO) {
        require(Regex("(?:en|pt)/(?:cards/[A-Za-z0-9.-]+|sets/[A-Za-z0-9.-]+|sets\\?abbreviation\\.official=eq:[A-Z0-9-]+)").matches(path))
        val connection = URL("https://api.tcgdex.net/v2/$path").openConnection() as HttpsURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 8_000
            connection.readTimeout = 12_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "SoloTrainer/0.4.0 Android")
            when (val code = connection.responseCode) {
                404 -> null
                200 -> connection.inputStream.use { stream ->
                    val buffer = ByteArray(8192)
                    val output = ByteArrayOutputStream()
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        if (output.size() + count > 2_000_000) throw IOException("resposta maior que o limite")
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray().toString(Charsets.UTF_8)
                }
                429 -> throw IOException("limite de consultas da fonte; tente mais tarde")
                else -> throw IOException("fonte indisponível (HTTP $code)")
            }
        } finally { connection.disconnect() }
    }
}
