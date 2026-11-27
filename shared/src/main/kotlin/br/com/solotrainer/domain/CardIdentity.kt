package br.com.solotrainer.domain

import java.text.Normalizer
import java.util.Locale
import kotlinx.serialization.Serializable

@Serializable
enum class CardLanguage(val apiCode: String, val label: String) { PORTUGUESE("pt", "Português"), ENGLISH("en", "English") }

/** Reference data is deliberately separate from executable CardDefinition effects. */
@Serializable
data class CardText(
    val name: String, val category: CardCategory, val stage: String? = null, val hp: Int? = null,
    val lines: List<String> = emptyList(),
    val rulesJson: String? = null,
)

@Serializable
data class CardIdentity(
    val id: CardId, val providerId: String, val english: CardText,
    val portuguese: CardText? = null, val fetchedAt: Long, val translationCheckedAt: Long? = null,
    val referenceSource: String? = null,
) {
    fun text(language: CardLanguage): CardText = if (language == CardLanguage.PORTUGUESE) portuguese ?: english else english
    val source: String get() = referenceSource ?: "https://api.tcgdex.net/v2/en/cards/$providerId"
    val limitless: String get() = "https://limitlesstcg.com/cards/${id.setCode}/${id.number}"
    fun accepts(name: String): Boolean {
        val names = mutableListOf(english.name)
        portuguese?.name?.let(names::add)
        if (id.setCode.equals("SVE", true)) {
            val symbol = mapOf("1" to "G", "2" to "R", "3" to "W", "4" to "L", "5" to "P", "6" to "F", "7" to "D", "8" to "M")[catalogNumber(id.number)]
            if (symbol != null) names += "Basic {$symbol} Energy"
            names += "Basic ${english.name}"
        }
        return names.any { normalize(it) == normalize(name) }
    }
    private fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFKC)
        .replace('’', '\'').trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
}

/** Numeric padding is ignored only for lookup; printed/imported identifiers remain strings. */
fun catalogNumber(value: String): String = if (value.all(Char::isDigit)) value.trimStart('0').ifEmpty { "0" } else value.uppercase(Locale.ROOT)
fun catalogKey(id: CardId): String = "${id.setCode.uppercase(Locale.ROOT)}:${catalogNumber(id.number)}"

fun CardDefinition.identityResolved(identities: Map<String, CardIdentity>): Boolean =
    (validated && CardCatalog.matchesName(this)) || identities[catalogKey(id)]?.accepts(originalName) == true
fun CardDefinition.referenceCategory(identities: Map<String, CardIdentity>): CardCategory = if (validated) category else identities[catalogKey(id)]?.english?.category ?: CardCategory.UNKNOWN
fun CardDefinition.referenceName(identities: Map<String, CardIdentity>, language: CardLanguage): String =
    identities[catalogKey(id)]?.text(language)?.name ?: originalName
