package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class StrategicBotDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val database get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(database.dao())
    private val ids = mutableListOf<String>()
    @After fun cleanup() = runBlocking { ids.forEach { database.dao().deleteSession(it) } }
    private fun seed(winning: Boolean): String = runBlocking {
        val id = "ui-m7-${UUID.randomUUID()}"; ids += id
        val text = if (winning) InstrumentationRegistry.getInstrumentation().context.assets.open("decks/mega-lucario-usuario.txt").bufferedReader().use { it.readText() } else CardCatalog.referenceList
        val deck = Deck("fixture-$id", "Teste estratégico Kotlin", DeckImporter.parse(text).entries)
        val active = if (winning) CardId("MEG", "76") else CardId("SVI", "063")
        val other = if (winning) CardId("MEG", "76") else CardId("OBF", "026")
        val energy = if (winning) CardId("SVE", "6") else CardId("SVE", "004")
        val initial = SessionSetup.create(id, deck, deck, Difficulty.COMPETITIVE, PlayerId.BOT, other, active,
            List(6) { energy }, SessionSetup.checklist.indices.toSet(), System.currentTimeMillis())
        val next = initial.state.copy(turn = TurnState(3, PlayerId.BOT, PlayerId.BOT, drawPending = false),
            human = if (winning) initial.state.human.copy(active = PokemonInPlay("human-active", CardId("MEG", "77"), 0, damage = 100), bench = listOf(PokemonInPlay("human-bench", active, 0))) else initial.state.human,
            bot = if (winning) initial.state.bot.copy(active = PokemonInPlay("bot-active", CardId("MEG", "77"), 0,
                energies = List(2) { AttachedEnergy("attached-$it", energy) }, evolutionStack = listOf(active)), prizesRemaining = 3) else initial.state.bot,
            botPrivateHand = if (winning) emptyList() else listOf(CardId("SVE", "002"), energy),
            events = initial.state.events + GameEvent("fixture", 3, System.currentTimeMillis(), InformationOrigin.USER_REPORTED,
                "Cenário instrumentado hipotético M7; não é uma partida física do usuário."))
        local.save(initial.copy(state = next, updatedAt = Long.MAX_VALUE - 100, botStrategy = BotStrategyConfig.forDeck(deck)))
        id
    }
    private fun tap(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }
    private fun open() {
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida")
    }
    private fun request() {
        tap("Solicitar decisão BOT Offline")
        ui.waitUntil(15_000) { ui.onAllNodesWithText("Por que esta jogada?").fetchSemanticsNodes().isNotEmpty() }
    }
    private fun waitState(id: String, predicate: (GameState) -> Boolean) {
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.state?.let(predicate) == true } }
        ui.waitForIdle()
    }
    @Test fun strategicKnockoutWaitsForConfirmationThenPersistsTypedHistoryAndPrizes() {
        val id = seed(true); open(); request()
        ui.onNodeWithText("Pontuação estratégica:", substring = true).performScrollTo().assertExists()
        val identities = runBlocking { database.catalogDao().records().first() }.filter { it.key.startsWith("card:") }.map {
            Json { ignoreUnknownKeys = true }.decodeFromString<CardIdentity>(it.payload)
        }.associateBy { catalogKey(it.id) }
        val language = runBlocking { PreferencesRepository(context).preferences.first().cardLanguage }
        ui.onNodeWithText(CardTextLocalizer(identities, language).text("Mega Brave"), substring = true).assertExists()
        assertEquals(100, runBlocking { local.find(id)!!.state.human.active!!.damage })
        assertTrue(runBlocking { local.find(id)!!.state.botDecisionHistory.isEmpty() })
        tap("Executei fisicamente • confirmar ação")
        waitState(id) { it.pendingPrizeClaims[PlayerId.BOT] == 3 }
        val saved = runBlocking { local.find(id)!!.state }
        assertEquals("attack", saved.botDecisionHistory.single().kind)
        assertNull(saved.result) // No unknown Prize is selected by the provider.
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        assertEquals(saved, runBlocking { local.find(id)!!.state })
    }
    @Test fun strategicEnergyDecisionUsesTheCorrectTypeAndCancellationDoesNotMoveCards() {
        val id = seed(false); open(); request()
        tap("Cancelar proposta")
        val unchanged = runBlocking { local.find(id)!!.state }
        assertTrue(unchanged.bot.active!!.energies.isEmpty())
        assertTrue(unchanged.botDecisionHistory.isEmpty())
        request(); tap("Executei fisicamente • confirmar ação")
        waitState(id) { it.turn.energyAttached }
        val saved = runBlocking { local.find(id)!!.state }
        assertEquals(CardId("SVE", "004"), saved.bot.active!!.energies.single().cardId)
        assertEquals("energy", saved.botDecisionHistory.single().kind)
    }
    @Test fun localStrategicEvaluationHasBoundedWorkOnTheActualPhone() {
        val id = seed(true)
        val state = runBlocking { local.find(id)!!.state }
        val actions = TrainingRulesEngine().legalActions(state, PlayerId.BOT)
        val request = BotDecisionRequest(BotViewProjector.project(state), actions, Difficulty.COMPETITIVE)
        val durations = (1..20).map {
            val start = System.nanoTime()
            val result = runBlocking(Dispatchers.Default) { KotlinStrategicBot().decide(request) } as BotDecisionResult.Selected
            assertTrue(result.explanation.searchedNodes <= request.budget.maxNodes)
            assertTrue(actions.any { it.id == result.explanation.actionId })
            (System.nanoTime() - start) / 1_000_000
        }.sorted()
        android.util.Log.i("StrategicBotBenchmark", "samples=20 p50_ms=${durations[10]} p95_ms=${durations[18]} max_ms=${durations.last()}")
        assertTrue("Unexpected evaluation delay: $durations", durations.last() < 2000)
    }
}
