package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import br.com.solotrainer.ui.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Isolated Room data. Never installs fixture decks/sessions in the user's database. */
@RunWith(AndroidJUnit4::class)
class SoloGuidedDeviceTest {
    @get:Rule val ui = createComposeRule()
    private lateinit var database: TrainerDatabase
    private lateinit var model: TrainerViewModel
    private val store = ViewModelStore()
    @Before fun prepare() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, TrainerDatabase::class.java).build()
        runBlocking { DeckLibraryInstaller.install(context, database) }
        ui.runOnIdle {
            val factory = object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    @Suppress("UNCHECKED_CAST")
                    return TrainerViewModel(PreferencesRepository(context), LocalTrainerRepository(database.dao()),
                        CardCatalogRepository(RoomCatalogStore(database.catalogDao()), CatalogRemote { error("Network forbidden in offline test") })) as T
                }
            }
            model = ViewModelProvider(store, factory)[TrainerViewModel::class.java]
        }
        ui.setContent { SoloTrainerApp(model) }
        ui.waitUntil(15_000) { model.decks.value.size == 12 && model.identities.value.size == 192 }
    }
    @After fun close() {
        ui.runOnIdle { store.clear() }
        database.close()
    }
    private fun tap(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }
    private fun idleWork() { ui.waitUntil(15_000) { !model.busy.value }; ui.waitForIdle() }
    private fun scrollPosition() = ui.onNodeWithTag("screen-scroll").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
    private fun configure() {
        tap("Nova partida"); tap("Solo Guiado")
        ui.runOnIdle {
            model.updateSetup(model.setup.value.copy(humanDeckId = "preset-dialga-v1", botDeckId = "preset-dialga-v1",
                humanActive = CardId("MEG", "95"), botActive = CardId("MEG", "95"),
                botHand = List(6) { CardId("SVE", "8") }, first = PlayerId.BOT))
        }
    }
    private fun start() {
        configure()
        SoloGuidedTraining.checklist.forEach(::tap)
        tap("Confirmar preparação e iniciar"); idleWork()
        assertEquals(SoloGuidedTraining.RULESET, model.active.value!!.state.ruleset)
    }

    @Test fun ordinaryActionsStayAtActionsAndEndingTurnReturnsToTop() {
        configure()
        ui.runOnIdle { model.updateSetup(model.setup.value.copy(first = PlayerId.HUMAN)) }
        SoloGuidedTraining.checklist.forEach(::tap)
        tap("Confirmar preparação e iniciar"); idleWork()
        tap("Confirmar compra física"); idleWork()
        ui.waitUntil(10_000) { scrollPosition() > 0f }
        val actionsTop = ui.onNodeWithTag("match-actions").fetchSemanticsNode().boundsInRoot.top
        val viewportTop = ui.onNodeWithTag("screen-scroll").fetchSemanticsNode().boundsInRoot.top
        val range = ui.onNodeWithTag("screen-scroll").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue("Actions should be at the viewport top, or clamped by the end of the content: top=$actionsTop viewport=$viewportTop scroll=${range.value()} max=${range.maxValue()}",
            kotlin.math.abs(actionsTop - viewportTop) < 12f || kotlin.math.abs(range.value() - range.maxValue()) < 1f)
        ui.onNodeWithTag("match-actions").assertIsDisplayed()
        tap("Encerrei meu turno físico"); idleWork()
        ui.waitUntil(10_000) { scrollPosition() == 0f }
        ui.onNodeWithTag("screen-title").assertIsDisplayed()
        tap("Rolar D6 virtual e registrar"); idleWork()
        assertTrue("An ordinary dice update must preserve manual scrolling", scrollPosition() > 0f)
    }

    @Test fun modeIsFirstPreparationChoiceAndChecklistsAreSeparate() {
        tap("Nova partida")
        val modeY = ui.onNodeWithText("BOT Autônomo").fetchSemanticsNode().boundsInRoot.top
        val levelY = ui.onNodeWithText("Dificuldade").fetchSemanticsNode().boundsInRoot.top
        assertTrue(modeY < levelY)
        ui.runOnIdle { model.updateSetup(model.setup.value.copy(checked = setOf(0, 1))) }
        tap("Solo Guiado")
        assertTrue(model.setup.value.checked.isEmpty()); assertNull(model.setup.value.virtualOpening)
        ui.onNodeWithText("Preparar baralho virtual do BOT").assertDoesNotExist()
        SoloGuidedTraining.checklist.forEach { ui.onNodeWithText(it).performScrollTo().assertIsOff() }
        tap("BOT Autônomo")
        ui.onNodeWithText("BOT com baralho virtual").performScrollTo().assertExists()
        ui.onNodeWithText("Condução automática do BOT").performScrollTo().assertIsOn()
        VirtualSessionSetup.checklist.forEach { ui.onNodeWithText(it).performScrollTo().assertIsOff() }
    }

    @Test fun physicalPreparationStartsOnlyAfterItsOwnChecklistWithoutVirtualDeck() {
        configure()
        ui.onNodeWithText("Confirmar preparação e iniciar").performScrollTo().assertIsNotEnabled()
        SoloGuidedTraining.checklist.forEach(::tap)
        tap("Confirmar preparação e iniciar"); idleWork()
        val session = model.active.value!!
        assertEquals(SoloGuidedTraining.RULESET, session.state.ruleset)
        assertNull(session.state.virtualBot); assertFalse(session.botAutopilot)
        assertEquals(6, session.state.botPrivateHand.size)
        ui.onNodeWithText("Solo Guiado").performScrollTo().assertExists()
    }

    @Test fun coinAndDiceShowPersistAndUndoWithoutMovingCards() {
        start()
        val before = model.active.value!!
        tap("Jogar moeda virtual e registrar"); idleWork()
        val flipped = model.active.value!!
        assertTrue(flipped.state.events.last().description.matches(Regex("Moeda virtual: (Cara|Coroa)\\..*")))
        assertEquals(before.state.bot, flipped.state.bot); assertEquals(before.state.botPrivateHand, flipped.state.botPrivateHand)
        ui.onNodeWithText("Último sorteio livre • ${flipped.state.events.last().description}").performScrollTo().assertExists()
        tap("Rolar D6 virtual e registrar"); idleWork()
        assertTrue(model.active.value!!.state.events.last().description.matches(Regex("D6 virtual: [1-6]\\..*")))
        ui.runOnIdle { model.openSession(before.state.id) }; idleWork()
        assertTrue(model.active.value!!.state.events.last().description.startsWith("D6 virtual:"))
        tap("Desfazer último registro • reverta as cartas físicas"); idleWork()
        assertTrue(model.active.value!!.state.events.contains(flipped.state.events.last()))
        assertTrue(model.active.value!!.state.events.last().description.contains("desfeita"))
        assertEquals(before.state.bot, model.active.value!!.state.bot)
    }

    @Test fun guidedDecisionRequiresPhysicalEligibilityConfirmation() {
        start()
        ui.runOnIdle { model.physicalDraw(CardId("SVE", "8")) }; idleWork()
        ui.onNodeWithTag("guided-decide").performScrollTo().assertIsNotEnabled()
        tap("Conferir as opções; as não marcadas ficam fora desta decisão")
        ui.onNodeWithTag("guided-decide").performScrollTo().assertIsEnabled().performClick(); idleWork()
        assertEquals(PhysicalMove.END, model.active.value!!.state.physicalBot!!.proposal!!.move)
        assertEquals(47 - 1, model.active.value!!.state.bot.knownDeckCount)
    }
}
