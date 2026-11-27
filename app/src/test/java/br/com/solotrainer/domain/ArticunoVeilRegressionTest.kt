package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class ArticunoVeilRegressionTest {
    private val engine=SelectedRulesEngine({1L},{"veil-regression"})
    private fun mon(set:String,n:Int,id:String)=PokemonInPlay(id,CardId(set,"$n"),0)
    private fun state(attacker:PokemonInPlay,defender:PokemonInPlay,bench:List<PokemonInPlay>,actor:PlayerId=PlayerId.HUMAN):GameState {
        val entries=CardCatalog.realCards.map{DeckEntry(it,if(it.copyLimit==60)60 else 4)}
        val own=PlayerBoard(active=attacker,knownDeckCount=40,handCount=6)
        val other=PlayerBoard(active=defender,bench=bench,knownDeckCount=40,handCount=6)
        val raw=GameState("veil-regression",if(actor==PlayerId.HUMAN)own else other,if(actor==PlayerId.BOT)own else other,
            emptyList(),TurnState(3,actor,drawPending=false),botDeckEntries=entries,humanDeckEntries=entries,ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true)
        return PlayerId.entries.fold(raw){s,p->val c=CardAccounting.count(s,p);s.withBoard(p,s.board(p).copy(knownDeckCount=60-c.table-c.hand!!))}
    }
    // Native Legacy Energy legally supplies Metal; standalone fixture does not install remote Metal references.
    private fun metagross()=mon("CRI",61,"attacker").copy(energies=listOf(AttachedEnergy("metal",CardId("TWM","167"))))
    private fun hit(s:GameState):GameState {
        val action=engine.legalActions(s,s.turn.actor).first{(it.action as? GameAction.Attack)?.attackId=="remaining-cri-61-0"}.action
        val applied=engine.apply(s,action)
        assertTrue(applied.toString(),applied is ApplyResult.Applied)
        return (applied as ApplyResult.Applied).state
    }
    @Test fun veilOnBenchBlocksForcedSwitchForEitherPlayerButDoesNotBlockSixtyDamage() {
        for(actor in PlayerId.entries){
            val target=mon("DRI",81,"mewtwo");val veil=mon("DRI",51,"articuno")
            val before=state(metagross(),target,listOf(veil),actor);val after=hit(before)
            assertEquals("mewtwo",after.otherBoard(actor).active!!.instanceId)
            assertEquals(60,after.otherBoard(actor).active!!.damage)
            assertTrue(after.effects.isEmpty())
            assertEquals(listOf("articuno"),after.otherBoard(actor).bench.map{it.instanceId})
            PlayerId.entries.forEach{CardAccounting.requireComplete(after,it)}
        }
    }
    @Test fun veilProtectsArticunoItselfInActiveOrBenchAndNeverBlocksAttackDamage() {
        val veil=mon("DRI",51,"articuno");val mewtwo=mon("DRI",81,"mewtwo")
        val before=state(metagross(),veil,listOf(mewtwo));val after=hit(before)
        assertEquals(60,after.bot.active!!.damage);assertEquals("articuno",after.bot.active!!.instanceId);assertTrue(after.effects.isEmpty())
        assertTrue(RulesSupport.protectedFromAttackEffects(before,PlayerId.BOT,veil))
        assertTrue(RulesSupport.protectedFromAttackEffects(before,PlayerId.BOT,mewtwo))
    }
    @Test fun evolvedAndNonRocketTargetsStillResolveForcedSwitchAndAnOpponentsArticunoDoesNotProtectYou() {
        val veil=mon("DRI",51,"veil")
        for(target in listOf(mon("DRI",121,"golbat"),mon("TWM",130,"dragapult"))){
            assertEquals("four-force-switch",hit(state(metagross(),target,listOf(veil))).effects.first().kind)
        }
        val noVeil=state(metagross(),mon("DRI",81,"mewtwo"),listOf(mon("DRI",120,"zubat")))
        assertEquals("four-force-switch",hit(noVeil).effects.first().kind)
        val opposingVeil=noVeil.copy(human=noVeil.human.copy(bench=listOf(veil)))
        assertFalse(RulesSupport.protectedFromAttackEffects(opposingVeil,PlayerId.BOT,opposingVeil.bot.active!!))
    }
    @Test fun savedForcedSwitchContinuationCannotBypassVeilProtection() {
        val s=state(metagross(),mon("DRI",81,"mewtwo"),listOf(mon("DRI",51,"articuno"))).copy(effects=listOf(EffectStep("four-force-switch",PlayerId.BOT)))
        val action=engine.legalActions(s,PlayerId.BOT).first{(it.action as? GameAction.ResolveEffect)?.targetId=="articuno"}.action
        val next=engine.apply(s,action) as ApplyResult.Applied
        assertEquals("mewtwo",next.state.bot.active!!.instanceId);assertEquals(0,next.state.bot.active!!.damage)
    }
}
