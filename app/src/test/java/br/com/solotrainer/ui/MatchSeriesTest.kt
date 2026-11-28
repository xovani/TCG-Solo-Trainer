package br.com.solotrainer.ui
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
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
@Config(sdk=[28],qualifiers="w1000dp-h700dp-land")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class MatchSeriesTest {
 @get:Rule val compose=createComposeRule()
 private fun fixture(id:String="series-game"):TrainingSession {
  val basic=CardId("JTG","97");val energy=CardId("MEE","15")
  val entries=listOf(DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(energy)!!,56));val deck=Deck("series-deck","Série isolada",entries)
  val h=PlayerBoard(PokemonInPlay("human",basic,0),knownDeckCount=47,handCount=6)
  val b=PlayerBoard(PokemonInPlay("bot",basic,0),knownDeckCount=47,handCount=6)
  return TrainingSession(GameState(id,h,b,List(6){energy},TurnState(1,PlayerId.HUMAN,drawPending=false),ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,humanDeckEntries=entries,botDeckEntries=entries),deck,deck,Difficulty.INTERMEDIATE,1,1,botVirtual=true)
 }
 @Test fun mainTimeOvertimePrizesScoringUndoAndLegacyAreConsistent() {
  val legacy=fixture();assertEquals(legacy,MatchSeriesRules.reconcile(legacy,1))
  for(format in MatchFormat.entries){
   var s=MatchSeriesRules.configure(fixture(),format)
   assertEquals(format.minutes*60_000L,s.matchClock!!.limitMillis)
   val runtime=MatchClockRuntime{0L}
   s=runtime.checkpoint(s,s.copy(state=s.state.copy(turn=TurnState(2,PlayerId.BOT,drawPending=false))))
   assertEquals(format.minutes*60_000L,s.matchClock!!.limitMillis)
   s=s.copy(matchClock=s.matchClock!!.copy(completedMillis=format.minutes*60_000L))
   if(format==MatchFormat.MD1) {
    val tie=MatchSeriesRules.reconcile(s,2);assertNotNull(tie.state.result);assertNull(tie.state.result!!.winner)
    assertNull(tie.matchSeries!!.overtimeStartMillis);assertNull(MatchSeriesRules.extraTurn(tie))
    val ahead=s.copy(state=s.state.copy(human=s.state.human.copy(prizesRemaining=2),bot=s.state.bot.copy(prizesRemaining=4)))
    val ended=MatchSeriesRules.reconcile(ahead,3);assertEquals(PlayerId.HUMAN,ended.state.result!!.winner)
    assertTrue(ended.matchSeries!!.complete);assertEquals(1,ended.matchSeries!!.humanWins)
    assertEquals(ended,MatchSeriesRules.reconcile(ended,4));MatchSeriesRules.validate(ended)
    continue
   }
   s=MatchSeriesRules.reconcile(s,2)
   assertNull(s.state.result);assertEquals(0,MatchSeriesRules.extraTurn(s))
   assertTrue(MatchSeriesRules.clockLabel(s,s.matchClock!!).contains("10:00"))
   for(turn in 3..5){s=MatchSeriesRules.reconcile(s.copy(state=s.state.copy(turn=TurnState(turn,if(turn%2==0)PlayerId.BOT else PlayerId.HUMAN,drawPending=false))),turn.toLong());assertNull(s.state.result)}
   // Current turn0 and three following turns have now ended: turn6 triggers comparison.
   s=s.copy(state=s.state.copy(turn=TurnState(6,PlayerId.BOT),human=s.state.human.copy(prizesRemaining=2),bot=s.state.bot.copy(prizesRemaining=4)))
   s=MatchSeriesRules.reconcile(s,6);assertEquals(PlayerId.HUMAN,s.state.result!!.winner)
   assertEquals(1,s.matchSeries!!.humanWins);assertTrue(s.matchSeries!!.complete)
   assertEquals(s,MatchSeriesRules.reconcile(s,7)) // No duplicate score or timeout event.
   var cap=MatchSeriesRules.configure(fixture("cap"),format)
   cap=cap.copy(matchClock=cap.matchClock!!.copy(completedMillis=(format.minutes+10)*60_000L))
   cap=MatchSeriesRules.reconcile(cap,9);assertNotNull(cap.state.result);assertNull(cap.state.result!!.winner)
   assertEquals(0,cap.matchSeries!!.humanWins)
  }
  var first=MatchSeriesRules.configure(fixture("one"),MatchFormat.MD3)
  first=MatchSeriesRules.reconcile(first.copy(state=first.state.copy(result=GameResult(PlayerId.HUMAN,"Teste"))),10)
  assertTrue(MatchSeriesRules.canContinue(first));assertEquals("JOGADOR 1 X 0 BOT",first.matchSeries!!.score)
  val undo=MatchSeriesRules.reconcile(first.copy(state=first.state.copy(result=null)),11)
  assertEquals(0,undo.matchSeries!!.humanWins)
  val second=MatchSeriesRules.next(first,fixture("two"));assertEquals(2,second.matchSeries!!.gameNumber)
  val finish=MatchSeriesRules.reconcile(second.copy(state=second.state.copy(result=GameResult(PlayerId.HUMAN,"Teste"))),12)
  assertEquals("JOGADOR 2 X 0 BOT",finish.matchSeries!!.score);assertFalse(MatchSeriesRules.canContinue(finish))
  assertEquals(finish,Json{ignoreUnknownKeys=true}.decodeFromString<TrainingSession>(Json.encodeToString(finish)))
  MatchSeriesRules.validate(finish)
 }
 @Test fun roomContinuationIsAtomicPersistentIdempotentAndFormatControlsWork()=runBlocking {
  val context=RuntimeEnvironment.getApplication() as android.content.Context;val name="series-${java.util.UUID.randomUUID()}.db"
  var db=Room.databaseBuilder(context,TrainerDatabase::class.java,name).allowMainThreadQueries().build()
  try {
   var repo=LocalTrainerRepository(db.dao())
   var source=MatchSeriesRules.configure(fixture("first"),MatchFormat.MD3)
   source=MatchSeriesRules.reconcile(source.copy(state=source.state.copy(result=GameResult(PlayerId.HUMAN,"Teste"))),1)
   source=source.copy(matchClock=source.matchClock!!.copy(completedMillis=120_000))
   repo.save(source);val original=db.dao().session(source.state.id)!!.payload
   db.openHelper.writableDatabase.execSQL("CREATE TRIGGER reject_series BEFORE INSERT ON sessions WHEN NEW.id='second' BEGIN SELECT RAISE(ABORT,'rollback isolado'); END")
   try{repo.saveSeriesNext(source.state.id,fixture("second"));fail("Esperava rollback")}catch(expected:android.database.sqlite.SQLiteException){}
   assertEquals(original,db.dao().session(source.state.id)!!.payload);assertNull(repo.find("second"))
   db.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_series")
   val next=repo.saveSeriesNext(source.state.id,fixture("second"))
   assertEquals(120_000,next.matchClock!!.elapsedMillis);assertEquals("second",repo.find("first")!!.matchSeries!!.nextSessionId)
   try{repo.saveSeriesNext(source.state.id,fixture("duplicate"));fail("Série duplicada")}catch(expected:IllegalArgumentException){}
   assertNull(repo.find("duplicate"))
   db.close();db=Room.databaseBuilder(context,TrainerDatabase::class.java,name).allowMainThreadQueries().build();repo=LocalTrainerRepository(db.dao())
   assertEquals(next,repo.find("second"));PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(next.state,it).total)}
   var selected by mutableStateOf(MatchFormat.MD1)
   compose.setContent{TrainerTheme{Column{SetupFormatOptions(selected,true){selected=it};MatchClockDisplay(next){next.matchClock!!}}}}
   compose.onNodeWithTag("setup-format-MD3").performClick();assertEquals(MatchFormat.MD3,selected)
   compose.onNodeWithText("JOGADOR 1 X 0 BOT").assertExists()
   assertEquals(3,db.openHelper.readableDatabase.version)
  }finally{db.close()}
 }
}
