package br.com.solotrainer.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class DeckLibraryTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(path: String) = javaClass.getResourceAsStream("/$path")!!.bufferedReader().use { it.readText() }
    private fun load(change: (String, String) -> String = { _, value -> value }) = DeckLibrary.load { path -> change(path, read(path)) }
    private fun install(contents: DeckLibraryContents) = CardCatalog.installAutomatic(contents.references.mapNotNull { AutomaticRules.recognize(it).card },
        contents.references.associate { catalogKey(it.id) to setOf(it.english.name, it.portuguese!!.name) })
    @After fun clear() { CardCatalog.installAutomatic(emptyList()) }

    @Test fun `fresh package contains seventeen decks with 1020 copies and 230 bilingual references`() {
        CardCatalog.installAutomatic(emptyList())
        val contents = load()
        assertEquals(setOf("preset-mega-lucario-v1", "preset-dragapult-v1", "preset-dialga-v1", RocketPreset.ID, "preset-alakazam-dudunsparce-v1", "preset-zoroark-n-v1", "preset-lucario-hariyama-v1", "preset-dragapult-dudunsparce-v1", "preset-furia-terrestre-v1", "preset-mega-lucario-competitivo-v1", "preset-mewtwo-rocket-limitless-v1", "preset-supremacia-draconica-v1", "preset-basic-box-v1", "preset-mega-rayquaza-v1", "preset-dhelmise-v1", "preset-slowking-v1", "preset-mewtwo-rocket-gustavo-v1"), contents.decks.map { it.id }.toSet())
        assertEquals(1020, contents.decks.sumOf { it.total }); assertEquals(230, contents.references.size)
        contents.decks.forEach { deck ->
            assertEquals(60, deck.total)
            assertTrue(deck.name + " cards with missing handlers: " + RulesCoverage.forDeck(deck).pending,
                deck.entries.all { RulesCoverage.implemented(it.card) })
            assertTrue(deck.name + " incomplete: " + DeckValidator.validate(deck),
                DeckValidator.validate(deck).readyForValidatedGame)
        }
        install(contents)
        contents.decks.forEach {
            assertEquals(it.name,60,RulesCoverage.forDeck(it).implemented)
            assertTrue(it.name, CardCatalog.supports(it))
        }
    }
    @Test fun `all bundled decks prepare legal virtual games offline across reproducible seeds`() {
        val contents = load(); install(contents)
        var counter = 0
        val engine = SelectedRulesEngine({ 1 }, { "bundle-${counter++}" })
        contents.decks.filter { CardCatalog.supports(it) }.forEach { deck -> repeat(8) { seed ->
            val opening = VirtualSessionSetup.opening(deck, seed.toLong())
            assertEquals(opening, VirtualSessionSetup.opening(deck, seed.toLong()))
            val session = VirtualSessionSetup.create("bundle-$seed", deck, deck, Difficulty.INTERMEDIATE, PlayerId.BOT,
                deck.entries.first { it.card.basic }.card.id, emptyList(), opening, VirtualSessionSetup.checklist.indices.toSet(), 1)
            val s = engine.advanceVirtual(session.state)
            VirtualBot.validate(s)
            assertTrue(deck.name, engine.legalActions(s, PlayerId.BOT).isNotEmpty())
        } }
    }
    @Test fun `packaged lists preserve all approved printings and quantities`() {
        val contents = load()
        val examples = mapOf("preset-mewtwo-rocket-gustavo-v1" to "/presets/mewtwo-rocket-gustavo.txt", "preset-mega-lucario-v1" to "/decks/mega-lucario-usuario.txt", "preset-dragapult-v1" to "/decks/dragapult-usuario.txt", "preset-dialga-v1" to "/decks/dialga-usuario.txt", "preset-alakazam-dudunsparce-v1" to "/presets/alakazam-dudunsparce.txt", "preset-zoroark-n-v1" to "/presets/zoroark-n.txt", "preset-lucario-hariyama-v1" to "/presets/lucario-hariyama.txt")
        contents.decks.forEach { deck ->
            val expected = if (deck.id == RocketPreset.ID) RocketPreset.deck() else Deck("reference", "reference",
                DeckImporter.parse(javaClass.getResourceAsStream((examples[deck.id] ?: mapOf("preset-dragapult-dudunsparce-v1" to "/presets/dragapult-dudunsparce.txt", "preset-furia-terrestre-v1" to "/presets/furia-terrestre.txt", "preset-mega-lucario-competitivo-v1" to "/presets/mega-lucario-competitivo.txt", "preset-mewtwo-rocket-limitless-v1" to "/presets/mewtwo-rocket-limitless.txt", "preset-supremacia-draconica-v1" to "/presets/supremacia-draconica.txt", "preset-basic-box-v1" to "/presets/basic-box.txt", "preset-mega-rayquaza-v1" to "/presets/mega-rayquaza.txt", "preset-dhelmise-v1" to "/presets/dhelmise.txt", "preset-slowking-v1" to "/presets/slowking.txt").getValue(deck.id)))!!.bufferedReader().use { it.readText() }).entries)
            assertEquals(deck.name, DeckLibrary.fingerprint(expected), DeckLibrary.fingerprint(deck))
        }
    }
    @Test fun `Portuguese names are accepted for every deck and attack translations are available offline`() {
        val contents = load(); install(contents)
        val identities = contents.references.associateBy { catalogKey(it.id) }
        val names = CardTextLocalizer(identities, CardLanguage.PORTUGUESE)
        contents.decks.forEach { deck ->
            val translated = deck.copy(entries = deck.entries.map { entry -> entry.copy(card = entry.card.copy(originalName = identities.getValue(catalogKey(entry.card.id)).portuguese!!.name)) })
            val checked = DeckValidator.validate(translated, identities)
            assertTrue(deck.name + checked, checked.errors.isEmpty())
            assertTrue(deck.name + checked, checked.readyForValidatedGame)
        }
        assertEquals("Bola de Supressão", names.text("Erasure Ball"))
    }
    @Test fun `missing reference prevents shipping the package`() {
        assertThrows(IllegalArgumentException::class.java) {
            load { path, value -> if (path.endsWith("deck-library-references.json"))
                json.encodeToString(json.decodeFromString<List<CardIdentity>>(value).drop(1)) else value }
        }
    }
    @Test fun `unimplemented automatic mechanic prevents accepting even one incomplete deck`() {
        assertThrows(IllegalStateException::class.java) {
            load { path, value -> if (path.endsWith("deck-library-references.json")) {
                val refs = json.decodeFromString<List<CardIdentity>>(value).map { ref -> if (catalogKey(ref.id) != "MEG:95") ref else ref.copy(
                    english = ref.english.copy(rulesJson = JsonObject(Json.parseToJsonElement(ref.english.rulesJson!!).jsonObject + ("unknownMechanic" to JsonPrimitive("unsupported"))).toString())) }
                json.encodeToString(refs)
            } else value }
        }
    }
    @Test fun `a damaged list or a missing language cannot silently pass package validation`() {
        assertThrows(IllegalArgumentException::class.java) {
            load { path, value -> if (path.endsWith("mega-lucario.txt")) value.replace("3 Mega Lucario", "2 Mega Lucario") else value }
        }
        assertThrows(IllegalArgumentException::class.java) {
            load { path, value -> if (path.endsWith("deck-library-references.json")) json.encodeToString(
                json.decodeFromString<List<CardIdentity>>(value).map { it.copy(portuguese = null) }) else value }
        }
    }
    @Test fun `duplicate detection ignores deck name translation and numeric padding but respects quantities`() {
        val deck = load().decks.first()
        val changedName = deck.copy(name = "Nome do usuário", entries = deck.entries.map { e -> e.copy(card = e.card.copy(id = e.card.id.copy(number = e.card.id.number.padStart(3, '0')), originalName = "nome traduzido")) })
        assertEquals(DeckLibrary.fingerprint(deck), DeckLibrary.fingerprint(changedName))
        assertNotEquals(DeckLibrary.fingerprint(deck), DeckLibrary.fingerprint(deck.copy(entries = deck.entries.drop(1))))
    }
}
