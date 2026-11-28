package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class DesktopPendingActionsTest {
 private val basic=CardId("JTG","97")
 private val energy=CardId("MEE","15")
 private val boss=CardId("MEG","114")
 private val ultra=CardId("MEG","131")
 private fun fixture(m:DesktopMatch,id:String="pending-windows"):TrainingSession {
  val entries=listOf(DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(boss)!!,2),DeckEntry(CardCatalog.find(ultra)!!,2),DeckEntry(CardCatalog.find(energy)!!,52))
  val deck=Deck("pending-deck","Teste isolado",entries)
  val state=GameState(id,PlayerBoard(PokemonInPlay("human",basic,0),knownDeckCount=47,handCount=6),
   PlayerBoard(PokemonInPlay("bot",basic,0),listOf(PokemonInPlay("bot-bench",basic,0)),knownDeckCount=46,handCount=6),
   List(6){energy},TurnState(3,PlayerId.HUMAN,drawPending=false),ruleset=CardCatalog.REAL_RULESET,
   humanHandCountKnown=true,humanDeckEntries=entries,botDeckEntries=entries)
  return m.persist(TrainingSession(state,deck,deck,Difficulty.INTERMEDIATE,1,1,botAutopilot=false))
 }
 private fun visible(m:DesktopMatch,s:TrainingSession,query:String,group:String="Treinadores")=
  desktopVisibleActions(s.state,(m.actions(s)+m.humanReports(s)).distinctBy{it.id},group,query){actionTitle(s.state,it,m)}
 @Test fun trainerSearchCannotHidePendingGustAndReopenUndoKeepChoices() {
  val path=Files.createTempDirectory("pending-gust-").resolve("isolated.db")
  lateinit var pending:TrainingSession
  DesktopStore(path).use{store->
   val m=DesktopMatch(store,clock={100L});val start=fixture(m)
   val play=m.actions(start).single{(it.action as? GameAction.PlayTrainer)?.cardId==boss}
   pending=m.executeHuman(start,play.id)
   assertEquals("gust",pending.state.effects.first().kind)
   val before=SessionTransfer.encode(pending)
   val choices=visible(m,pending,m.name(boss))
   assertEquals(m.actions(pending).map{it.id}.toSet(),choices.map{it.id}.toSet())
   assertTrue(choices.any{(it.action as? GameAction.ResolveEffect)?.targetId=="bot-bench"})
   assertEquals(before,SessionTransfer.encode(pending))
  }
  DesktopStore(path).use{store->
   val m=DesktopMatch(store,clock={101L});val loaded=store.sessions().single()
   assertEquals(pending,loaded)
   val choice=visible(m,loaded,"texto anterior que não corresponde").single{(it.action as? GameAction.ResolveEffect)?.targetId=="bot-bench"}
   val moved=m.executeHuman(loaded,choice.id)
   assertEquals("bot-bench",moved.state.bot.active!!.instanceId)
   val undo=m.undo(moved)
   assertEquals(pending.state.effects,undo.state.effects)
   assertTrue(visible(m,undo,"nome antigo").any{it.id==choice.id})
   PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(undo.state,it).total)}
  }
 }
 @Test fun drawAndPromotionRemainAvailableWithOldSearchAndCategory() {
  val path=Files.createTempDirectory("pending-draw-promote-").resolve("isolated.db")
  DesktopStore(path).use{store->
   val m=DesktopMatch(store,clock={100L});val start=fixture(m)
   val pending=m.persist(start.copy(state=start.state.copy(effects=listOf(EffectStep("draw",PlayerId.HUMAN)))))
   val draw=visible(m,pending,m.name(ultra)).single{it.action is GameAction.RecordDraw}
   val drawn=m.executeHuman(pending,draw.id)
   assertEquals(7,drawn.state.human.handCount);assertTrue(drawn.state.effects.isEmpty())
   val promotion=m.persist(drawn.copy(state=drawn.state.copy(human=drawn.state.human.copy(active=null,bench=listOf(drawn.state.human.active!!)))))
   val choice=visible(m,promotion,m.name(ultra),"Energias").single{it.action is GameAction.Promote}
   val promoted=m.executeHuman(promotion,choice.id)
   assertEquals("human",promoted.state.human.active!!.instanceId)
   assertFalse(desktopResolutionPending(promoted.state))
   PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(promoted.state,it).total)}
  }
 }
 @Test fun normalSearchAndCategoryStillFilterWithoutExecutingAnything() {
  val path=Files.createTempDirectory("normal-action-search-").resolve("isolated.db")
  DesktopStore(path).use{store->
   val m=DesktopMatch(store,clock={100L});val start=fixture(m)
   assertFalse(desktopResolutionPending(start.state))
   val choices=visible(m,start,m.name(ultra).uppercase())
   assertTrue(choices.isNotEmpty())
   assertTrue(choices.all{(it.action as? GameAction.PlayTrainer)?.cardId==ultra})
   assertTrue(visible(m,start,m.name(ultra),"Energias").isEmpty())
   assertTrue(visible(m,start,"nome que não existe").isEmpty())
   assertEquals(start,store.sessions().single());assertTrue(start.undo.isEmpty())
  }
 }
}
