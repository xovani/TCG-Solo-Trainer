package br.com.solotrainer.domain

import br.com.solotrainer.domain.effects.EffectPackageCodec
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Explicit dependency, never a thread-local or a temporary replacement of CardCatalog. */
interface CardLookup {
    val all: List<CardDefinition>
    fun find(id: CardId): CardDefinition?
    fun label(id: CardId) = find(id)?.originalName ?: "${id.setCode} ${id.number} (não resolvida)"
    fun matchesName(card: CardDefinition): Boolean
    fun hasEvolutionBridge(middleName: String?, basicName: String, ignoreCase: Boolean = false): Boolean = all.any {
        it.validated && it.identityName.equals(middleName, ignoreCase) && it.evolvesFrom.equals(basicName, ignoreCase)
    }
    fun resolve(deck: Deck): Deck = if (deck.demonstration) deck else deck.copy(entries = deck.entries.map { entry ->
        entry.copy(card = find(entry.card.id)?.copy(id = entry.card.id, originalName = entry.card.originalName)
            ?: entry.card.copy(validated = false, additionalRule = null))
    })
    fun supports(deck: Deck) = if (deck.demonstration) DemoCatalog.isAuthentic(deck) else DeckValidator.validate(resolve(deck), lookup = this).readyForValidatedGame
}
object LiveCardLookup : CardLookup {
    override val all get() = CardCatalog.all
    override fun find(id: CardId) = CardCatalog.find(id)
    override fun matchesName(card: CardDefinition) = CardCatalog.matchesName(card)
}
class FixedCardLookup(cards: List<CardDefinition>, private val aliases: Map<String, Set<String>> = emptyMap(),
    private val bridges: List<EvolutionBridge>? = null) : CardLookup {
    override val all = cards.toList()
    private val byId = all.associateBy { catalogKey(it.id) }
    override fun find(id: CardId) = byId[catalogKey(id)]
    override fun hasEvolutionBridge(middleName: String?, basicName: String, ignoreCase: Boolean) =
        bridges?.any { it.middleName.equals(middleName, ignoreCase) && it.basicName.equals(basicName, ignoreCase) }
            ?: super.hasEvolutionBridge(middleName, basicName, ignoreCase)
    override fun matchesName(card: CardDefinition): Boolean = find(card.id)?.let { original ->
        (setOf(original.identityName, original.originalName) + aliases[catalogKey(card.id)].orEmpty()).any {
            it.replace('’', '\'').equals(card.originalName.replace('’', '\''), true)
        }
    } == true
}
@Serializable data class EffectRevisionPin(val effectKey: String, val revisionId: String, val contentDigest: String)
@Serializable data class AdditionalCardRule(val mechanicsDigest: String, val revisions: List<EffectRevisionPin>)
@Serializable data class EvolutionBridge(val middleName: String, val basicName: String)
@Serializable data class SessionKnowledgePayload(
    val cards: List<CardDefinition>, val aliases: Map<String, Set<String>>,
    val evolutionBridges: List<EvolutionBridge>,
    val coverageVersion: String, val compilerVersion: Int, val version: Int,
)
/** Internal snapshot only. The external JSON DTO cannot supply this type. No hidden zones or quantities. */
@Serializable data class SessionEffectKnowledge(val payload: SessionKnowledgePayload, val digest: String) {
    @Transient val lookup: CardLookup = FixedCardLookup(payload.cards, payload.aliases, payload.evolutionBridges)
    @Transient val usable: Boolean = payload.version == 1 && payload.coverageVersion == RulesCoverage.VERSION &&
        payload.compilerVersion == AutomaticRules.VERSION && payload.cards.map { catalogKey(it.id) }.distinct().size == payload.cards.size &&
        payload.cards.all(RulesCoverage::implemented) && digest == digest(payload)

    fun matches(state: GameState): Boolean = (state.botDeckEntries + state.humanDeckEntries).all { entry ->
        lookup.find(entry.card.id)?.copy(id = entry.card.id, originalName = entry.card.originalName) == entry.card
    }

    /** Only facts about known cards and their public evolution dependencies can reach the BOT. */
    fun forBot(known: List<CardId>): SessionEffectKnowledge {
        val selected = known.mapNotNull(lookup::find).distinctBy { catalogKey(it.id) }
        val names = selected.map { it.identityName }.toSet()
        val parents = selected.mapNotNull { it.evolvesFrom }.toSet()
        // No unknown printing, hidden deck membership or revision identity reaches the decision provider.
        val bridges = payload.evolutionBridges.filter { it.middleName in parents && it.basicName in names }
        if (selected.size == payload.cards.size && bridges == payload.evolutionBridges) return this
        return create(selected, payload.aliases.filterKeys { key -> selected.any { catalogKey(it.id) == key } }, bridges)
    }
    companion object {
        private fun digest(payload: SessionKnowledgePayload) = EffectPackageCodec.sha256(Json.encodeToString(payload))
        private fun create(cards: List<CardDefinition>, aliases: Map<String, Set<String>>, bridges: List<EvolutionBridge>): SessionEffectKnowledge {
            val p = SessionKnowledgePayload(cards.sortedBy { catalogKey(it.id) }, aliases.toSortedMap().mapValues { it.value.toSortedSet() },
                bridges.distinct().sortedWith(compareBy({ it.middleName }, { it.basicName })), RulesCoverage.VERSION, AutomaticRules.VERSION, 1)
            return SessionEffectKnowledge(p, digest(p))
        }
        fun capture(decks: List<Deck>, references: Map<String, CardIdentity> = emptyMap(), previous: SessionEffectKnowledge? = null): SessionEffectKnowledge {
            require(previous == null || previous.usable) { "Snapshot de conhecimento incompatível." }
            val existing = previous?.lookup
            val entries = decks.flatMap { it.entries }
            val cards = entries.map { entry -> existing?.find(entry.card.id) ?: run {
                val native = CardCatalog.realCards.firstOrNull { catalogKey(it.id) == catalogKey(entry.card.id) }
                val canonical = CardCatalog.find(entry.card.id)
                if (native != null) native
                else if (canonical?.copy(id = entry.card.id, originalName = entry.card.originalName) == entry.card) canonical
                else entry.card.copy(originalName = entry.card.identityName)
            } }
            require(cards.all(RulesCoverage::implemented)) { "Há cartas sem cobertura integral; a partida não pode fixar efeitos parciais." }
            entries.forEach { entry ->
                val canonical = cards.first { catalogKey(it.id) == catalogKey(entry.card.id) }
                require(existing?.matchesName(entry.card) == true || references[catalogKey(entry.card.id)]?.accepts(entry.card.originalName) == true ||
                    CardCatalog.matchesName(canonical.copy(originalName = entry.card.originalName))) { "Nome e identidade divergem; corrija a lista antes de fixar o conhecimento." }
            }
            val selected = cards.distinctBy { catalogKey(it.id) }
            val bridges = previous?.payload?.evolutionBridges.orEmpty() + (CardCatalog.all + selected).filter { it.validated }.mapNotNull {
                it.evolvesFrom?.let { from -> EvolutionBridge(it.identityName, from) }
            }
            val aliases = selected.associate { card -> catalogKey(card.id) to
                (previous?.payload?.aliases?.get(catalogKey(card.id)).orEmpty() + setOf(card.originalName, card.identityName) +
                    entries.filter { catalogKey(it.card.id) == catalogKey(card.id) }.map { it.card.originalName } +
                    listOfNotNull(references[catalogKey(card.id)]?.english?.name, references[catalogKey(card.id)]?.portuguese?.name)).toSet() }
            return create(selected, aliases, bridges)
        }
    }
}
val GameState.cardLookup: CardLookup get() = effectKnowledge?.lookup ?: LiveCardLookup
