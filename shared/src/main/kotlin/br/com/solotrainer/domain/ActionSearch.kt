package br.com.solotrainer.domain

import java.text.Normalizer
import java.util.Locale
import kotlin.math.max

data class ActionSearchOption(val id: String, val label: String, val aliases: List<String> = emptyList())
data class ActionSearchMatch(val id: String, val score: Double)

/** Ranks only caller-supplied choices. It never creates or executes a game action. */
object ActionSearch {
    private val filler = setOf("eu", "usei", "usar", "joguei", "jogar", "baixei", "liguei", "utilizei", "utilizar", "quero", "vou", "a", "o", "os", "as", "de", "da", "do", "das", "dos", "no", "na", "nos", "nas", "um", "uma", "com", "para", "meu", "minha")
    private val verbs = mapOf("ataquei" to "ataque", "atacar" to "ataque", "recuei" to "recue", "recuar" to "recue", "evolui" to "evolua", "evoluir" to "evolua", "energias" to "energia")
    fun normalized(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]+"), " ").trim()
    private fun words(value: String) = normalized(value).split(' ').filter { it.isNotBlank() && it !in filler }.map { verbs[it] ?: it }
    fun rank(query: String, options: List<ActionSearchOption>): List<ActionSearchMatch> {
        require(options.map { it.id }.distinct().size == options.size)
        val raw = normalized(query).split(' ')
        if (raw.any { it in setOf("nao", "cancelar", "cancele") }) return emptyList()
        val q = words(query)
        if (q.isEmpty()) return emptyList()
        return options.mapNotNull { option ->
            val score = (listOf(option.label) + option.aliases).maxOfOrNull { text ->
                val target = words(text)
                if (target.isEmpty()) 0.0 else q.sumOf { token -> target.maxOf { word -> similarity(token, word) } } / q.size
            } ?: 0.0
            if (score < 0.56) null else ActionSearchMatch(option.id, score)
        }.sortedWith(compareByDescending<ActionSearchMatch> { it.score }.thenBy { it.id })
    }
    fun uniqueSuggestion(matches: List<ActionSearchMatch>): String? = matches.firstOrNull()?.takeIf {
        it.score >= 0.78 && (matches.size == 1 || it.score - matches[1].score >= 0.12)
    }?.id
    private fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.length >= 3 && b.startsWith(a)) return 0.92
        if (a.length < 4 || b.length < 4) return 0.0
        var previous = IntArray(b.length + 1) { it }
        a.forEachIndexed { i, c ->
            val current = IntArray(b.length + 1); current[0] = i + 1
            b.forEachIndexed { j, d -> current[j + 1] = minOf(current[j] + 1, previous[j + 1] + 1, previous[j] + if (c == d) 0 else 1) }
            previous = current
        }
        val value = 1.0 - previous[b.length].toDouble() / max(a.length, b.length)
        return if (value >= 0.72) value else 0.0
    }
}
