package br.com.solotrainer.domain.effects

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

object EffectResponseText {
    fun normalize(bytes: ByteArray): ByteArray {
        require(bytes.size <= EffectPackageLimits.MAX_BYTES) { "Arquivo excede 2 MiB." }
        val source = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString().trim()
        val body = if (source.startsWith("```")) {
            require(source.matches(Regex("```(?:json)?[ \\t]*\\r?\\n[\\s\\S]*\\r?\\n```"))) { "Cerca Markdown externa incompleta ou com texto adicional." }
            source.substringAfter('\n').substringBeforeLast('\n').removeSuffix("\r")
        } else source
        return body.toByteArray(Charsets.UTF_8)
    }
    fun normalize(text: String): ByteArray {
        require(text.length <= EffectPackageLimits.MAX_BYTES) { "Resposta excede 2 MiB." }
        return normalize(text.toByteArray(Charsets.UTF_8))
    }
}
