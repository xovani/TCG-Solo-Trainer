package br.com.solotrainer.domain

import kotlinx.serialization.json.*

/** Presentation only: replace reference names, never action IDs, rules or persisted decisions. */
class CardTextLocalizer(identities: Map<String, CardIdentity>, language: CardLanguage) {
    private val portuguese = language == CardLanguage.PORTUGUESE
    private val names: Map<String, String>
    private val pattern: Regex?

    init {
        val alternatives = linkedMapOf<String, MutableSet<String>>()
        fun pair(english: String, portuguese: String) {
            if (english.isBlank() || portuguese.isBlank()) return
            val source = if (language == CardLanguage.PORTUGUESE) english else portuguese
            val target = if (language == CardLanguage.PORTUGUESE) portuguese else english
            if (source == target) return
            for (variant in setOf(source, source.replace('’', '\''), source.replace('\'', '’')))
                alternatives.getOrPut(variant) { linkedSetOf() }.add(target)
        }
        fun mechanics(english: CardText, portuguese: CardText, field: String) {
            fun entries(text: CardText): List<String> {
                val structured = text.rulesJson?.let { raw ->
                runCatching { Json.parseToJsonElement(raw).jsonObject[field]?.jsonArray?.map {
                    it.jsonObject.getValue("name").jsonPrimitive.content
                } }.getOrNull()
                }
                if (structured != null) return structured
                // Older downloads stored display lines without rulesJson. Their names remain usable offline.
                val labels = if (field == "attacks") setOf("Ataque", "Attack") else setOf("Habilidade", "Ability")
                return text.lines.filter { it.substringBefore(':') in labels }.map {
                    it.substringAfter(':').substringBefore('·').trim()
                }
            }
            val en = entries(english)
            val pt = entries(portuguese)
            if (en.size == pt.size) en.zip(pt).forEach { (a, b) -> pair(a, b) }
        }
        identities.values.forEach { identity ->
            val pt = identity.portuguese ?: return@forEach
            pair(identity.english.name, pt.name)
            // The executable catalog may use an older English name for a Basic Energy printing.
            if (language == CardLanguage.PORTUGUESE) CardCatalog.find(identity.id)?.let { card ->
                pair(card.identityName, pt.name)
                pair(card.originalName, pt.name)
            }
            mechanics(identity.english, pt, "attacks")
            mechanics(identity.english, pt, "abilities")
        }
        // Different printings can translate an English attack name differently. Do not guess.
        names = alternatives.filterValues { it.size == 1 }.mapValues { it.value.single() }
        pattern = if (names.isEmpty()) null else Regex("(?<![\\p{L}\\p{N}_])(?:" +
            names.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) } + ")(?![\\p{L}\\p{N}_])")
    }

    /** One replacement pass prevents cascading translations and matches whole reference names. */
    fun text(value: String): String {
        val named=pattern?.replace(value) { names.getValue(it.value) } ?: value
        return if(portuguese)PortugueseTypeText.format(named) else named
    }
}

/** Display-only symbols; never used to compile effects, identify cards or pay costs. */
object PortugueseTypeText {
    private val names=mapOf("G" to "Planta","R" to "Fogo","W" to "Água","L" to "Elétrico","P" to "Psíquico","F" to "Lutador","D" to "Escuridão","M" to "Metal","Y" to "Fada","C" to "Incolor","N" to "Dragão")
    private val english=mapOf("grass" to "G","fire" to "R","water" to "W","lightning" to "L","psychic" to "P","fighting" to "F","darkness" to "D","metal" to "M","fairy" to "Y","colorless" to "C","dragon" to "N")
    private val symbol=Regex("\\{([GRWLPFDMYCN])\\}")
    private val run=Regex("(?:\\{[GRWLPFDMYCN]\\})+")
    private val typeContext=Regex("(?i)(tipo(?:s)?\\s+)(grass|fire|water|lightning|psychic|fighting|darkness|metal|fairy|colorless|dragon)(?![\\p{L}])")
    fun format(text:String):String {
        val expanded=run.replace(text){match->symbol.findAll(match.value).joinToString(", "){names.getValue(it.groupValues[1])}}
        return typeContext.replace(expanded){match->match.groupValues[1]+names.getValue(english.getValue(match.groupValues[2].lowercase(java.util.Locale.ROOT)))}
    }
}
