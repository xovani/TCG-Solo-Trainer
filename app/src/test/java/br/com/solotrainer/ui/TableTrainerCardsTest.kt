package br.com.solotrainer.ui

import br.com.solotrainer.domain.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class TableTrainerCardsTest {
    private val ultra=CardId("SVI","196")
    private val switch=CardId("MEG","130")
    private val tool=CardId("ASC","181")
    private val stadium=CardId("PFL","85")
    private fun state()=GameState("public",PlayerBoard(),PlayerBoard(),emptyList(),TurnState(4,PlayerId.BOT),ruleset=CardCatalog.REAL_RULESET)
    @Test fun `only confirmed public Items from current turn appear`() {
        val s=state().copy(botPrivateHand=listOf(ultra),bot=PlayerBoard(discard=listOf(switch)),
            botDecisionHistory=listOf(BotDecisionRecord(2,"trainer",ultra),BotDecisionRecord(4,"trainer",tool),
                BotDecisionRecord(4,"trainer",stadium),BotDecisionRecord(4,"trainer",CardId("MEG","119")),
                BotDecisionRecord(4,"other",ultra),BotDecisionRecord(4,"trainer",switch)))
        assertEquals(listOf(PlayedTableItem(switch,1)),botTurnItems(s))
        assertTrue(botTurnItems(state().copy(botPrivateHand=listOf(ultra),bot=PlayerBoard(discard=listOf(ultra)))).isEmpty())
    }
    @Test fun `Items remain during and after continuation but expire at next turn`() {
        val s=state().copy(botDecisionHistory=listOf(BotDecisionRecord(4,"trainer",ultra)),effects=listOf(EffectStep("discard",PlayerId.BOT,2)))
        assertEquals(listOf(PlayedTableItem(ultra,1)),botTurnItems(s))
        assertEquals(botTurnItems(s),botTurnItems(s.copy(effects=emptyList())))
        assertTrue(botTurnItems(s.copy(turn=TurnState(5,PlayerId.HUMAN))).isEmpty())
    }
    @Test fun `repeated uses group by exact printing and presentation does not modify state`() {
        val s=state().copy(botDecisionHistory=listOf(BotDecisionRecord(4,"trainer",ultra),BotDecisionRecord(4,"trainer",switch),BotDecisionRecord(4,"trainer",ultra)))
        val original=Json.encodeToString(s)
        assertEquals(listOf(PlayedTableItem(ultra,2),PlayedTableItem(switch,1)),botTurnItems(s))
        assertEquals(original,Json.encodeToString(s))
    }
    @Test fun `save resume and undo restore public Item presentation`() {
        val s=state();val d=Deck("fixture","fixture",emptyList());val session=TrainingSession(s,d,d,Difficulty.INTERMEDIATE,1,1)
        val used=s.copy(botDecisionHistory=listOf(BotDecisionRecord(4,"trainer",ultra)))
        val saved=Json.decodeFromString<TrainingSession>(Json.encodeToString(SessionSetup.commit(session,used,2)))
        assertEquals(listOf(PlayedTableItem(ultra,1)),botTurnItems(saved.state))
        assertTrue(botTurnItems(SessionSetup.undo(saved,3).state).isEmpty())
    }
    @Test fun `human and bot use their own public records without double counting legacy bot history`() {
        val s=state().copy(publicItemPlays=listOf(PublicItemPlay(PlayerId.HUMAN,4,ultra),PublicItemPlay(PlayerId.BOT,4,switch,2)),
            botDecisionHistory=listOf(BotDecisionRecord(4,"trainer",switch),BotDecisionRecord(4,"trainer",switch)))
        assertEquals(listOf(PlayedTableItem(ultra,1)),tableTurnItems(s,PlayerId.HUMAN))
        assertEquals(listOf(PlayedTableItem(switch,2)),tableTurnItems(s,PlayerId.BOT))
    }

}
