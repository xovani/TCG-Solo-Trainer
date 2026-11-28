package br.com.solotrainer.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class LibraryDeck(val id: String, val name: String, val asset: String, val marker: String,
    val pendingEffects: Boolean = false)
@Serializable
data class DeckLibraryManifest(val version: Int, val references: String, val decks: List<LibraryDeck>)
data class DeckLibraryContents(val manifest: DeckLibraryManifest, val references: List<CardIdentity>, val decks: List<Deck>)

/** Validated distribution data. Reading it never installs global rules or consults the network. */
object DeckLibrary {
    fun isRetired(deck:Deck)=deck.id=="preset-lucario-hariyama-v1"
    const val MANIFEST = "presets/deck-library.json"
    private val json = Json { ignoreUnknownKeys = true }
    fun load(read: (String) -> String): DeckLibraryContents {
        val manifest = json.decodeFromString<DeckLibraryManifest>(read(MANIFEST))
        require(manifest.version == 1 && manifest.decks.isNotEmpty()) { "Biblioteca de decks inválida." }
        require(manifest.decks.map { it.id }.distinct().size == manifest.decks.size)
        require(manifest.decks.map { it.marker }.distinct().size == manifest.decks.size)
        val references = json.decodeFromString<List<CardIdentity>>(read(manifest.references))
        val identities = references.associateBy { catalogKey(it.id) }
        require(identities.size == references.size && references.all { it.portuguese != null }) { "Referências PT/EN incompletas." }
        val curated = CardCatalog.realCards.associateBy { catalogKey(it.id) }
        val used = mutableSetOf<String>()
        val decks = manifest.decks.map { preset ->
            val imported = DeckImporter.parse(read(preset.asset))
            require(imported.issues.isEmpty()) { "Lista inválida no pacote: ${preset.name}." }
            val entries = imported.entries.map { entry ->
                val key = catalogKey(entry.card.id); used += key
                val identity = requireNotNull(identities[key]) { "Referência ausente: $key." }
                val definition = curated[key] ?: AutomaticRules.recognize(identity).let { result ->
                    result.card ?: error("Efeito ausente em $key: ${result.reason}")
                }
                entry.copy(card = definition.copy(id = entry.card.id, originalName = entry.card.originalName))
            }
            Deck(preset.id, preset.name, entries).also { deck ->
                val validation = DeckValidator.validate(deck, identities)
                require(validation.readyForValidatedGame || preset.pendingEffects && validation.errors.isEmpty()) {
                    "Deck distribuído incompleto: ${preset.name}: $validation"
                }
            }
        }
        require(used == identities.keys) { "Referências e listas distribuídas divergem." }
        return DeckLibraryContents(manifest, references, decks)
    }
    /** Exact printings/quantities, independent of deck name, language and numeric padding. */
    fun fingerprint(deck: Deck): Map<String, Int> = deck.entries.groupBy { catalogKey(it.card.id) }.mapValues { (_, entries) -> entries.sumOf { it.quantity } }
}
