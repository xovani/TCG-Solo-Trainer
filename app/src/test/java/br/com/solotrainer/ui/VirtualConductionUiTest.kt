package br.com.solotrainer.ui

import android.content.Context
import android.content.ContextWrapper
import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModel
import androidx.room.Room
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class VirtualConductionUiTest {
    @get:Rule val ui=createComposeRule()
    private lateinit var db:TrainerDatabase
    private lateinit var local:LocalTrainerRepository
    private lateinit var model:TrainerViewModel
    private val store=ViewModelStore()
    @Before fun setup() {
        val context=RuntimeEnvironment.getApplication() as Context
        db=Room.inMemoryDatabaseBuilder(context,TrainerDatabase::class.java).allowMainThreadQueries().build()
        runBlocking{DeckLibraryInstaller.install(context,db)}
        local=LocalTrainerRepository(db.dao())
        ui.runOnIdle{
            val isolated=object:ContextWrapper(context){
                private val folder=File(context.cacheDir,"virtual-test-${UUID.randomUUID()}").also{it.mkdirs()}
                override fun getApplicationContext():Context=this
                override fun getFilesDir():File=folder
            }
            model=ViewModelProvider(store,object:ViewModelProvider.Factory{
                override fun <T:ViewModel> create(modelClass:Class<T>):T {
                    @Suppress("UNCHECKED_CAST")
                    return TrainerViewModel(PreferencesRepository(isolated),local,
                        CardCatalogRepository(RoomCatalogStore(db.catalogDao()),CatalogRemote{error("Offline fixture")}),
                        knowledge=KnowledgeRepository(db)) as T
                }
            })[TrainerViewModel::class.java]
        }
        ui.setContent{SoloTrainerApp(model)}
        val expected=DeckLibrary.load{context.assets.open(it).bufferedReader().use{it.readText()}}
        await{model.decks.value.size==expected.decks.size && model.identities.value.size==expected.references.size}
    }
    @After fun close(){ui.runOnIdle{store.clear()};db.close();CardCatalog.installAutomatic(emptyList())}
    private fun await(condition:()->Boolean){ui.waitUntil(30_000){shadowOf(Looper.getMainLooper()).idle();condition()};ui.waitForIdle()}
    private fun work(block:()->Unit){ui.runOnIdle(block);await{!model.busy.value};assertNull(model.error.value)}
    @Test fun `portable session import preserves snapshots and repeated import is idempotent`() {
        val deck=model.decks.value.single { it.id=="preset-mega-lucario-v1" }
        val knowledge=SessionEffectKnowledge.capture(listOf(deck),model.identities.value)
        val initial=VirtualSessionSetup.create("portable-android-isolated",deck,deck,Difficulty.INTERMEDIATE,
            PlayerId.HUMAN,CardId("MEG","76"),emptyList(),VirtualSessionSetup.opening(deck,73,knowledge),
            VirtualSessionSetup.checklist.indices.toSet(),1L,knowledge=knowledge)
        val transferred=SessionTransfer.decode(SessionTransfer.encode(initial))
        work { model.importPortableSession(transferred) }
        assertEquals(initial,runBlocking { local.find(initial.state.id) })
        work { model.importPortableSession(transferred) }
        assertEquals(1,model.sessions.value.count { it.state.id==initial.state.id })
        work { model.openSession(initial.state.id) }
        assertEquals(initial.state,model.active.value!!.state)
        work { model.apply(GameAction.RecordDraw(null)) }
        assertEquals(initial.state.human.handCount+1,model.active.value!!.state.human.handCount)
        work { model.undo() }
        assertEquals(initial.state.human,model.active.value!!.state.human)
    }

    @Test fun `portable session conflict never replaces local saved game`() {
        val deck=model.decks.value.single { it.id=="preset-mega-lucario-v1" }
        val initial=VirtualSessionSetup.create("portable-conflict-isolated",deck,deck,Difficulty.INTERMEDIATE,
            PlayerId.HUMAN,CardId("MEG","76"),emptyList(),VirtualSessionSetup.opening(deck,74),
            VirtualSessionSetup.checklist.indices.toSet(),1L)
        work { model.importPortableSession(initial) }
        ui.runOnIdle { model.importPortableSession(initial.copy(updatedAt=2L)) }
        await { !model.busy.value }
        assertNotNull(model.error.value)
        assertEquals(initial,runBlocking { local.find(initial.state.id) })
    }

    @Test fun `table stays primary and actions open as a sheet from fixed footer`() {
        val deck = model.decks.value.single { it.id == "preset-mega-lucario-v1" }
        val initial = VirtualSessionSetup.create("workspace-human-isolated", deck, deck, Difficulty.INTERMEDIATE,
            PlayerId.HUMAN, CardId("MEG","76"), emptyList(),
            VirtualSessionSetup.opening(deck, 71), VirtualSessionSetup.checklist.indices.toSet(), 1)
            .copy(botVirtual = true, botAutopilot = false)
        runBlocking { local.save(initial) }
        work { model.openSession(initial.state.id) }
        ui.onNodeWithTag("match-workspace").assertExists()
        ui.onNodeWithTag("pinned-end-turn").assertExists()
        ui.onNodeWithText("Estádio", substring = true).assertExists()
        ui.onNodeWithTag("pinned-actions").assertIsDisplayed().performClick()
        ui.onNodeWithText("Minha jogada").assertIsDisplayed()
        ui.onNodeWithTag("modern-actions-title").assertExists()
        ui.onNodeWithTag("fixed-action-columns").assertExists()
        ui.onNodeWithTag("choice-open").assertDoesNotExist()
        assertEquals(initial.state, model.active.value!!.state)
    }

    @Test fun `action categories remain visible while right legal actions list scrolls independently`() {
        val deck = model.decks.value.single { it.id == "preset-mega-lucario-v1" }
        val original = VirtualSessionSetup.create("workspace-category-isolated", deck, deck, Difficulty.INTERMEDIATE,
            PlayerId.HUMAN, CardId("MEG", "76"), emptyList(),
            VirtualSessionSetup.opening(deck, 84), VirtualSessionSetup.checklist.indices.toSet(), 1)
        val ready = original.copy(
            state = original.state.copy(turn = original.state.turn.copy(number = 3, drawPending = false)),
            botVirtual = true, botAutopilot = false
        )
        runBlocking { local.save(ready) }
        work { model.openSession(ready.state.id) }
        ui.onNodeWithTag("pinned-actions").performClick()
        ui.onNodeWithTag("fixed-action-columns").assertExists()
        ui.onNodeWithTag("fixed-action-categories").assertExists()
        ui.onNodeWithTag("action-right-scroll").assertExists()
        ui.onNodeWithTag("direct-group-Todas").assertExists()
        // Regression: opening the legacy control panel inside the sheet must not
        // measure a second infinite-height scrolling list (real tablet crash).
        ui.onNodeWithTag("other-game-controls").performClick()
        ui.onNodeWithText("Ações e resoluções").assertExists()
        ui.onNodeWithTag("return-to-board").assertExists()
        ui.onNodeWithTag("back-fast-actions").performClick()
        ui.onNodeWithTag("fixed-action-columns").assertExists()
        assertEquals(ready.state, model.active.value!!.state)
    }

    @Test fun `meowth on play ability uses fixed modern categories and not legacy dropdown`() {
        val deck = model.decks.value.single { it.id == "preset-basic-box-v1" }
        val initial = VirtualSessionSetup.create("meowth-on-play-modern", deck, deck,
            Difficulty.INTERMEDIATE, PlayerId.HUMAN, CardId("MEG", "104"),
            emptyList(), VirtualSessionSetup.opening(deck, 117),
            VirtualSessionSetup.checklist.indices.toSet(), 1)
            .let { it.copy(
                state = it.state.copy(turn = it.state.turn.copy(number = 3, drawPending = false)),
                botVirtual = true, botAutopilot = false
            ) }
        runBlocking { local.save(initial) }
        work { model.openSession(initial.state.id) }
        work { model.apply(GameAction.ReportPlayBasic(CardId("POR", "62"))) }
        assertEquals("training-last-ditch", model.active.value!!.state.effects.first().kind)
        ui.onNodeWithTag("pinned-actions").performClick()
        ui.onNodeWithTag("modern-actions-title").assertExists()
        ui.onNodeWithTag("direct-group-Habilidade").assertExists().performClick()
        ui.onNodeWithTag("fixed-action-categories").assertExists()
        ui.onNodeWithTag("action-right-scroll").assertExists()
        ui.onNodeWithTag("choice-open").assertDoesNotExist()
        val titleBounds = ui.onNodeWithTag("modern-actions-title").getUnclippedBoundsInRoot()
        val filtersBounds = ui.onNodeWithTag("fixed-action-categories").getUnclippedBoundsInRoot()
        assertTrue("Título não pode ficar sob as categorias", titleBounds.bottom <= filtersBounds.top)
        assertEquals("training-last-ditch", model.active.value!!.state.effects.first().kind)
    }

    @Test fun `ending human turn returns to board automatically without closing after other actions`() {
        val deck = model.decks.value.single { it.id == "preset-mega-lucario-v1" }
        val initial = VirtualSessionSetup.create("turn-end-close-only", deck, deck,
            Difficulty.INTERMEDIATE, PlayerId.HUMAN, CardId("MEG", "76"),
            emptyList(), VirtualSessionSetup.opening(deck, 121),
            VirtualSessionSetup.checklist.indices.toSet(), 1)
            .let { it.copy(state = it.state.copy(
                turn = it.state.turn.copy(number = 3, drawPending = false)),
                botVirtual = true, botAutopilot = false) }
        runBlocking { local.save(initial) }
        work { model.openSession(initial.state.id) }
        ui.onNodeWithTag("pinned-actions").performClick()
        ui.onNodeWithTag("fixed-action-columns").assertExists()
        // A free, non-turn-ending operation must not dismiss the modal.
        work { model.rollD6() }
        ui.onNodeWithTag("fixed-action-columns").assertExists()
        ui.onNodeWithTag("sheet-end-turn").assertIsDisplayed().performClick()
        await { !model.busy.value }
        ui.onNodeWithTag("fixed-action-columns").assertDoesNotExist()
        ui.onNodeWithTag("match-workspace").assertExists()
    }

    @Test fun `virtual bot executes once waits for Ciente persists pause and undo`() {
        val deck=model.decks.value.single{it.id=="preset-mega-lucario-v1"}
        val knowledge=SessionEffectKnowledge.capture(listOf(deck),model.identities.value)
        val initial=VirtualSessionSetup.create("virtual-ui-isolated",deck,deck,Difficulty.INTERMEDIATE,PlayerId.BOT,
            CardId("MEG","76"),emptyList(),VirtualSessionSetup.opening(deck,42,knowledge),VirtualSessionSetup.checklist.indices.toSet(),1,knowledge=knowledge)
            .copy(botVirtual=true,botAutopilot=true,botStepByStep=true)
        runBlocking{local.save(initial)}
        work{model.openSession(initial.state.id)}
        await{model.active.value?.botAcknowledgement!=null}
        ui.onNodeWithTag("pinned-ciente").assertIsDisplayed()
        ui.onNodeWithText("Ver resumo").assertIsDisplayed()
        ui.onNodeWithTag("open-bot-summary").performClick()
        ui.onNodeWithText("Resumo completo do turno do BOT").assertIsDisplayed()
        ui.onNodeWithTag("bot-summary-full").assertExists()
        ui.onNodeWithText("Voltar à mesa").performClick()
        ui.onNodeWithTag("pinned-ciente").assertIsDisplayed()
        val stopped=model.active.value!!
        repeat(5){shadowOf(Looper.getMainLooper()).idle();ui.waitForIdle()}
        assertEquals(stopped,model.active.value)
        assertEquals(stopped.botAcknowledgement,runBlocking{local.find(initial.state.id)}!!.botAcknowledgement)
        work{model.pauseBotAutopilot(true)}
        work{model.rollD6()}
        assertEquals(stopped.botAcknowledgement,model.active.value!!.botAcknowledgement)
        val audited=model.active.value!!.state
        ui.onNodeWithTag("pinned-ciente").performClick();await{model.active.value?.botAcknowledgement==null && !model.busy.value}
        assertEquals(audited,model.active.value!!.state)
        assertTrue(model.active.value!!.botAutopilotPaused)
        work{model.openSession(initial.state.id)}
        work{model.undo()}
        work{model.undo()}
        assertEquals(initial.state.virtualBot,model.active.value!!.state.virtualBot)
        PlayerId.entries.forEach{CardAccounting.requireComplete(model.active.value!!.state,it)}
    }
    @Test fun `bot counter distribution is grouped restored and undone as one action`() {
        val deck=model.decks.value.single{it.id=="preset-mega-lucario-v1"}
        val riolu=CardId("MEG","76")
        val initial=SessionSetup.create("counter-ui-isolated",deck,deck,Difficulty.INTERMEDIATE,PlayerId.BOT,
            riolu,riolu,List(6){CardId("SVE","6")},SessionSetup.checklist.indices.toSet(),1,humanBench=List(3){riolu})
        val configured=initial.copy(state=initial.state.copy(turn=TurnState(3,PlayerId.BOT,drawPending=false),effects=listOf(EffectStep("counters",PlayerId.BOT,6))))
        runBlocking{local.save(configured)}
        work{model.openSession(configured.state.id)}
        work{model.requestDecision()}
        assertEquals(6,model.decision.value!!.counterAllocation.values.sum())
        val originalInstruction=model.decision.value!!.action.instruction
        work{model.openSession(configured.state.id)}
        assertEquals(originalInstruction,model.decision.value!!.action.instruction)
        work{model.confirmDecision()}
        assertEquals(60,model.active.value!!.state.human.bench.sumOf{it.damage})
        assertEquals(1,model.active.value!!.undo.size)
        work{model.undo()}
        assertEquals(0,model.active.value!!.state.human.bench.sumOf{it.damage})
        PlayerId.entries.forEach{CardAccounting.requireComplete(model.active.value!!.state,it)}
    }
    @Test fun `free coin persists in autonomous match without moving cards or dismissing Ciente`() {
        val deck=model.decks.value.single{it.id=="preset-mega-lucario-v1"}
        val initial=VirtualSessionSetup.create("coin-autonomous-isolated",deck,deck,Difficulty.INTERMEDIATE,PlayerId.HUMAN,
            CardId("MEG","76"),emptyList(),VirtualSessionSetup.opening(deck,42),VirtualSessionSetup.checklist.indices.toSet(),1)
            .copy(botVirtual=true,botAcknowledgement="Conferir a jogada")
        runBlocking{local.save(initial)};work{model.openSession(initial.state.id)}
        val before=model.active.value!!;work{model.flipCoin()}
        val after=model.active.value!!
        assertTrue(after.state.events.last().description.matches(Regex("Moeda virtual: (Cara|Coroa)\\..*")))
        assertEquals(before.state.human,after.state.human);assertEquals(before.state.bot,after.state.bot)
        assertEquals(before.state.botPrivateHand,after.state.botPrivateHand);assertEquals(before.state.virtualBot,after.state.virtualBot)
        assertEquals(before.state.effects,after.state.effects);assertEquals(before.state.turn,after.state.turn)
        assertEquals(before.botAcknowledgement,after.botAcknowledgement)
        assertEquals(after.state.events,runBlocking{local.find(before.state.id)}!!.state.events)
        work{model.undo()};assertEquals(before.state.virtualBot,model.active.value!!.state.virtualBot)
    }

    @Test fun `human Item becomes a visible field card through real ViewModel action and undo`() {
        val deck=model.decks.value.single{it.id=="preset-mega-lucario-v1"}
        val initial=VirtualSessionSetup.create("human-item-ui-isolated",deck,deck,Difficulty.INTERMEDIATE,PlayerId.HUMAN,
            CardId("MEG","76"),emptyList(),VirtualSessionSetup.opening(deck,42),VirtualSessionSetup.checklist.indices.toSet(),1)
            .let{it.copy(state=it.state.copy(turn=it.state.turn.copy(number=3,drawPending=false)),botAutopilot=false)}
        runBlocking{local.save(initial)};work{model.openSession(initial.state.id)}
        work{model.apply(GameAction.PlayTrainer(CardId("MEG","124")))}
        val played=model.active.value!!
        assertTrue(played.state.botDecisionHistory.isEmpty())
        assertEquals(CardId("MEG","124"),played.state.publicItemPlays.single().cardId)
        ui.onNodeWithTag("table-item-HUMAN-MEG:124").assertExists()
        work{model.openSession(initial.state.id)}
        ui.onNodeWithTag("table-item-HUMAN-MEG:124").assertExists()
        work{model.undo()}
        ui.onNodeWithTag("table-item-HUMAN-MEG:124").assertDoesNotExist()
        assertEquals(initial.state.human,model.active.value!!.state.human)
    }

}
