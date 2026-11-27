package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Device-only checks. Delete only these UUID-tagged fixtures, never user data. */
@RunWith(AndroidJUnit4::class)
class VirtualBotDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val database get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(database.dao())
    private val decks = mutableListOf<String>()
    private val sessions = mutableListOf<String>()
    private fun deck(): Deck {
        val id = "ui-m8-${UUID.randomUUID()}"
        val text = InstrumentationRegistry.getInstrumentation().context.assets.open("decks/mega-lucario-usuario.txt").bufferedReader().use { it.readText() }
        return Deck(id, "Teste virtual $id", DeckImporter.parse(text).entries)
    }
    private fun tap(text: String) { ui.onNodeWithText(text).performScrollTo().performClick(); ui.waitForIdle() }
    @After fun cleanup() = runBlocking {
        local.sessions.first().filter { it.humanDeck.id in decks }.forEach { database.dao().deleteSession(it.state.id) }
        sessions.forEach { database.dao().deleteSession(it) }
        decks.forEach { database.dao().deleteDeck(it) }
    }
    @Test fun newSetupGeneratesBotCardsWithoutManualHandEntry() = runBlocking {
        val d = deck(); decks += d.id; local.save(d)
        tap("Nova partida")
        ui.waitUntil(15_000) { ui.onAllNodesWithText("${d.name} (60/60)").fetchSemanticsNodes().size == 2 }
        ui.onAllNodesWithText("${d.name} (60/60)")[0].performScrollTo().performClick()
        ui.onAllNodesWithText("${d.name} (60/60)")[1].performScrollTo().performClick()
        tap("Preparar baralho virtual do BOT")
        ui.waitUntil(15_000) { ui.onAllNodesWithText("Campo inicial do BOT").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Mão privada do BOT", substring = true).assertDoesNotExist()
        tap("Riolu")
        VirtualSessionSetup.checklist.forEach(::tap)
        tap("Confirmar preparação e iniciar")
        ui.waitUntil(15_000) { runBlocking { local.sessions.first().any { it.humanDeck.id == d.id } } }
        val s = local.sessions.first().first { it.humanDeck.id == d.id }.state
        assertNotNull(s.virtualBot)
        VirtualBot.validate(s)
        ui.onNodeWithText("Mostrar mão privada do BOT", substring = true).assertDoesNotExist()
        Unit
    }
    @Test fun pendingDecisionResumesWithoutMovingCardsAndUndoRestoresVirtualOrder() = runBlocking {
        val d = deck(); val id = "ui-m8-${UUID.randomUUID()}"; sessions += id
        val initial = VirtualSessionSetup.create(id, d, d, Difficulty.INTERMEDIATE, PlayerId.BOT,
            CardId("MEG", "76"), emptyList(), VirtualSessionSetup.opening(d, 42), VirtualSessionSetup.checklist.indices.toSet(), 1)
        val s = SelectedRulesEngine({ 1 }, { UUID.randomUUID().toString() }).advanceVirtual(initial.state)
        local.save(initial.copy(state = s, updatedAt = Long.MAX_VALUE - 80))
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida"); tap("Solicitar decisão BOT Offline")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.pendingBotChoice != null } }
        assertEquals(s, local.find(id)!!.state)
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        // Recreation retains the ViewModel and match screen; reopen to exercise the persisted proposal.
        tap("Voltar ao início")
        tap("Continuar partida")
        ui.onNodeWithText("Por que esta jogada?").performScrollTo().assertExists()
        assertEquals(s, local.find(id)!!.state)
        tap("Executei fisicamente • confirmar ação")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.state?.botDecisionHistory?.size == 1 } }
        assertNull(local.find(id)!!.pendingBotChoice)
        tap("Desfazer última ação confirmada")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.state?.botDecisionHistory?.isEmpty() == true } }
        val restored = local.find(id)!!.state
        assertEquals(s.virtualBot, restored.virtualBot)
        assertEquals(s.botPrivateHand, restored.botPrivateHand)
        VirtualBot.validate(restored)
    }
}
