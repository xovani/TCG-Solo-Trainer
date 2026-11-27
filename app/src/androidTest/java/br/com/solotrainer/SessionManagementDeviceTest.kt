package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import kotlinx.serialization.json.Json

@RunWith(AndroidJUnit4::class)
class SessionManagementDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val database get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(database.dao())
    private val sessionIds = mutableListOf<String>()
    private val deckIds = mutableListOf<String>()
    @After fun clean() = runBlocking {
        sessionIds.forEach { database.dao().deleteSession(it) }
        deckIds.forEach { database.dao().deleteDeck(it) }
    }
    private fun seed(rank: Long = 80): TrainingSession = runBlocking {
        val id = "ui-m10-${UUID.randomUUID()}"; sessionIds += id
        val d = Deck("deck-$id", "Gestão $id", DeckImporter.parse(CardCatalog.referenceList).entries)
        deckIds += d.id; local.save(d)
        val s = SessionSetup.create(id, d, d, Difficulty.APPRENTICE, PlayerId.HUMAN, CardId("SVI", "063"), CardId("SVI", "063"),
            List(6) { CardId("SVE", "002") }, SessionSetup.checklist.indices.toSet(), 1).copy(updatedAt = Long.MAX_VALUE - rank)
        local.save(s); s
    }
    private fun tap(text: String) {
        val node = ui.onNodeWithText(text)
        val inDialog = ui.onAllNodes(hasText(text) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty()
        if (!inDialog) node.performScrollTo()
        node.performClick(); ui.waitForIdle()
    }
    private fun open() {
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida")
    }
    @Test fun finishWithoutResultPersistsAndRetainsItsHistory() = runBlocking {
        val s = seed(); open()
        tap("Finalizar partida")
        ui.onNodeWithText("Sem resultado").assertIsSelected()
        tap("Confirmar finalização")
        ui.waitUntil(15_000) { runBlocking { local.find(s.state.id)?.state?.result != null } }
        val saved = local.find(s.state.id)!!
        assertTrue(saved.state.result!!.abandoned)
        assertEquals(s.state.events.size + 1, saved.state.events.size)
        ui.onNodeWithText("Finalizar partida").assertDoesNotExist()
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        assertEquals(saved, local.find(s.state.id))
        assertTrue(local.decks.first().any { it.id == s.botDeck.id })
        Unit
    }
    @Test fun deleteRequiresConfirmationRemovesOnlySelectedSessionAndKeepsDecks() = runBlocking {
        val other = seed(100); val target = seed(80); open()
        tap("Excluir partida e histórico")
        tap("Cancelar")
        assertNotNull(local.find(target.state.id))
        tap("Excluir partida e histórico")
        tap("Excluir definitivamente")
        ui.waitUntil(15_000) { runBlocking { local.find(target.state.id) == null } }
        assertEquals(other, local.find(other.state.id))
        val decks = local.decks.first()
        assertTrue(decks.any { it.id == target.botDeck.id })
        assertTrue(decks.any { it.id == other.botDeck.id })
        ui.onNodeWithText("Histórico").assertExists()
        Unit
    }
    @Test fun retiredExperimentOpensAsArchiveAndCanBeFinishedWithoutLosingPayload() = runBlocking {
        val original = seed()
        val archived = original.copy(state = original.state.copy(ruleset = "gemma-v1"),
            retiredGenerativeState = Json.parseToJsonElement("""{"phase":"BOT","cards":[]}"""))
        local.save(archived); open()
        ui.onNodeWithText("Partida experimental arquivada").assertExists()
        ui.onNodeWithText("Solicitar decisão do BOT").assertDoesNotExist()
        tap("Finalizar partida"); tap("Confirmar finalização")
        ui.waitUntil(15_000) { runBlocking { local.find(archived.state.id)?.state?.result != null } }
        assertEquals(archived.retiredGenerativeState, local.find(archived.state.id)!!.retiredGenerativeState)
        Unit
    }
}
