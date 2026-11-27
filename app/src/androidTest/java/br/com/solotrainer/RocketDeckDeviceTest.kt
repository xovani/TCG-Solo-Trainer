package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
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
class RocketDeckDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val db get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(db.dao())
    private val sessions = mutableListOf<String>()
    private val json = Json { ignoreUnknownKeys = true }
    @After fun clean() = runBlocking { sessions.forEach { db.dao().deleteSession(it) } }
    private fun tap(text: String) { ui.onNodeWithText(text).performScrollTo().performClick(); ui.waitForIdle() }
    private fun waitFor(id: String, predicate: (TrainingSession) -> Boolean) {
        try {
            ui.waitUntil(15_000) { runBlocking { local.find(id)?.let(predicate) == true } }; ui.waitForIdle()
        } catch (error: AssertionError) {
            val session = runBlocking { local.find(id) }
            throw AssertionError("Rocket fixture $id: turn=${session?.state?.turn}, effects=${session?.state?.effects}, paused=${session?.botAutopilotPaused}, pending=${session?.pendingBotChoice}\n${ui.onRoot().printToString()}", error)
        }
    }
    @Test fun presetInstallsOfflineWithBothLanguagesAndRespectsEditsAndDeletion() = runBlocking {
        val memory = Room.inMemoryDatabaseBuilder(context, TrainerDatabase::class.java).build()
        try {
            val preserved = DeckRecord("original", "original payload")
            memory.dao().putDeck(preserved)
            val priorCache = CatalogCacheRecord("card:SVI:196", "existing reference", 7)
            memory.catalogDao().put(priorCache)
            RocketPresetInstaller.install(context, memory)
            val first = memory.dao().decks().first()
            assertEquals(2, first.size); assertEquals(preserved, first.first { it.id == "original" })
            val installed = json.decodeFromString<Deck>(first.first { it.id == RocketPreset.ID }.payload)
            assertEquals(60, installed.total); assertTrue(CardCatalog.supports(installed))
            assertEquals(priorCache, memory.catalogDao().get(priorCache.key))
            val refs = memory.catalogDao().records().first().filter { it.key.startsWith("card:") && it.key != priorCache.key }.map { json.decodeFromString<CardIdentity>(it.payload) }
            assertEquals(23, refs.size); assertTrue(refs.all { it.portuguese != null && it.english.rulesJson != null })
            val edited = installed.copy(name = "Nome escolhido pelo usuário")
            memory.dao().putDeck(DeckRecord(edited.id, json.encodeToString(edited)))
            RocketPresetInstaller.install(context, memory)
            assertEquals(edited, json.decodeFromString<Deck>(memory.dao().decks().first().first { it.id == edited.id }.payload))
            memory.dao().deleteDeck(RocketPreset.ID)
            RocketPresetInstaller.install(context, memory)
            assertEquals(listOf(preserved), memory.dao().decks().first())
        } finally { memory.close() }
        Unit
    }
    @Test fun nativePresetAppearsSelectableForBothSidesWithoutDownloading() = runBlocking {
        RocketPresetInstaller.install(context, db)
        val deck = local.decks.first().first { it.id == RocketPreset.ID }
        assertTrue(CardCatalog.supports(deck))
        tap("Nova partida")
        ui.waitUntil(15_000) { ui.onAllNodesWithText("${deck.name} (60/60)").fetchSemanticsNodes().size == 2 }
        ui.onAllNodesWithText("${deck.name} (60/60)")[0].performScrollTo().performClick()
        ui.onAllNodesWithText("${deck.name} (60/60)")[1].performScrollTo().performClick()
        tap("Preparar baralho virtual do BOT")
        ui.onNodeWithText("Campo inicial do BOT").assertExists()
        Unit
    }
    private suspend fun seed(mimic: Boolean = false): TrainingSession {
        val d = RocketPreset.deck(); val id = "ui-m15-${UUID.randomUUID()}"; sessions += id
        fun energy(ref: String, cards: List<CardId>) = cards.mapIndexed { index, card -> AttachedEnergy("$ref-$index", card) }
        val special = CardId("DRI", "182"); val psychic = CardId("SVE", "13"); val grass = CardId("SVE", "9")
        val active = PokemonInPlay("bot", CardId("DRI", if (mimic) "87" else "81"), 0,
            energies = energy("active", if (mimic) listOf(special) else listOf(special, psychic)))
        val bench = if (mimic) emptyList() else listOf(
            PokemonInPlay("spider", CardId("DRI", "20"), 0, energies = energy("bench", listOf(grass, psychic)), evolutionStack = listOf(CardId("DRI", "19"))),
            PokemonInPlay("bat", CardId("DRI", "120"), 0), PokemonInPlay("bird", CardId("DRI", "51"), 0))
        val board = PlayerBoard(active, bench)
        var cards = d.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        RulesSupport.knownCards(board).forEach { cards = VirtualBot.remove(cards, it) }
        val human = PlayerBoard(PokemonInPlay("human", CardId("TWM", "130"), 0),
            listOf(PokemonInPlay("human-bench", CardId("MEG", "76"), 0)), knownDeckCount = 45, handCount = 6)
        val state = GameState(id, human, board.copy(knownDeckCount = cards.size - 6), emptyList(),
            TurnState(3, PlayerId.BOT, drawPending = false), botDeckEntries = d.entries, humanDeckEntries = d.entries,
            ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            virtualBot = VirtualBotZones(cards.dropLast(6), cards.takeLast(6), 42)).also(VirtualBot::validate)
        val session = TrainingSession(state, d, d, Difficulty.INTERMEDIATE, 1, Long.MAX_VALUE - 15, botAutopilot = true)
        local.save(session)
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida"); waitFor(id) { it.pendingBotChoice != null }
        return session
    }
    @Test fun mewtwoAutomaticAttackResolvesTwoDiscardsAndPersistsWithoutLosingCopies() = runBlocking {
        val initial = seed(); val id = initial.state.id
        assertTrue(local.find(id)!!.pendingBotChoice!!.actionId.startsWith("attack:"))
        assertEquals(initial.state, local.find(id)!!.state)
        tap("Fiz o movimento • próxima jogada")
        waitFor(id) { it.state.effects.firstOrNull()?.kind == "rocket-erasure" && it.pendingBotChoice != null }
        assertEquals(0, local.find(id)!!.state.human.active!!.damage)
        tap("Fiz o movimento • próxima jogada")
        waitFor(id) { it.state.effects.firstOrNull()?.amount == 1 && it.pendingBotChoice != null }
        tap("Fiz o movimento • próxima jogada")
        waitFor(id) { it.state.turn.actor == PlayerId.HUMAN }
        val after = local.find(id)!!
        assertEquals(280, after.state.human.active!!.damage)
        assertEquals(2, after.state.bot.discard.size)
        assertEquals(0, after.state.bot.bench.first { it.instanceId == "spider" }.energies.size)
        assertTrue(after.state.turn.drawPending); assertNull(after.pendingBotChoice)
        VirtualBot.validate(after.state)
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        assertEquals(after, local.find(id))
        Unit
    }
    @Test fun mimikyuCopiesDragapultAndFinishesAllSixCounterChoices() = runBlocking {
        val initial = seed(mimic = true); val id = initial.state.id
        assertTrue(local.find(id)!!.pendingBotChoice!!.actionId.contains("mimic:phantom-dive"))
        tap("Fiz o movimento • próxima jogada")
        waitFor(id) { it.state.effects.firstOrNull()?.kind == "counters" && it.pendingBotChoice != null }
        assertEquals(200, local.find(id)!!.state.human.active!!.damage)
        for (left in 6 downTo 1) {
            waitFor(id) { it.state.effects.firstOrNull()?.count == left && it.pendingBotChoice != null }
            tap("Fiz o movimento • próxima jogada")
        }
        waitFor(id) { it.state.turn.actor == PlayerId.HUMAN }
        val after = local.find(id)!!
        assertEquals(60, after.state.human.bench.single().damage)
        VirtualBot.validate(after.state)
        assertTrue(after.state.effects.isEmpty())
        Unit
    }
}
