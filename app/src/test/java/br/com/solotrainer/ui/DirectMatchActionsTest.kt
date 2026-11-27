package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.solotrainer.domain.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],qualifiers="w360dp-h740dp-port")
class DirectMatchActionsTest {
    @get:Rule val ui=createComposeRule()
    private val basic=CardId("JTG","97")
    private val dark=CardId("MEE","15")
    private val tool=CardId("ASC","181")
    private val engine=SelectedRulesEngine({1L},{java.util.UUID.randomUUID().toString()})
    private var session by mutableStateOf(fixture())
    private var busy by mutableStateOf(false)
    private var submitted=0
    private var lastAction:GameAction?=null
    private fun fixture(bench:Boolean=false):TrainingSession {
        val entries=listOf(DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(tool)!!,2),DeckEntry(CardCatalog.find(dark)!!,54))
        val deck=Deck("direct","Teste isolado",entries)
        val state=GameState("direct-actions",PlayerBoard(PokemonInPlay("active",basic,0),
            if(bench)listOf(PokemonInPlay("bench",basic,0)) else emptyList(),knownDeckCount=if(bench)46 else 47,handCount=6),
            PlayerBoard(PokemonInPlay("opponent",basic,0),knownDeckCount=47),List(6){dark},TurnState(3,PlayerId.HUMAN,drawPending=false),
            ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,humanDeckEntries=entries,botDeckEntries=entries)
        return TrainingSession(state,deck,deck,Difficulty.INTERMEDIATE,1,1)
    }
    private fun legal()=(engine.legalActions(session.state,PlayerId.HUMAN)+engine.reportedHumanActions(session.state)).distinctBy{it.id}
    private fun show(filter:(LegalAction)->Boolean) {
        ui.setContent{TrainerTheme{
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)){DirectMatchActions(session.state,legal().filter(filter),busy,null,{}) { choice->
                    val current=legal().single{it.id==choice.id}
                    val result=ConfirmedActionExecution.apply(engine,session.state,current.action) as ApplyResult.Applied
                    submitted++;lastAction=current.action
                    session=SessionSetup.commit(session,result.state,2)
                }}
                Button(onClick={session=SessionSetup.undo(session,3)},enabled=session.undo.isNotEmpty(),modifier=Modifier.testTag("test-undo")){Text("Desfazer")}
            }
        }}
    }
    @Test fun oneTapExecutesEnergyAndUndoRestoresSixtyCardsWithoutConfirmation() {
        val before=session.state
        val selected=legal().single{it.action==GameAction.ReportEnergy("active",dark)}
        show{it.id==selected.id}
        ui.onNodeWithTag("direct-action-"+selected.id).performScrollTo().performClick()
        ui.onNodeWithTag("action-confirm").assertDoesNotExist()
        ui.onNodeWithText("Confirmar jogada").assertDoesNotExist()
        ui.runOnIdle{
            assertEquals(1,submitted);assertEquals(selected.action,lastAction)
            assertEquals(dark,session.state.human.active!!.energies.single().cardId)
            assertEquals(60,CardAccounting.count(session.state,PlayerId.HUMAN).total)
        }
        ui.onNodeWithTag("test-undo").performClick()
        ui.runOnIdle{assertEquals(before,session.state.copy(events=before.events));assertEquals(60,CardAccounting.count(session.state,PlayerId.HUMAN).total)}
    }
    @Test fun toolActionExecutesOnlyItsChosenPokemonTarget() {
        session=fixture(true)
        val actions=legal().filter{(it.action as? GameAction.PlayTrainer)?.cardId==tool}
        assertEquals(setOf("active","bench"),actions.map{(it.action as GameAction.PlayTrainer).targetId}.toSet())
        val selected=actions.single{(it.action as GameAction.PlayTrainer).targetId=="bench"}
        show{it in actions}
        ui.onNodeWithTag("direct-action-"+selected.id).performScrollTo().performClick()
        ui.onNodeWithTag("action-confirm").assertDoesNotExist()
        ui.runOnIdle{
            assertEquals(1,submitted);assertEquals(selected.action,lastAction)
            assertNull(session.state.human.active!!.tool)
            assertEquals(tool,session.state.human.bench.single().tool)
            assertEquals(60,CardAccounting.count(session.state,PlayerId.HUMAN).total)
        }
    }
    @Test fun busyPreventsExecutionAndOptionalDetailsNeverExecuteTheMove() {
        val selected=legal().single{it.action==GameAction.ReportEnergy("active",dark)}
        busy=true;show{it.id==selected.id}
        ui.onNodeWithTag("direct-action-"+selected.id).assertIsNotEnabled().performClick()
        ui.runOnIdle{assertEquals(0,submitted);busy=false}
        ui.onNodeWithTag("direct-action-details-"+selected.id).performScrollTo().performClick()
        ui.onNodeWithText("Detalhes da ação").assertIsDisplayed()
        ui.onNodeWithTag("action-confirm").assertDoesNotExist()
        ui.runOnIdle{assertEquals(0,submitted);assertTrue(session.state.human.active!!.energies.isEmpty())}
        ui.onNodeWithTag("action-details-close").performClick()
        ui.onNodeWithTag("direct-action-"+selected.id).performClick()
        ui.runOnIdle{assertEquals(1,submitted)}
    }
}
