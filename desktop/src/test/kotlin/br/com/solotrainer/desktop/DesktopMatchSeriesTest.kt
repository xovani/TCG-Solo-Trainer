package br.com.solotrainer.desktop
import br.com.solotrainer.domain.*
import org.junit.Test
import org.junit.Assert.*
import java.nio.file.Files
import java.sql.DriverManager
class DesktopMatchSeriesTest {
 private fun fixture(id:String):TrainingSession {
  val basic=CardId("JTG","97");val energy=CardId("MEE","15")
  val entries=listOf(DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(energy)!!,56));val deck=Deck("series-deck","Série isolada",entries)
  return TrainingSession(GameState(id,PlayerBoard(PokemonInPlay("h",basic,0),knownDeckCount=47,handCount=6),PlayerBoard(PokemonInPlay("b",basic,0),knownDeckCount=47,handCount=6),List(6){energy},TurnState(1,PlayerId.HUMAN,drawPending=false),ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,humanDeckEntries=entries,botDeckEntries=entries),deck,deck,Difficulty.INTERMEDIATE,1,1,botVirtual=true)
 }
 @Test fun desktopSeriesPreservesHistoryClockAndAtomicContinuation() {
  val path=Files.createTempDirectory("desktop-series").resolve("isolated.db")
  DesktopStore(path).use{store->
   val model=DesktopMatch(store)
   val first=model.persist(MatchSeriesRules.configure(fixture("first"),MatchFormat.MD3))
   val won=model.commit(first,first.state.copy(result=GameResult(PlayerId.HUMAN,"Teste")))
   assertEquals("JOGADOR 1 X 0 BOT",won.matchSeries!!.score)
   DriverManager.getConnection("jdbc:sqlite:$path").use{db->db.createStatement().use{it.execute("CREATE TRIGGER reject_series BEFORE INSERT ON sessions WHEN NEW.id='second' BEGIN SELECT RAISE(ABORT,'rollback isolado'); END")}}
   try{model.persist(fixture("second"),won);fail("Esperava rollback")}catch(expected:Exception){}
   assertNull(store.sessions().first{it.state.id=="first"}.matchSeries!!.nextSessionId)
   assertFalse(store.sessions().any{it.state.id=="second"})
   DriverManager.getConnection("jdbc:sqlite:$path").use{db->db.createStatement().use{it.execute("DROP TRIGGER reject_series")}}
   val second=model.persist(fixture("second"),won)
   assertEquals(won.matchClock!!.elapsedMillis,second.matchClock!!.elapsedMillis)
   assertEquals("second",store.sessions().first{it.state.id=="first"}.matchSeries!!.nextSessionId)
   val done=model.commit(second,second.state.copy(result=GameResult(PlayerId.BOT,"Teste")))
   val third=model.persist(fixture("third"),done)
   val end=model.commit(third,third.state.copy(result=GameResult(PlayerId.HUMAN,"Teste")))
   assertEquals("JOGADOR 2 X 1 BOT",end.matchSeries!!.score);assertTrue(end.matchSeries!!.complete)
   assertEquals(3,store.sessions().size);PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(end.state,it).total)}
  }
  DesktopStore(path).use{store->val saved=store.sessions().first{it.state.id=="third"};assertEquals("JOGADOR 2 X 1 BOT",saved.matchSeries!!.score)}
 }
}
