package br.com.solotrainer.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],qualifiers="w1200dp-h900dp-land")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class MatchLayoutClockTest {
 @get:Rule val compose=createComposeRule()
 private fun fixture():TrainingSession {
  val basic=CardId("JTG","97");val dark=CardId("MEE","15")
  val entries=listOf(DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(dark)!!,56))
  val deck=Deck("clock-deck","Cronômetro",entries)
  val human=PlayerBoard(PokemonInPlay("ha",basic,0), (1..3).map{PokemonInPlay("hb$it",basic,0)},knownDeckCount=44,handCount=6)
  val bot=PlayerBoard(PokemonInPlay("ba",basic,0), (1..3).map{PokemonInPlay("bb$it",basic,0)},knownDeckCount=44,handCount=6)
  return TrainingSession(GameState("clock-session",human,bot,List(6){dark},TurnState(1,PlayerId.HUMAN,drawPending=false),ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,humanDeckEntries=entries,botDeckEntries=entries),deck,deck,Difficulty.INTERMEDIATE,1,1,botVirtual=true)
 }
 @Test fun sharedClockCountsBothSidesWithoutDoubleChargeAndSurvivesPauseUndoSerialization() {
  var ns=0L;val runtime=MatchClockRuntime{ns};var s=fixture()
  runtime.active(s,true);ns=30_000_000_000
  var next=s.copy(state=s.state.copy(turn=TurnState(2,PlayerId.BOT,startingPlayer=PlayerId.HUMAN,drawPending=false)))
  s=runtime.checkpoint(s,next);assertEquals(30_000,s.matchClock!!.previousTurn!!.millis)
  assertEquals(PlayerId.HUMAN,s.matchClock!!.previousTurn!!.player)
  ns+=2_000_000_000
  next=s.copy(state=s.state.copy(botDecisionHistory=listOf(BotDecisionRecord(2,"basic"))))
  s=runtime.checkpoint(s,next);assertEquals(36_000,s.matchClock!!.elapsedMillis)
  ns+=10_000_000_000
  next=s.copy(state=s.state.copy(botDecisionHistory=s.state.botDecisionHistory+BotDecisionRecord(2,"trainer"),turn=TurnState(3,PlayerId.HUMAN,drawPending=false)))
  s=runtime.checkpoint(s,next);assertEquals(54_000,s.matchClock!!.elapsedMillis)
  assertEquals(24_000,s.matchClock!!.previousTurn!!.millis);assertTrue(s.matchClock!!.previousTurn!!.simulated)
  assertEquals("Anterior: BOT 0:24 (estimado)",MatchClockRuntime.previousLabel(s.matchClock!!))
  runtime.active(s,false);ns+=600_000_000_000;assertEquals(54_000,runtime.preview(s).elapsedMillis)
  runtime.active(s,true);ns+=5_000_000_000;s=runtime.checkpoint(s,s)
  assertEquals(59_000,s.matchClock!!.elapsedMillis)
  val undo=s.copy(state=s.state.copy(turn=TurnState(2,PlayerId.BOT,drawPending=false)))
  s=runtime.checkpoint(s,undo);assertEquals(59_000,s.matchClock!!.elapsedMillis)
  val json=Json{ignoreUnknownKeys=true};assertEquals(s,json.decodeFromString<TrainingSession>(json.encodeToString(s)))
  assertTrue(s.matchClock!!.valid());assertFalse(s.matchClock!!.copy(completedMillis=Long.MAX_VALUE).valid())
  assertEquals(0,s.matchClock!!.copy(completedMillis=3_100_000).remainingMillis)
  val physical=fixture().copy(botVirtual=false);val pr=MatchClockRuntime{0L};pr.active(physical,true)
  val after=physical.copy(state=physical.state.copy(botDecisionHistory=listOf(BotDecisionRecord(1,"trainer"))))
  assertEquals(0,pr.checkpoint(physical,after).matchClock!!.turnSimulatedMillis)
 }
 @Test fun clockPersistsWithLegacyLargeSessionWithoutTouchingCardsOrUndo()=runBlocking {
  val context=RuntimeEnvironment.getApplication() as android.content.Context
  val name="clock-${java.util.UUID.randomUUID()}.db"
  var db=Room.databaseBuilder(context,TrainerDatabase::class.java,name).allowMainThreadQueries().build()
  try {
   val base=fixture();val event=GameEvent("large",1,1,InformationOrigin.USER_REPORTED,"á😀".repeat(450_000))
   val legacy=base.copy(state=base.state.copy(events=listOf(event)),undo=listOf(base.state))
   db.dao().putSession(SessionRecord(legacy.state.id,Json.encodeToString(legacy),1))
   var repo=LocalTrainerRepository(db.dao());assertNull(repo.find(legacy.state.id)!!.matchClock)
   var ns=0L;val runtime=MatchClockRuntime{ns};runtime.active(legacy,true);ns=12_000_000_000
   val timed=runtime.checkpoint(legacy,legacy);repo.save(timed)
   assertEquals(legacy.state,timed.state);assertEquals(legacy.undo,timed.undo)
   db.close();db=Room.databaseBuilder(context,TrainerDatabase::class.java,name).allowMainThreadQueries().build();repo=LocalTrainerRepository(db.dao())
   assertEquals(timed,repo.find(timed.state.id));assertTrue(repo.sessions.first().contains(timed))
   assertEquals(12_000,repo.find(timed.state.id)!!.matchClock!!.turnRealMillis)
   PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(timed.state,it).total)}
   assertEquals(3,db.openHelper.readableDatabase.version)
  } finally {db.close()}
 }
 @Test fun tabletPhoneAndLargeFontsKeepBoardsOutsideControlsWithClockAndVacancyActions() {
  val base=fixture()
  val tool=CardId("BLK","79");val dark=CardId("MEE","15")
  val s=base.copy(state=base.state.copy(human=base.state.human.copy(
      active=base.state.human.active!!.copy(tool=tool,energies=(1..3).map{AttachedEnergy("h$it",dark)}),knownDeckCount=40),
      bot=base.state.bot.copy(active=base.state.bot.active!!.copy(energies=(1..3).map{AttachedEnergy("b$it",dark)}),knownDeckCount=41)))
  var width by mutableIntStateOf(1100);var height by mutableIntStateOf(700);var smallest by mutableIntStateOf(800);var fonts by mutableFloatStateOf(1f)
  var clicked:Int?=null
  compose.setContent{TrainerTheme{
   val config=Configuration(LocalConfiguration.current).apply{smallestScreenWidthDp=smallest;screenWidthDp=width;screenHeightDp=height}
   CompositionLocalProvider(LocalConfiguration provides config,LocalDensity provides Density(1f,fonts),LocalAndroidBenchLayout provides AndroidBenchLayout.initial(s.state),LocalEmptyHumanBenchTap provides {clicked=it},LocalCardNames provides {"Mewtwo ex da Equipe Rocket"}) {
    Box(Modifier.size(width.dp,height.dp)){
     MatchWorkspaceFrame(header={MatchWorkspaceHeader(it,"Turno 1 · Sua vez",{},clock={Text("50:00",Modifier.testTag("clock-test"))})},
      table={CompactBattleTable(s.state){}},controls={MatchTurnControls(it,false,true,true,{},{},{},{})})
    }
   }
  }}
  fun checkBounds() {
   val viewport=compose.onNodeWithTag("match-table-viewport").fetchSemanticsNode().boundsInRoot
   val controls=compose.onNodeWithTag("match-fixed-controls").fetchSemanticsNode().boundsInRoot
   assertTrue(viewport.bottom<=controls.top+.5f)
   val tag=if(smallest>=600)"bounded-board-" else "phone-board-"
   PlayerId.entries.forEach { p->val bounds=compose.onNodeWithTag(tag+p.name).fetchSemanticsNode().boundsInRoot;assertTrue(bounds.top>=viewport.top-.5f);assertTrue(bounds.bottom<=viewport.bottom+.5f);assertTrue(bounds.height>50)}
   compose.onNodeWithTag("clock-test").assertExists()
   compose.onNodeWithText("Pokémon TCG Solo Trainer").assertIsDisplayed()
   val textResults=mutableListOf<TextLayoutResult>()
   compose.onNodeWithTag("pokemon-name-ha",useUnmergedTree=true).performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(textResults)}
   assertTrue(textResults.isNotEmpty())
   textResults.forEach{result->(0 until result.lineCount).forEach{assertFalse(result.isLineEllipsized(it))}}
   val footers=compose.onAllNodesWithText("Descarte 0 · Zona Perdida 0")
   footers.assertCountEquals(2)
   for(i in 0..1)footers[i].assertIsDisplayed()
  }
  checkBounds()
  compose.onNodeWithTag("side-attachments-ha").assertExists()
  compose.onNodeWithTag("pinned-actions").assertHeightIsAtLeast(52.dp)
  compose.onNodeWithTag("empty-human-bench-4").performClick();assertEquals(3,clicked)
  compose.runOnIdle{width=700;height=360;smallest=400};checkBounds()
  compose.runOnIdle{width=420;height=800;smallest=400;fonts=1.5f};checkBounds()
 }
}
