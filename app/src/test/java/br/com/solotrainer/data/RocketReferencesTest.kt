package br.com.solotrainer.data

import br.com.solotrainer.domain.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class RocketReferencesTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val parser = CardCatalogRepository(object : CatalogStore {
        override val entries = flowOf(emptyList<CatalogCacheRecord>())
        override suspend fun get(key: String): CatalogCacheRecord? = null
        override suspend fun put(record: CatalogCacheRecord) = error("No cache writes during parsing")
    }, CatalogRemote { error("Bundled references must not require internet") })
    private fun references(): List<CardIdentity> = json.parseToJsonElement(javaClass.getResourceAsStream("/presets/rocket-references.json")!!.bufferedReader().use { it.readText() }).jsonArray.map { element ->
        val obj = element.jsonObject
        val id = json.decodeFromJsonElement<CardId>(obj.getValue("id"))
        val provider = obj.getValue("providerId").jsonPrimitive.content
        val set = obj.getValue("english").jsonObject.getValue("set").jsonObject.getValue("id").jsonPrimitive.content
        CardIdentity(id, provider,
            parser.parseCard(obj.getValue("english").toString(), provider, set, id.number),
            parser.parseCard(obj.getValue("portuguese").toString(), provider, set, id.number), fetchedAt = 1)
    }
    @Test fun `bundled references parse offline for all original printings in both languages`() {
        val refs = references()
        assertEquals(24, refs.size)
        assertEquals(RocketPreset.deck().entries.map { catalogKey(it.card.id) }.toSet(), refs.map { catalogKey(it.id) }.toSet())
        refs.forEach { ref ->
            val card = CardCatalog.find(ref.id)!!
            assertEquals(card.identityName, ref.english.name)
            assertEquals(card.category, ref.english.category); assertEquals(card.category, ref.portuguese!!.category)
            assertNotNull(ref.english.rulesJson); assertNotNull(ref.portuguese!!.rulesJson)
            if (card.category == CardCategory.POKEMON) { assertEquals(card.hp, ref.english.hp); assertEquals(card.hp, ref.portuguese!!.hp) }
        }
    }
    @Test fun `translated deck remains exactly 60 with executable native effects`() {
        val refs = references().associateBy { catalogKey(it.id) }
        val list = RocketPreset.deck().entries.joinToString("\n") { e -> "${e.quantity} ${refs.getValue(catalogKey(e.card.id)).portuguese!!.name} ${e.card.id.setCode} ${e.card.id.number}" }
        val imported = DeckImporter.parse(list)
        assertTrue(imported.issues.isEmpty())
        val deck = Deck("pt", "Rocket em português", imported.entries)
        assertTrue(DeckValidator.validate(deck, refs).toString(), DeckValidator.validate(deck, refs).readyForValidatedGame)
        assertEquals(60, RulesCoverage.forDeck(deck).implemented)
    }
}
