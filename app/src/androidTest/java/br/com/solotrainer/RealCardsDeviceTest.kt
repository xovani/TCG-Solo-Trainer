package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.LocalTrainerRepository
import br.com.solotrainer.data.TrainerDatabase
import br.com.solotrainer.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Uses explicitly named, temporary fixtures in the real Room database; never clears user data. */
@RunWith(AndroidJUnit4::class)
class RealCardsDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val database get() = TrainerDatabase.get(InstrumentationRegistry.getInstrumentation().targetContext)
    private val repository get() = LocalTrainerRepository(database.dao())
    private val sessionIds = mutableListOf<String>()
    private val deckIds = mutableListOf<String>()
    private val deckNames = mutableSetOf<String>()
    private val lightning = CardId("SVE", "004")

    @After fun removeOnlyOwnFixtures() = runBlocking {
        sessionIds.forEach { database.dao().deleteSession(it) }
        val ownDecks = repository.decks.first().filter { it.name in deckNames }.map { it.id }
        (deckIds + ownDecks).distinct().forEach { database.dao().deleteDeck(it) }
    }

    private fun seed(checkup: Boolean = false, confusion: Boolean = false): String = runBlocking {
        val id = "ui-m2-${UUID.randomUUID()}"
        val deck = Deck("fixture-$id", "Teste UI M2", DeckImporter.parse(CardCatalog.referenceList).entries)
        val initial = SessionSetup.create(id, deck, deck, Difficulty.COMPETITIVE, PlayerId.BOT,
            CardId("OBF", "026"), CardId("SVI", "063"),
            listOf(CardId("SVI", "064"), CardId("SVI", "180"), CardId("SVI", "188"), CardId("SVI", "194"), lightning, CardId("SVE", "002")),
            SessionSetup.checklist.indices.toSet(), System.currentTimeMillis())
        // The energy already on the Active was attached during this turn.
        val state = initial.state.copy(turn = TurnState(3, PlayerId.BOT, PlayerId.BOT, drawPending = false, energyAttached = true),
            bot = initial.state.bot.copy(knownDeckCount = 46, active = initial.state.bot.active!!.copy(
                energies = listOf(AttachedEnergy("fixture-energy", lightning)),
                conditions = if (checkup) setOf(SpecialCondition.ASLEEP, SpecialCondition.POISONED) else if (confusion) setOf(SpecialCondition.CONFUSED) else emptySet())),
            botPrivateHand = if (confusion) List(6) { lightning } else initial.state.botPrivateHand,
            betweenTurns = checkup, checkupPending = checkup,
            events = initial.state.events + GameEvent("fixture", 3, System.currentTimeMillis(), InformationOrigin.USER_REPORTED,
                "Cenário hipotético instrumentado M2; não representa partida física do usuário."))
        sessionIds += id
        repository.save(initial.copy(state = state, updatedAt = System.currentTimeMillis()))
        id
    }
    private fun waitState(id: String, check: (GameState) -> Boolean) {
        try {
            ui.waitUntil(15_000) { runBlocking { repository.find(id)?.state?.let(check) == true } }
        } catch (error: Exception) {
            val state = runBlocking { repository.find(id)?.state }
            throw AssertionError("Fixture $id: active=${state?.bot?.active?.cardId}; turn=${state?.turn}; draws=${state?.pendingEffectDraws}; events=${state?.events?.takeLast(3)}\n${ui.onRoot().printToString()}", error)
        }
        ui.waitForIdle()
    }
    private fun tap(text: String) { ui.onNodeWithText(text).performScrollTo().performClick(); ui.waitForIdle() }
    private fun openSeed(id: String) {
        ui.waitUntil(15_000) { ui.onAllNodesWithText("Continuar partida").fetchSemanticsNodes().isNotEmpty() }
        ui.waitForIdle()
        // Room flow updates the latest session in Home without altering any existing sessions.
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida")
        ui.onNodeWithText("CARTAS REAIS SELECIONADAS • Competitivo").assertExists()
        assertEquals(id, runBlocking { repository.sessions.first().first().state.id })
    }

    @Test fun evolutionSupporterDrawsAndActivityRecreationPersist() {
        val id = seed()
        openSeed(id)
        tap("Solicitar decisão BOT Offline")
        ui.waitUntil(15_000) { runBlocking { repository.find(id)?.pendingBotChoice != null } }
        ui.onNodeWithText("Por que esta jogada?").assertExists()
        ui.onNodeWithText("Evolua Magnemite para Magneton", substring = true).assertExists()
        assertEquals(CardId("SVI", "063"), runBlocking { repository.find(id)!!.state.bot.active!!.cardId })
        tap("Executei fisicamente • confirmar ação")
        waitState(id) { it.bot.active!!.cardId == CardId("SVI", "064") }
        ui.onNodeWithText("Ativo: Magneton", substring = true).performScrollTo().assertIsDisplayed()
        tap("Solicitar decisão BOT Offline")
        tap("Executei fisicamente • confirmar ação")
        waitState(id) { it.pendingEffectDraws == 3 }
        for (remaining in 2 downTo 0) {
            tap("Basic Lightning Energy")
            tap("Confirmar compra física")
            waitState(id) { it.pendingEffectDraws == remaining }
        }
        val stored = runBlocking { repository.find(id)!!.state }
        assertEquals(43, stored.bot.knownDeckCount)
        assertTrue(stored.turn.supporterPlayed)
        assertEquals(listOf(CardId("SVI", "063")), stored.bot.active!!.evolutionStack)
        ui.activityRule.scenario.recreate()
        ui.waitUntil(15_000) { ui.onAllNodesWithText("Ativo: Magneton", substring = true).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(stored, runBlocking { repository.find(id)!!.state })
    }

    @Test fun checkupDisclosedCoinClearsSleepButKeepsPoisonAndRecordsDamage() {
        val id = seed(checkup = true)
        openSeed(id)
        tap("Cara")
        tap("Confirmar moedas e resolver Checape")
        waitState(id) { !it.betweenTurns }
        val state = runBlocking { repository.find(id)!!.state }
        assertEquals(10, state.bot.active!!.damage)
        assertEquals(setOf(SpecialCondition.POISONED), state.bot.active!!.conditions)
        assertEquals(PlayerId.HUMAN, state.turn.actor)
        assertTrue(state.turn.drawPending)
        assertTrue(state.events.last().description.contains("cara"))
    }

    @Test fun referenceImportSavesResolvedSixtyCardDeckThroughUi() {
        tap("Meus decks")
        tap("Preencher exemplo real de treino (60)")
        ui.onNodeWithText("60 / 60 cartas; 0 não resolvidas.").assertExists()
        val name = "Teste UI M2 ${UUID.randomUUID()}"
        deckNames += name
        ui.onNodeWithText("Nome do deck").performScrollTo().performTextReplacement(name)
        tap("Salvar deck local")
        var saved: Deck? = null
        ui.waitUntil(15_000) {
            saved = runBlocking { repository.decks.first().firstOrNull { it.name == name } }
            saved != null
        }
        deckIds += saved!!.id
        assertEquals(60, saved!!.total)
        assertTrue(CardCatalog.supports(saved!!))
        assertEquals("063", saved!!.entries.first { it.card.identityName == "Magnemite" }.card.id.number)
    }

    @Test fun confusionCoinMustBeReportedAgainAfterCancelingProposal() {
        val id = seed(confusion = true)
        openSeed(id)
        tap("Solicitar decisão BOT Offline")
        ui.onNodeWithText("Executei fisicamente • confirmar ação").performScrollTo().assertIsNotEnabled()
        tap("Cara")
        tap("Cancelar proposta")
        tap("Solicitar decisão BOT Offline")
        ui.onNodeWithText("Executei fisicamente • confirmar ação").performScrollTo().assertIsNotEnabled()
        tap("Coroa")
        tap("Executei fisicamente • confirmar ação")
        waitState(id) { it.turn.actor == PlayerId.HUMAN }
        val saved = runBlocking { repository.find(id)!!.state }
        assertEquals(30, saved.bot.active!!.damage)
        assertEquals(0, saved.human.active!!.damage)
    }
}
