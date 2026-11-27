package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DialgaDeckDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val database get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(database.dao())
    private val deckIds = mutableListOf<String>()
    private val sessionIds = mutableListOf<String>()
    private val insertedKeys = mutableListOf<String>()
    private val json = Json { ignoreUnknownKeys = true }
    @After fun clean() = runBlocking {
        local.sessions.first().filter { it.humanDeck.id in deckIds }.forEach { database.dao().deleteSession(it.state.id) }
        sessionIds.forEach { database.dao().deleteSession(it) }
        deckIds.forEach { database.dao().deleteDeck(it) }
        insertedKeys.forEach { database.catalogDao().delete(it) }
    }
    private suspend fun seed(): Deck {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val refs = json.decodeFromString<List<CardIdentity>>(
            assets.open("rules/dialga-deck-references.json").bufferedReader().use { it.readText() })
        refs.forEach { ref ->
            val key = "card:${catalogKey(ref.id)}"
            if (database.catalogDao().get(key) == null) {
                insertedKeys += key; database.catalogDao().put(CatalogCacheRecord(key, Json.encodeToString(ref), 1))
            }
        }
        val id = "ui-m13-${UUID.randomUUID()}"; deckIds += id
        val raw = Deck(id, "Teste Dialga $id", DeckImporter.parse(assets.open("decks/dialga-usuario.txt").bufferedReader().use { it.readText() }).entries)
        local.save(raw)
        ui.waitUntil(15_000) { CardCatalog.supports(raw) }
        val d = CardCatalog.resolve(raw)
        assertEquals(60, RulesCoverage.forDeck(d).implemented)
        return d
    }
    private fun tap(text: String) { ui.onNodeWithText(text).performScrollTo().performClick(); ui.waitForIdle() }
    private fun open() {
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida")
    }
    @Test fun completeRealListIsSelectableAndStartsVirtualGameOffline() = runBlocking {
        val d = seed()
        tap("Nova partida")
        ui.waitUntil(15_000) { ui.onAllNodesWithText("${d.name} (60/60)").fetchSemanticsNodes().size == 2 }
        ui.onAllNodesWithText("${d.name} (60/60)")[0].performScrollTo().performClick()
        ui.onAllNodesWithText("${d.name} (60/60)")[1].performScrollTo().performClick()
        tap("Preparar baralho virtual do BOT")
        ui.waitUntil(15_000) { ui.onAllNodesWithText("Campo inicial do BOT").fetchSemanticsNodes().isNotEmpty() }
        tap("Dialga")
        VirtualSessionSetup.checklist.forEach(::tap)
        tap("Confirmar preparação e iniciar")
        ui.waitUntil(15_000) { runBlocking { local.sessions.first().any { it.humanDeck.id == d.id } } }
        val saved = local.sessions.first().first { it.humanDeck.id == d.id }
        VirtualBot.validate(saved.state)
        assertNotNull(saved.state.virtualBot)
        assertEquals(60, RulesCoverage.forDeck(saved.botDeck).implemented)
        Unit
    }
    @Test fun waitressBotDecisionAttachesRealTopEnergyPersistsAndUndoRestoresWindow() = runBlocking {
        val d = seed(); val id = "ui-m13-${UUID.randomUUID()}"; sessionIds += id
        val dialga = CardId("MEG", "95"); val metal = CardId("SVE", "8"); val waitress = CardId("ASC", "215")
        var cards = d.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        listOf(dialga, waitress, metal).forEach { cards = VirtualBot.remove(cards, it) }
        cards = listOf(metal) + cards
        val state = GameState(id, PlayerBoard(PokemonInPlay("human", dialga, 0), knownDeckCount = 47, handCount = 6),
            PlayerBoard(PokemonInPlay("bot", dialga, 0), knownDeckCount = cards.size - 6), listOf(waitress),
            TurnState(3, PlayerId.BOT, drawPending = false), botDeckEntries = d.entries, humanDeckEntries = d.entries,
            ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            virtualBot = VirtualBotZones(cards.dropLast(6), cards.takeLast(6), 48))
        VirtualBot.validate(state)
        local.save(TrainingSession(state, d, d, Difficulty.INTERMEDIATE, 1, Long.MAX_VALUE - 70))
        open(); tap("Solicitar decisão BOT Offline")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.pendingBotChoice != null } }
        assertEquals(state, local.find(id)!!.state)
        tap("Executei fisicamente • confirmar ação")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.state?.effects?.firstOrNull()?.kind == "dialga-top-choice" } }
        val window = local.find(id)!!.state
        assertEquals(6, window.effects.first().chosen.size)
        tap("Solicitar decisão BOT Offline")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.pendingBotChoice != null } }
        tap("Executei fisicamente • confirmar ação")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.state?.bot?.active?.energies?.size == 1 } }
        val attached = local.find(id)!!.state
        VirtualBot.validate(attached)
        assertFalse(attached.turn.energyAttached)
        assertEquals(state.bot.knownDeckCount!! - 1, attached.bot.knownDeckCount)
        tap("Desfazer última ação confirmada")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.state?.bot?.active?.energies?.isEmpty() == true } }
        val undone = local.find(id)!!.state
        assertEquals(window.virtualBot, undone.virtualBot)
        assertEquals(window.effects, undone.effects)
        ui.activityRule.scenario.recreate(); ui.waitForIdle(); tap("Voltar ao início"); open()
        assertEquals(undone, local.find(id)!!.state)
        Unit
    }
}
