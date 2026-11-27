package br.com.solotrainer.domain

import br.com.solotrainer.ui.tableTurnItems
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class PublicItemHistoryTest {
    private var serial=0
    private val engine=SelectedRulesEngine({1L},{"item-${serial++}"})
    private val power=CardId("MEG","124")
    private val ultra=CardId("MEG","131")
    private fun state(actor:PlayerId=PlayerId.HUMAN):GameState {
        val entries=CardCatalog.realCards.map{DeckEntry(it,if(it.copyLimit==60)60 else 4)}
        val raw=GameState("public-items",PlayerBoard(PokemonInPlay("human",CardId("MEG","77"),0),handCount=6),
            PlayerBoard(PokemonInPlay("bot",CardId("MEG","77"),0)),listOf(power,power),TurnState(3,actor,drawPending=false),
            humanDeckEntries=entries,botDeckEntries=entries,ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true)
        return PlayerId.entries.fold(raw){s,p->val count=CardAccounting.count(s,p);s.withBoard(p,s.board(p).copy(knownDeckCount=60-count.table-count.hand!!))}
    }
    private fun apply(s:GameState,a:GameAction):GameState {
        val result=engine.apply(s,a);assertTrue("$a: $result",result is ApplyResult.Applied)
        val n=(result as ApplyResult.Applied).state
        PlayerId.entries.forEach{assertEquals(CardAccounting.count(s,it).total,CardAccounting.count(n,it).total)}
        return n
    }
    @Test fun `human confirmed Item appears without bot decision history`() {
        val s=state();val n=apply(s,GameAction.PlayTrainer(power))
        assertEquals(listOf(PublicItemPlay(PlayerId.HUMAN,3,power)),n.publicItemPlays)
        assertTrue(n.botDecisionHistory.isEmpty());assertEquals(1,tableTurnItems(n,PlayerId.HUMAN).single().quantity)
        assertTrue(tableTurnItems(n,PlayerId.BOT).isEmpty());assertTrue(power in n.human.discard)
    }
    @Test fun `bot confirmed Items appear even when engine is called without policy`() {
        var n=state(PlayerId.BOT)
        repeat(2){n=apply(n,GameAction.PlayTrainer(power,handIndex=0))}
        assertTrue(n.botDecisionHistory.isEmpty());assertEquals(2,tableTurnItems(n,PlayerId.BOT).single().quantity)
        assertEquals(2,n.bot.discard.count{it==power});assertTrue(tableTurnItems(n,PlayerId.HUMAN).isEmpty())
    }
    @Test fun `Item remains through Ultra Ball costs and search and ends visually at next turn`() {
        var n=apply(state(),GameAction.PlayTrainer(ultra))
        assertEquals(1,tableTurnItems(n,PlayerId.HUMAN).size)
        repeat(2){n=apply(n,GameAction.ResolveEffect(CardId("MEE","14")))}
        assertEquals(ultra,n.publicItemPlays.single().cardId)
        n=apply(n,GameAction.ResolveEffect(CardId("MEG","76")))
        assertTrue(n.effects.isEmpty());assertEquals(1,tableTurnItems(n,PlayerId.HUMAN).single().quantity)
        n=apply(n,GameAction.EndTurn);assertTrue(tableTurnItems(n,PlayerId.HUMAN).isEmpty())
    }
    @Test fun `rejected Item and Tool and Stadium do not become played Items`() {
        val s=state().copy(itemLocks=mapOf(PlayerId.HUMAN to 3))
        assertTrue(engine.apply(s,GameAction.PlayTrainer(power)) is ApplyResult.Rejected);assertTrue(s.publicItemPlays.isEmpty())
        val tool=apply(state(),GameAction.PlayTrainer(CardId("ASC","181"),targetId="human"))
        assertTrue(tool.publicItemPlays.isEmpty())
        assertTrue(apply(tool,GameAction.PlayTrainer(CardId("MEG","127"))).publicItemPlays.isEmpty())
    }
    @Test fun `snapshot resumes and undo restores public visual record without losing cards`() {
        val s=state();val d=Deck("fixture","fixture",emptyList())
        val session=TrainingSession(s,d,d,Difficulty.INTERMEDIATE,1,1)
        val committed=SessionSetup.commit(session,apply(s,GameAction.PlayTrainer(power)),2)
        val resumed=Json.decodeFromString<TrainingSession>(Json.encodeToString(committed))
        assertEquals(committed.state.publicItemPlays,resumed.state.publicItemPlays)
        val undone=SessionSetup.undo(resumed,3).state;assertTrue(undone.publicItemPlays.isEmpty());assertEquals(s.human,undone.human)
        val legacy=Json.encodeToString(s);assertFalse(legacy.contains("publicItemPlays"));assertTrue(Json.decodeFromString<GameState>(legacy).publicItemPlays.isEmpty())
    }
    @Test fun `presentation record does not enter decision provider or leak human hand`() {
        val s=state();val n=s.copy(publicItemPlays=listOf(PublicItemPlay(PlayerId.HUMAN,3,power)))
        assertEquals(BotViewProjector.project(s),BotViewProjector.project(n))
        assertFalse(Json.encodeToString(BotViewProjector.project(n)).contains("publicItemPlays"))
    }
    @Test fun `physical declaration adds only visual metadata and expires by turn`() {
        val s=state();val card=PhysicalCard.from(CardCatalog.find(power)!!,emptyMap())
        val n=PublicItemHistory.recordPhysical(s,PlayerId.HUMAN,card,3)
        assertEquals(s.human,n.human);assertEquals(s.bot,n.bot);assertEquals(s.botPrivateHand,n.botPrivateHand)
        assertEquals(1,tableTurnItems(n,PlayerId.HUMAN).size)
        assertTrue(tableTurnItems(n.copy(turn=TurnState(4,PlayerId.BOT)),PlayerId.HUMAN).isEmpty())
    }
}
