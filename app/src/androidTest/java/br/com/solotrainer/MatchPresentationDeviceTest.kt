package br.com.solotrainer

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class MatchPresentationDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val db get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(db.dao())
    private val preferences get() = PreferencesRepository(context)
    private val ids = mutableListOf<String>()
    private val deckIds = mutableListOf<String>()
    private lateinit var originalLanguage: CardLanguage
    @Before fun language() = runBlocking {
        originalLanguage = preferences.preferences.first().cardLanguage
        if (originalLanguage != CardLanguage.PORTUGUESE) preferences.setCardLanguage(CardLanguage.PORTUGUESE)
        RocketPresetInstaller.install(context, db)
    }
    @After fun clean() = runBlocking {
        ids.forEach { db.dao().deleteSession(it) }
        deckIds.forEach { db.dao().deleteDeck(it) }
        if (preferences.preferences.first().cardLanguage != originalLanguage) preferences.setCardLanguage(originalLanguage)
    }
    private fun tap(text: String) { ui.onNodeWithText(text).performScrollTo().performClick(); ui.waitForIdle() }
    private fun waitFor(id: String, condition: (TrainingSession) -> Boolean) {
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.let(condition) == true } }; ui.waitForIdle()
    }
    private fun scroll() = ui.onNodeWithTag("screen-scroll").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
    private suspend fun seed(actor: PlayerId): TrainingSession {
        val deck = RocketPreset.deck(); val id = "ui-m151-${UUID.randomUUID()}"; ids += id
        fun c(n: Int) = CardId("DRI", "$n")
        val special = c(182); val psychic = CardId("SVE", "13"); val grass = CardId("SVE", "9")
        val active = PokemonInPlay("bot", c(81), 0, energies = listOf(AttachedEnergy("a1", special), AttachedEnergy("a2", psychic)))
        val bench = listOf(PokemonInPlay("spider", c(20), 0, energies = listOf(AttachedEnergy("b1", grass), AttachedEnergy("b2", psychic)), evolutionStack = listOf(c(19))),
            PokemonInPlay("bat", c(120), 0), PokemonInPlay("bird", c(51), 0))
        val board = PlayerBoard(active, bench)
        var cards = deck.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        RulesSupport.knownCards(board).forEach { cards = VirtualBot.remove(cards, it) }
        val human = if (actor == PlayerId.HUMAN) board.copy(knownDeckCount = 40, handCount = 6) else
            PlayerBoard(PokemonInPlay("human", CardId("TWM", "130"), 0), knownDeckCount = 45, handCount = 6)
        val s = GameState(id, human, board.copy(knownDeckCount = cards.size - 6), emptyList(), TurnState(3, actor, drawPending = false),
            botDeckEntries = deck.entries, humanDeckEntries = deck.entries, ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            virtualBot = VirtualBotZones(cards.dropLast(6), cards.takeLast(6), 75)).also(VirtualBot::validate)
        val session = TrainingSession(s, deck, deck, Difficulty.INTERMEDIATE, 1, Long.MAX_VALUE - 1, botAutopilot = true)
        local.save(session)
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida")
        if (actor == PlayerId.BOT) waitFor(id) { it.pendingBotChoice != null }
        return session
    }
    private fun switchLanguage(language: String) {
        tap("Voltar ao início"); tap("Configurações"); tap(language); tap("Voltar ao início"); tap("Continuar partida")
    }
    @Test fun startingMatchAfterBottomOfPreparationShowsTopAndKeepsManualScrolling() = runBlocking {
        val d = RocketPreset.deck().copy(id = "ui-m151-${UUID.randomUUID()}", name = "Teste rolagem ${UUID.randomUUID()}")
        deckIds += d.id; local.save(d)
        tap("Nova partida")
        ui.waitUntil(15_000) { ui.onAllNodesWithText("${d.name} (60/60)").fetchSemanticsNodes().size == 2 }
        ui.onAllNodesWithText("${d.name} (60/60)")[0].performScrollTo().performClick()
        ui.onAllNodesWithText("${d.name} (60/60)")[1].performScrollTo().performClick()
        tap("Preparar baralho virtual do BOT")
        tap("Mewtwo ex da Equipe Rocket")
        VirtualSessionSetup.checklist.forEach(::tap)
        ui.onNodeWithText("Confirmar preparação e iniciar").performScrollTo()
        assertTrue(scroll() > 0f)
        val previous = local.sessions.first().map { it.state.id }.toSet()
        tap("Confirmar preparação e iniciar")
        ui.waitUntil(15_000) { runBlocking { local.sessions.first().any { it.humanDeck.id == d.id && it.state.id !in previous } } }
        val session = local.sessions.first().first { it.humanDeck.id == d.id && it.state.id !in previous }; ids += session.state.id
        ui.waitUntil(10_000) { scroll() == 0f }
        ui.onNodeWithTag("screen-title").assertIsDisplayed()
        ui.onNodeWithText("Mesa física").assertIsDisplayed()
        ui.onNodeWithText("Histórico cronológico").performScrollTo(); assertTrue(scroll() > 0f)
        val before = scroll()
        tap("Rolar D6 virtual e registrar")
        ui.waitForIdle()
        assertTrue(scroll() > 0f) // A state update on the same match must not jump back to its top.
        assertTrue(before > 0f)
        Unit
    }
    @Test fun humanOptionsAndConfirmationFollowLanguageWithoutChangingTheGame() = runBlocking {
        val initial = seed(PlayerId.HUMAN)
        ui.onNodeWithTag("choice-open").performScrollTo().performClick()
        ui.onNodeWithText("Bola de Supressão", substring = true).performClick()
        ui.onAllNodesWithText("Use Bola de Supressão", substring = true).assertCountEquals(1)
        ui.onAllNodesWithText("Erasure Ball", substring = true).assertCountEquals(0)
        ui.onNodeWithText("Cancelar").performClick(); ui.waitForIdle()
        switchLanguage("English")
        ui.onNodeWithTag("choice-open").performScrollTo().performClick()
        ui.onNodeWithText("Erasure Ball", substring = true).performScrollTo().assertIsDisplayed()
        ui.onAllNodesWithText("Bola de Supressão", substring = true).assertCountEquals(0)
        ui.onNodeWithText("Erasure Ball", substring = true).performClick()
        assertEquals(initial.state, local.find(initial.state.id)!!.state)
        switchLanguage("Português")
        ui.onNodeWithTag("choice-open").performScrollTo().performClick()
        ui.onNodeWithText("Bola de Supressão", substring = true).performScrollTo().assertIsDisplayed()
        assertEquals(initial.state, local.find(initial.state.id)!!.state)
        Unit
    }
    @Test fun botProposalAndExplanationFollowLanguageWithoutReplacingSavedAction() = runBlocking {
        val initial = seed(PlayerId.BOT); val id = initial.state.id
        val saved = local.find(id)!!
        ui.onNodeWithText("Use Bola de Supressão", substring = true).assertExists()
        tap("Por que esta jogada?")
        ui.onAllNodesWithText("Erasure Ball", substring = true).assertCountEquals(0)
        switchLanguage("English")
        ui.onNodeWithText("Use Erasure Ball", substring = true).assertExists()
        assertEquals(saved.pendingBotChoice, local.find(id)!!.pendingBotChoice)
        assertEquals(initial.state, local.find(id)!!.state)
        switchLanguage("Português")
        ui.onNodeWithText("Use Bola de Supressão", substring = true).assertExists()
        assertEquals(saved.pendingBotChoice, local.find(id)!!.pendingBotChoice)
        Unit
    }
}
