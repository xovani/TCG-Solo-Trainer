package br.com.solotrainer.ui

import androidx.compose.runtime.*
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
@Config(sdk=[28])
class SetupChoicesUiTest {
    @get:Rule val ui=createComposeRule()
    private fun decks()=DeckLibrary.load{javaClass.getResourceAsStream("/$it")!!.bufferedReader().use{it.readText()}}.decks
    @Test fun `modes are side by side and preserve explicit selection`() {
        val selected=mutableStateOf(TrainingMode.AUTONOMOUS)
        ui.setContent{TrainerTheme{SetupModeOptions(selected.value,true){selected.value=it}}}
        val bounds=TrainingMode.entries.map{ui.onNodeWithTag("setup-mode-${it.name}").fetchSemanticsNode().boundsInRoot}
        assertTrue(bounds.zipWithNext().all{(a,b)->a.right<=b.left && a.top==b.top})
        ui.onNodeWithTag("setup-mode-VIRTUAL").performClick()
        assertEquals(TrainingMode.VIRTUAL,selected.value)
    }
    @Test fun `first player choices share one row`() {
        val selected=mutableStateOf(PlayerId.HUMAN)
        ui.setContent{TrainerTheme{SetupFirstPlayerOptions(selected.value,true){selected.value=it}}}
        val a=ui.onNodeWithTag("setup-first-HUMAN").fetchSemanticsNode().boundsInRoot
        val b=ui.onNodeWithTag("setup-first-BOT").fetchSemanticsNode().boundsInRoot
        assertTrue(a.right<=b.left && a.top==b.top)
        ui.onNodeWithTag("setup-first-BOT").performClick();assertEquals(PlayerId.BOT,selected.value)
    }
    @Test fun `deck dropdown scrolls selects Dragapult once and closes without starting game`() {
        val selected=mutableStateOf<String?>(null);val list=decks()
        ui.setContent{TrainerTheme{SetupDeckDropdown("deck do jogador","setup-deck-human",list,selected.value,true,{true}){selected.value=it.id}}}
        ui.onNodeWithTag("setup-deck-human-option:preset-dragapult-dudunsparce-v1").assertDoesNotExist()
        ui.onNodeWithTag("setup-deck-human").performClick()
        ui.onNodeWithTag("setup-deck-human-option:preset-dragapult-dudunsparce-v1").performScrollTo().performClick()
        assertEquals("preset-dragapult-dudunsparce-v1",selected.value)
        ui.onNodeWithTag("setup-deck-human-option:preset-dragapult-dudunsparce-v1").assertDoesNotExist()
        assertEquals(1,list.count{it.id==selected.value})
    }
    @Test fun `deck busy and incompatible choices remain unavailable`() {
        val enabled=mutableStateOf(false);val list=decks();var selected:String?=null
        ui.setContent{TrainerTheme{SetupDeckDropdown("deck do BOT","setup-deck-bot",list,null,enabled.value,{it.id!="preset-dragapult-dudunsparce-v1"}){selected=it.id}}}
        ui.onNodeWithTag("setup-deck-bot").assertIsNotEnabled()
        ui.runOnIdle{enabled.value=true}
        ui.onNodeWithTag("setup-deck-bot").performClick()
        ui.onNodeWithTag("setup-deck-bot-option:preset-dragapult-dudunsparce-v1").assertIsNotEnabled()
        assertNull(selected)
    }
    @Test fun `coin and dice buttons are side by side and busy blocks both`() {
        val busy=mutableStateOf(false);var dice=0;var coin=0
        val s=GameState("random-ui",PlayerBoard(),PlayerBoard(),emptyList(),TurnState(1,PlayerId.HUMAN))
        ui.setContent{TrainerTheme{MatchRandomControls(s,busy.value,{dice++},{coin++})}}
        val a=ui.onNodeWithTag("match-dice").fetchSemanticsNode().boundsInRoot
        val b=ui.onNodeWithTag("match-coin").fetchSemanticsNode().boundsInRoot
        assertTrue(a.right<=b.left && a.top==b.top)
        ui.onNodeWithTag("match-coin").performClick();assertEquals(1,coin);assertEquals(0,dice)
        ui.onNodeWithTag("match-dice").performClick();assertEquals(1,dice)
        ui.runOnIdle{busy.value=true}
        ui.onNodeWithTag("match-coin").assertIsNotEnabled();ui.onNodeWithTag("match-dice").assertIsNotEnabled()
    }
}
