package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.*
import kotlinx.serialization.json.*

/** Only repository-reviewed immutable records are materialized. This type is not an external DTO. */
@ConsistentCopyVisibility
data class ApprovedEffectRevision constructor(
    val definition: ExternalEffectDefinition, val program: EffectProgram, val pin: EffectRevisionPin,
)
class AdditionalPrograms internal constructor(val mechanicsDigest: String, private val programs: Map<String, EffectProgram>) {
    fun program(key: String, source: String, context: EffectContext): EffectProgram? = programs[key]?.takeIf {
        it.source == AutomaticRules.normalized(source) && when (context) {
            EffectContext.TRAINER -> it.trainerValid()
            EffectContext.ABILITY -> it.abilityValid()
            EffectContext.ATTACK -> it.attackValid()
        }
    }
}

/** Derives evidence from public provider data, not from a received package or a game snapshot. */
object CardEffectReferences {
    fun mechanicsDigest(identity: CardIdentity): String? = identity.english.rulesJson?.let { raw ->
        require(raw.length <= 30_000)
        val r = Json.parseToJsonElement(raw).jsonObject
        "sha256:" + EffectPackageCodec.sha256(JsonObject(r.toSortedMap()).toString())
    }
    fun from(identity: CardIdentity): List<EffectReference> {
        val raw = identity.english.rulesJson ?: return emptyList()
        require(raw.length <= 30_000)
        val r = Json.parseToJsonElement(raw).jsonObject
        val digest = mechanicsDigest(identity)!!
        val card = EffectCardKey(identity.id.setCode, identity.id.number, "TCGDEX", identity.providerId, "default")
        fun ref(kind: String, key: String, name: String, text: String) = EffectReference(card, EffectComponentKey(kind, key, name),
            "en", text, identity.source, digest)
        fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()
        return buildList {
            if (identity.english.category == CardCategory.TRAINER && r.text("effect").isNotBlank())
                add(ref("TRAINER", "trainer", identity.english.name, r.text("effect")))
            listOf("attacks" to "ATTACK", "abilities" to "ABILITY").forEach { (field, kind) ->
                (r[field] as? JsonArray)?.forEachIndexed { index, item ->
                    val o = item.jsonObject
                    if (o.text("effect").isNotBlank()) add(ref(kind, "${if (kind == "ATTACK") "attack" else "ability"}:$index", o.text("name"), o.text("effect")))
                }
            }
        }
    }
}

object KnowledgeCardResolver {
    fun resolve(deck: Deck, identities: Map<String, CardIdentity>, active: List<ApprovedEffectRevision>): Deck =
        if (deck.demonstration) deck else deck.copy(entries = deck.entries.map { entry -> entry.copy(card = resolve(entry.card, identities[catalogKey(entry.card.id)], active)) })

    private fun resolve(imported: CardDefinition, identity: CardIdentity?, active: List<ApprovedEffectRevision>): CardDefinition {
        fun named(card: CardDefinition) = card.copy(id = imported.id, originalName = imported.originalName)
        // Native reviewed facts always win. Existing complete local compilation is next.
        CardCatalog.realCards.firstOrNull { catalogKey(it.id) == catalogKey(imported.id) }?.let { return named(it) }
        if (identity == null) return CardCatalog.find(imported.id)?.takeIf { it.additionalRule == null }?.let(::named)
            ?: imported.copy(validated = false, automaticRule = null, additionalRule = null)
        AutomaticRules.recognize(identity).card?.let { return named(it) }
        val expected = runCatching { CardEffectReferences.from(identity) }.getOrDefault(emptyList())
        val selected = active.filter { it.definition.reference in expected }
        if (selected.isNotEmpty() && selected.map { it.definition.reference.effect.key }.distinct().size == selected.size) {
            val additions = AdditionalPrograms(CardEffectReferences.mechanicsDigest(identity)!!,
                selected.associate { it.definition.reference.effect.key to it.program })
            AutomaticRules.recognize(identity, additions).card?.let { whole ->
                return named(whole.copy(additionalRule = AdditionalCardRule(additions.mechanicsDigest, selected.map { it.pin })))
            }
        }
        return imported.copy(validated = false, automaticRule = null, additionalRule = null)
    }
}
