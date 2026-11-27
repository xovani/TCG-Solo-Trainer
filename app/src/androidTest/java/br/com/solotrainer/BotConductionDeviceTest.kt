package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class BotConductionDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val database get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(database.dao())
    private val ids = mutableListOf<String>()
    @After fun clean() = runBlocking { ids.forEach { database.dao().deleteSession(it) } }
    private fun tap(text: String) { ui.onNodeWithText(text).performScrollTo().performClick(); ui.waitForIdle() }
    private fun waitFor(id: String, condition: (TrainingSession) -> Boolean) {
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.let(condition) == true } }; ui.waitForIdle()
    }
    private suspend fun seed(confused: Boolean = false): TrainingSession {
        val id = "ui-m14-${UUID.randomUUID()}"; ids += id
        val text = InstrumentationRegistry.getInstrumentation().context.assets.open("decks/mega-lucario-usuario.txt").bufferedReader().use { it.readText() }
        val deck = Deck("fixture-$id", "Condução automática", DeckImporter.parse(text).entries)
        val riolu = CardId("MEG", "76"); val fighting = CardId("SVE", "6")
        val active = PokemonInPlay("bot", riolu, 0, conditions = if (confused) setOf(SpecialCondition.CONFUSED) else emptySet(),
            energies = if (confused) listOf(AttachedEnergy("attached", fighting)) else emptyList())
        val hand = if (confused) emptyList() else listOf(fighting)
        var remaining = deck.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        (RulesSupport.knownCards(PlayerBoard(active)) + hand).forEach { remaining = VirtualBot.remove(remaining, it) }
        val state = GameState(id, PlayerBoard(PokemonInPlay("human", CardId("MEG", "77"), 0), knownDeckCount = 47, handCount = 6),
            PlayerBoard(active, knownDeckCount = remaining.size - 6), hand, TurnState(3, PlayerId.BOT, drawPending = false),
            botDeckEntries = deck.entries, humanDeckEntries = deck.entries, ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            virtualBot = VirtualBotZones(remaining.dropLast(6), remaining.takeLast(6), 42))
        VirtualBot.validate(state)
        val session = TrainingSession(state, deck, deck, Difficulty.INTERMEDIATE, 1, Long.MAX_VALUE - 60, botAutopilot = true)
        local.save(session)
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida")
        waitFor(id) { it.pendingBotChoice != null }
        return session
    }
    @Test fun automaticProposalsChainPhysicalConfirmationsAndStopAtHumanTurn() = runBlocking {
        val initial = seed(); val id = initial.state.id
        assertEquals(initial.state, local.find(id)!!.state)
        ui.onNodeWithText("Solicitar decisão BOT Offline").assertDoesNotExist()
        assertTrue(local.find(id)!!.pendingBotChoice!!.actionId.startsWith("energy:"))
        tap("Fiz o movimento • próxima jogada")
        waitFor(id) { it.pendingBotChoice?.actionId?.startsWith("attack:") == true }
        val afterEnergy = local.find(id)!!.state
        assertEquals(1, afterEnergy.bot.active!!.energies.size)
        assertEquals(0, afterEnergy.human.active!!.damage)
        tap("Fiz o movimento • próxima jogada")
        waitFor(id) { it.state.turn.actor == PlayerId.HUMAN }
        val done = local.find(id)!!
        assertEquals(30, done.state.human.active!!.damage)
        assertNull(done.pendingBotChoice)
        assertEquals(BotConduction.Status.HUMAN_TURN, BotConduction.status(done))
        assertTrue(done.state.turn.drawPending) // Human draw was not invented.
        VirtualBot.validate(done.state)
        ui.onNodeWithText("Sua vez").assertExists()
        Unit
    }
    @Test fun cancelPausesWithoutChangingCardsResumeProposesAgainAndUndoPauses() = runBlocking {
        val initial = seed(); val id = initial.state.id
        tap("Cancelar proposta e pausar")
        waitFor(id) { it.botAutopilotPaused && it.pendingBotChoice == null }
        assertEquals(initial.state, local.find(id)!!.state)
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        assertTrue(local.find(id)!!.botAutopilotPaused)
        tap("Retomar condução")
        waitFor(id) { it.pendingBotChoice != null && !it.botAutopilotPaused }
        tap("Fiz o movimento • próxima jogada")
        waitFor(id) { it.state.bot.active!!.energies.size == 1 && it.pendingBotChoice != null }
        tap("Desfazer última ação confirmada")
        waitFor(id) { it.botAutopilotPaused && it.state.bot.active!!.energies.isEmpty() }
        val undone = local.find(id)!!
        assertNull(undone.pendingBotChoice)
        assertEquals(initial.state.virtualBot, undone.state.virtualBot)
        VirtualBot.validate(undone.state)
        Unit
    }
    @Test fun confusedAttackWaitsForPhysicalCoinAndNeverExecutesItself() = runBlocking {
        val initial = seed(confused = true); val id = initial.state.id
        assertTrue(local.find(id)!!.pendingBotChoice!!.actionId.startsWith("attack:"))
        ui.onNodeWithText("Fiz o movimento • próxima jogada").performScrollTo().assertIsNotEnabled()
        assertEquals(initial.state, local.find(id)!!.state)
        tap("Coroa")
        tap("Fiz o movimento • próxima jogada")
        waitFor(id) { it.state.turn.actor == PlayerId.HUMAN }
        val done = local.find(id)!!
        assertEquals(30, done.state.bot.active!!.damage)
        assertEquals(0, done.state.human.active!!.damage)
        assertNull(done.pendingBotChoice)
        Unit
    }
    @Test fun leavingTheMatchStopsNewProposalsAndResumingKeepsTheSavedOne() = runBlocking {
        val initial = seed(); val id = initial.state.id
        val pending = local.find(id)!!.pendingBotChoice
        tap("Voltar ao início")
        assertEquals(initial.state, local.find(id)!!.state)
        assertEquals(pending, local.find(id)!!.pendingBotChoice)
        tap("Continuar partida")
        ui.onNodeWithText("Por que esta jogada?").assertExists()
        assertEquals(pending, local.find(id)!!.pendingBotChoice)
        assertEquals(initial.state, local.find(id)!!.state)
        Unit
    }
}
