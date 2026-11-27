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

/** Prepared for the next USB run; fixtures never replace existing user records. */
@RunWith(AndroidJUnit4::class)
class UserDecksDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val database get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(database.dao())
    private val deckIds = mutableListOf<String>()
    private val sessionIds = mutableListOf<String>()
    private fun deck(file: String): Deck {
        val id = "ui-m5-${UUID.randomUUID()}"
        val text = InstrumentationRegistry.getInstrumentation().context.assets.open("decks/$file").bufferedReader().use { it.readText() }
        return Deck(id, "Teste M5 $id", DeckImporter.parse(text).entries)
    }
    @After fun cleanup() = runBlocking {
        deckIds.forEach { database.dao().deleteDeck(it) }
        sessionIds.forEach { database.dao().deleteSession(it) }
    }
    private fun tap(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }
    private fun waitState(id: String, predicate: (GameState) -> Boolean) {
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.state?.let(predicate) == true } }
        ui.waitForIdle()
    }
    private fun seed(phantom: Boolean): String = runBlocking {
        val human = deck("mega-lucario-usuario.txt"); val bot = deck("dragapult-usuario.txt")
        val id = "ui-m5-${UUID.randomUUID()}"; sessionIds += id
        val initial = SessionSetup.create(id, human, bot, Difficulty.COMPETITIVE, PlayerId.BOT,
            CardId("MEG", "76"), CardId("TWM", "128"),
            listOf(CardId("TWM", "129"), CardId("TWM", "130"), CardId("SVE", "2"), CardId("SVE", "5"), CardId("SVI", "196"), CardId("SVI", "166")),
            SessionSetup.checklist.indices.toSet(), System.currentTimeMillis())
        val base = initial.state.copy(turn = TurnState(3, PlayerId.BOT, PlayerId.BOT, drawPending = false),
            botPrivateHand = emptyList(), bot = initial.state.bot.copy(active = initial.state.bot.active!!.copy(
                cardId = CardId("TWM", if (phantom) "130" else "129"),
                evolutionStack = if (phantom) listOf(CardId("TWM", "128"), CardId("TWM", "129")) else listOf(CardId("TWM", "128")),
                energies = if (phantom) listOf(AttachedEnergy("r", CardId("SVE", "2")), AttachedEnergy("p", CardId("SVE", "5"))) else emptyList())),
            human = initial.state.human.copy(active = initial.state.human.active!!.copy(cardId = CardId("MEG", "77")),
                bench = listOf(PokemonInPlay("target-bench", CardId("MEG", "76"), 0))),
            events = initial.state.events + GameEvent("fixture", 3, System.currentTimeMillis(), InformationOrigin.USER_REPORTED, "Cenário hipotético M5 para teste; não é partida física do usuário."))
        val next = if (phantom) TrainingRulesEngine().apply(base, GameAction.Attack("bot-active", "phantom-dive")) else TrainingRulesEngine().apply(base, GameAction.UseAbility("bot-active"))
        assertTrue(next is ApplyResult.Applied)
        local.save(initial.copy(state = (next as ApplyResult.Applied).state, updatedAt = System.currentTimeMillis()))
        id
    }
    private fun open(id: String) {
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida")
        assertEquals(id, runBlocking { local.sessions.first().first().state.id })
    }

    @Test fun twoUserDecksAreSelectableWithoutFictitiousCreationButtons() = runBlocking {
        val mega = deck("mega-lucario-usuario.txt"); val drag = deck("dragapult-usuario.txt")
        listOf(mega, drag).forEach { deckIds += it.id; local.save(it) }
        tap("Meus decks")
        ui.onNodeWithText("Adicionar dois decks fictícios de demonstração").assertDoesNotExist()
        tap("Voltar ao início"); tap("Nova partida")
        ui.onNodeWithText("Adicionar decks fictícios").assertDoesNotExist()
        val megaChip = ui.onAllNodesWithText("${mega.name} (60/60)")[0]
        megaChip.performScrollTo().assertIsEnabled().performClick().assertIsSelected()
        val dragChip = ui.onAllNodesWithText("${drag.name} (60/60)")[1]
        dragChip.performScrollTo().assertIsEnabled().performClick().assertIsSelected()
        Unit
    }
    @Test fun phantomCountersPersistAndResolveOneAtATimeAcrossActivityRecreation() {
        val id = seed(true); open(id)
        repeat(6) { index ->
            ui.onNodeWithText("Resolução de carta • BOT").assertExists()
            tap("Solicitar decisão BOT Offline"); tap("Executei fisicamente • confirmar ação")
            waitState(id) { if (index == 5) it.effects.isEmpty() else it.effects.firstOrNull()?.count == 5 - index }
            if (index == 0) { ui.activityRule.scenario.recreate(); ui.waitForIdle() }
        }
        val state = runBlocking { local.find(id)!!.state }
        assertEquals(60, state.human.bench.single().damage)
        assertEquals(PlayerId.HUMAN, state.turn.actor)
    }
    @Test fun topDeckCardsRequirePhysicalReportsBeforeBotCanChoose() {
        val id = seed(false); open(id)
        ui.onNodeWithText("Solicitar decisão BOT Offline").performScrollTo().assertIsNotEnabled()
        repeat(2) { index ->
            val state = runBlocking { local.find(id)!!.state }
            val energy = CardCatalog.cardsFor(state, PlayerId.BOT).first { it.energyType != null && RulesSupport.remaining(state, PlayerId.BOT, it.id) > 0 }
            val label = runBlocking { PreferencesRepository(context).preferences.first().cardLanguage }.let { language ->
                runBlocking { CardCatalogRepository(RoomCatalogStore(database.catalogDao()), TcgdexRemote()).identities.first()[catalogKey(energy.id)] }?.text(language)?.name ?: energy.originalName
            }
            tap(label); tap("Registrar carta olhada do BOT")
            waitState(id) { if (index == 0) it.effects.firstOrNull()?.chosen?.size == 1 else it.effects.firstOrNull()?.kind == "pick-top" }
        }
        ui.onNodeWithText("Solicitar decisão BOT Offline").performScrollTo().assertIsEnabled()
        tap("Solicitar decisão BOT Offline"); tap("Executei fisicamente • confirmar ação")
        waitState(id) { it.effects.isEmpty() }
        assertEquals(1, runBlocking { local.find(id)!!.state.botPrivateHand.size })
    }
}
