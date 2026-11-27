package br.com.solotrainer

import android.content.Context
import android.content.ContextWrapper
import java.io.File
import java.util.UUID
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
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Isolated Room data. Never installs fixture decks/sessions in the user's database. */
@RunWith(AndroidJUnit4::class)
class Stage67MatchDeviceTest {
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
                    return TrainerViewModel(PreferencesRepository(object : ContextWrapper(context) {
                            private val isolated = File(context.cacheDir, "stage67-match-prefs/${UUID.randomUUID()}").also { it.mkdirs() }
                            override fun getApplicationContext(): Context = this
                            override fun getFilesDir(): File = isolated
                        }), LocalTrainerRepository(database.dao()),
                        CardCatalogRepository(RoomCatalogStore(database.catalogDao()), CatalogRemote { error("Network forbidden in offline test") }), knowledge = KnowledgeRepository(database)) as T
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
        tap("Conferi as opções; as não marcadas ficam fora desta decisão")
        ui.onNodeWithTag("guided-decide").performScrollTo().assertIsEnabled().performClick(); idleWork()
        assertEquals(PhysicalMove.END, model.active.value!!.state.physicalBot!!.proposal!!.move)
        assertEquals(47 - 1, model.active.value!!.state.bot.knownDeckCount)
    }

    @Test fun autonomousLegalDecisionUndoAndResumePreserveVirtualCards() {
        val deck = model.decks.value.single { it.id == "preset-mega-lucario-v1" }
        val knowledge = SessionEffectKnowledge.capture(listOf(deck), model.identities.value)
        val initial = VirtualSessionSetup.create("stage67-autonomous-isolated", deck, deck, Difficulty.INTERMEDIATE,
            PlayerId.BOT, CardId("MEG", "76"), emptyList(), VirtualSessionSetup.opening(deck, 42),
            VirtualSessionSetup.checklist.indices.toSet(), 1, knowledge = knowledge).copy(botAutopilot = false)
        val engine = SelectedRulesEngine({ 1 }, { UUID.randomUUID().toString() })
        val before = engine.advanceVirtual(initial.state)
        val local = LocalTrainerRepository(database.dao())
        runBlocking { local.save(initial.copy(state = before)) }
        ui.runOnIdle { model.openSession(initial.state.id) }; idleWork()
        ui.runOnIdle { model.requestDecision() }; idleWork()
        assertNull(model.error.value)
        val decision = model.decision.value!!
        assertTrue(engine.legalActions(before, PlayerId.BOT).any { it.id == decision.action.id })
        ui.runOnIdle { model.confirmDecision() }; idleWork()
        assertNull(model.error.value)
        PlayerId.entries.forEach { CardAccounting.requireComplete(model.active.value!!.state, it) }
        ui.runOnIdle { model.undo() }; idleWork()
        assertEquals(before.virtualBot, model.active.value!!.state.virtualBot)
        assertEquals(before.botPrivateHand, model.active.value!!.state.botPrivateHand)
        ui.runOnIdle { model.openSession(initial.state.id) }; idleWork()
        val resumed = model.active.value!!.state
        assertEquals(knowledge.digest, resumed.effectKnowledge!!.digest)
        PlayerId.entries.forEach { CardAccounting.requireComplete(resumed, it) }
        VirtualBot.validate(resumed)
        assertEquals(before.virtualBot, resumed.virtualBot)
        assertEquals(1, runBlocking { local.sessions.first().size })
    }
    @Test fun virtualBotWaitsForCientePersistsAndUndoPreservesCards() {
        val deck=model.decks.value.single { it.id=="preset-mega-lucario-v1" }
        val knowledge=SessionEffectKnowledge.capture(listOf(deck),model.identities.value)
        val initial=VirtualSessionSetup.create("virtual-device-isolated",deck,deck,Difficulty.INTERMEDIATE,PlayerId.BOT,
            CardId("MEG","76"),emptyList(),VirtualSessionSetup.opening(deck,42,knowledge),VirtualSessionSetup.checklist.indices.toSet(),1,knowledge=knowledge)
            .copy(botVirtual=true,botAutopilot=true)
        val local=LocalTrainerRepository(database.dao())
        runBlocking { local.save(initial) }
        ui.runOnIdle { model.openSession(initial.state.id) }; idleWork()
        ui.waitUntil(30_000) { model.active.value?.botAcknowledgement!=null }
        ui.onNodeWithText("Ciente").performScrollTo().assertIsDisplayed()
        val stopped=model.active.value!!
        repeat(5) { ui.waitForIdle() }
        assertEquals(stopped,model.active.value)
        assertEquals(stopped.botAcknowledgement,runBlocking { local.find(initial.state.id) }!!.botAcknowledgement)
        ui.runOnIdle { model.pauseBotAutopilot(true) }; idleWork()
        tap("Ciente"); idleWork()
        assertNull(model.active.value!!.botAcknowledgement)
        assertEquals(stopped.state,model.active.value!!.state)
        ui.runOnIdle { model.openSession(initial.state.id) }; idleWork()
        ui.runOnIdle { model.undo() }; idleWork()
        assertEquals(initial.state.virtualBot,model.active.value!!.state.virtualBot)
        PlayerId.entries.forEach { CardAccounting.requireComplete(model.active.value!!.state,it) }
    }
    @Test fun humanCounterAllocationUsesOneConfirmationAndOneUndo() {
        val deck=model.decks.value.single { it.id=="preset-mega-lucario-v1" }
        val riolu=CardId("MEG","76")
        val initial=SessionSetup.create("counter-human-device",deck,deck,Difficulty.INTERMEDIATE,PlayerId.HUMAN,
            riolu,riolu,List(3){CardId("SVE","6")},SessionSetup.checklist.indices.toSet(),1,botBench=List(3){riolu})
        val configured=initial.copy(state=initial.state.copy(turn=TurnState(3,PlayerId.HUMAN,drawPending=false),effects=listOf(EffectStep("counters",PlayerId.HUMAN,6))))
        runBlocking { LocalTrainerRepository(database.dao()).save(configured) }
        ui.runOnIdle { model.openSession(configured.state.id) }; idleWork()
        ui.onNodeWithText("Confirmar distribuição").performScrollTo().assertIsNotEnabled()
        repeat(6) { ui.onAllNodesWithText("Aumentar")[0].performScrollTo().performClick() }
        tap("Confirmar distribuição"); idleWork()
        assertNull(model.error.value)
        assertEquals(60,model.active.value!!.state.bot.bench.sumOf { it.damage })
        assertEquals(1,model.active.value!!.undo.size)
        ui.runOnIdle { model.undo() }; idleWork()
        assertEquals(0,model.active.value!!.state.bot.bench.sumOf { it.damage })
        PlayerId.entries.forEach { CardAccounting.requireComplete(model.active.value!!.state,it) }
    }
    @Test fun setupHasModeRowsDeckDropdownsAndFirstPlayerRowInEveryMode() {
        tap("Nova partida")
        for(mode in TrainingMode.entries) {
            ui.onNodeWithTag("setup-mode-${mode.name}").performScrollTo().performClick();ui.waitForIdle()
            val modes=TrainingMode.entries.map{ui.onNodeWithTag("setup-mode-${it.name}").fetchSemanticsNode().boundsInRoot}
            assertTrue(modes.zipWithNext().all{(a,b)->a.right<=b.left && a.top==b.top})
            for(tag in listOf("setup-deck-human","setup-deck-bot")) {
                ui.onNodeWithTag(tag).performScrollTo().performClick()
                ui.onNodeWithTag("$tag-option:preset-dragapult-dudunsparce-v1").performScrollTo().performClick()
            }
            ui.waitForIdle()
            assertEquals("preset-dragapult-dudunsparce-v1",model.setup.value.humanDeckId)
            assertEquals("preset-dragapult-dudunsparce-v1",model.setup.value.botDeckId)
            ui.onNodeWithTag("setup-first-BOT").performScrollTo().performClick();ui.waitForIdle()
            val human=ui.onNodeWithTag("setup-first-HUMAN").fetchSemanticsNode().boundsInRoot
            val bot=ui.onNodeWithTag("setup-first-BOT").fetchSemanticsNode().boundsInRoot
            assertTrue(human.right<=bot.left && human.top==bot.top)
            assertEquals(PlayerId.BOT,model.setup.value.first)
        }
    }
    @Test fun preparedVirtualDeckRemainsLockedInDropdown() {
        tap("Nova partida")
        ui.runOnIdle{model.selectTrainingMode(TrainingMode.VIRTUAL);model.updateSetup(model.setup.value.copy(humanDeckId="preset-dragapult-dudunsparce-v1",botDeckId="preset-dragapult-dudunsparce-v1"));model.prepareVirtualBot()}
        idleWork();assertNotNull(model.setup.value.virtualOpening)
        ui.onNodeWithTag("setup-deck-bot").performScrollTo().assertIsNotEnabled()
        ui.onNodeWithTag("setup-deck-human").assertIsEnabled()
    }
    @Test fun virtualMatchCoinIsBesideDiceAndPersistsWithoutMovingCards() {
        val deck=model.decks.value.single{it.id=="preset-dragapult-dudunsparce-v1"}
        val initial=VirtualSessionSetup.create("coin-0205-isolated",deck,deck,Difficulty.INTERMEDIATE,
            PlayerId.HUMAN,CardId("TWM","128"),emptyList(),VirtualSessionSetup.opening(deck,42),VirtualSessionSetup.checklist.indices.toSet(),1)
            .copy(botVirtual=true,botAutopilot=false)
        runBlocking{LocalTrainerRepository(database.dao()).save(initial)}
        ui.runOnIdle{model.openSession(initial.state.id)};idleWork()
        val before=model.active.value!!
        ui.onNodeWithTag("match-coin").performScrollTo().performClick();idleWork()
        val after=model.active.value!!
        assertTrue(after.state.events.last().description.matches(Regex("Moeda virtual: (Cara|Coroa)\\..*")))
        assertEquals(before.state.human,after.state.human);assertEquals(before.state.bot,after.state.bot)
        assertEquals(before.state.virtualBot,after.state.virtualBot);assertEquals(before.state.botPrivateHand,after.state.botPrivateHand)
        val a=ui.onNodeWithTag("match-dice").fetchSemanticsNode().boundsInRoot
        val b=ui.onNodeWithTag("match-coin").fetchSemanticsNode().boundsInRoot
        assertTrue(a.right<=b.left && a.top==b.top)
        ui.runOnIdle{model.openSession(initial.state.id)};idleWork()
        assertTrue(model.active.value!!.state.events.last().description.startsWith("Moeda virtual:"))
        ui.runOnIdle{model.undo()};idleWork()
        assertEquals(before.state.virtualBot,model.active.value!!.state.virtualBot)
    }

    @Test fun humanItemAppearsInAutonomousAndVirtualModesAfterConfirmedPlay() {
        val deck=model.decks.value.single{it.id=="preset-mega-lucario-v1"}
        for(virtual in listOf(false,true)) {
            val initial=VirtualSessionSetup.create("human-item-$virtual-isolated",deck,deck,Difficulty.INTERMEDIATE,
                PlayerId.HUMAN,CardId("MEG","76"),emptyList(),VirtualSessionSetup.opening(deck,42),VirtualSessionSetup.checklist.indices.toSet(),1)
                .let{it.copy(state=it.state.copy(turn=it.state.turn.copy(number=3,drawPending=false)),botVirtual=virtual,botAutopilot=false)}
            runBlocking{LocalTrainerRepository(database.dao()).save(initial)}
            ui.runOnIdle{model.openSession(initial.state.id)};idleWork()
            ui.runOnIdle{model.apply(GameAction.PlayTrainer(CardId("MEG","124")))};idleWork()
            assertTrue(model.active.value!!.state.botDecisionHistory.isEmpty())
            ui.onNodeWithTag("table-item-HUMAN-MEG:124").assertExists()
            ui.runOnIdle{model.openSession(initial.state.id)};idleWork()
            ui.onNodeWithTag("table-item-HUMAN-MEG:124").assertExists()
            ui.runOnIdle{model.undo()};idleWork()
            ui.onNodeWithTag("table-item-HUMAN-MEG:124").assertDoesNotExist()
            assertEquals(initial.state.human,model.active.value!!.state.human)
        }
    }
    @Test fun guidedHumanItemRegistrationKeepsManualCountsAndPersists() {
        start()
        ui.runOnIdle{model.physicalDraw(null)};idleWork()
        val before=model.active.value!!
        val card=before.humanDeck.entries.first { val c=PhysicalCard.from(it.card,model.identities.value);c.category==CardCategory.TRAINER && c.trainerKind=="Item" }.card
        ui.onNodeWithText("Item jogado por você").performScrollTo().assertExists()
        ui.runOnIdle{model.recordPhysicalHumanItem(card.id)};idleWork()
        val after=model.active.value!!
        assertEquals(before.state.human,after.state.human);assertEquals(before.state.bot,after.state.bot)
        assertEquals(card.id,after.state.publicItemPlays.single().cardId)
        ui.onNodeWithTag("table-item-HUMAN-${catalogKey(card.id)}").assertExists()
        ui.runOnIdle{model.openSession(before.state.id)};idleWork()
        assertEquals(after.state.publicItemPlays,model.active.value!!.state.publicItemPlays)
        ui.runOnIdle{model.undo()};idleWork()
        assertTrue(model.active.value!!.state.publicItemPlays.isEmpty())
    }

}
