package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class DesktopEnergyCounterControlsTest {
    private fun state()=GameState("energy-marks",PlayerBoard(),PlayerBoard(),emptyList(),TurnState(3,PlayerId.HUMAN),ruleset=CardCatalog.REAL_RULESET)
    @Test fun specialEnergyIconsStaySeparateAndCountCardsInsteadOfProvidedUnits() {
        val s=state()
        val p=PokemonInPlay("p",CardId("DRI","81"),0,energies=listOf(
            AttachedEnergy("p1",CardId("MEE","13")),AttachedEnergy("p2",CardId("MEE","13")),
            AttachedEnergy("rocket",CardId("DRI","182")),AttachedEnergy("telepathic",CardId("POR","88")),
            AttachedEnergy("enriching",CardId("SSP","191")),AttachedEnergy("unknown",CardId("UNKNOWN","999"))))
        val groups=attachedEnergyMarks(s,p)
        assertEquals(6,groups.values.sum())
        assertEquals(2,groups.filterKeys{it.kind==EnergyMarkKind.BASIC}.values.single())
        val special=groups.filterKeys{it.kind==EnergyMarkKind.SPECIAL}
        assertEquals(3,special.size);assertTrue(special.values.all{it==1})
        val rocket=special.keys.single{it.rocket}
        assertEquals("R",desktopEnergyMark(rocket).first)
        assertEquals(2,RulesSupport.energyUnits(listOf(p.energies[2]),s.cardLookup))
        assertTrue(special.keys.filterNot{it.rocket}.all{desktopEnergyMark(it).first=="★"})
        assertEquals(1,groups.filterKeys{it.kind==EnergyMarkKind.UNKNOWN}.values.single())
        assertEquals("?",desktopEnergyMark(groups.keys.single{it.kind==EnergyMarkKind.UNKNOWN}).first)
    }
    private fun fixture(block:(DesktopStore,DesktopMatch,TrainingSession)->Unit) {
        DesktopStore(Files.createTempDirectory("energy-counter-controls-").resolve("isolated.db")).use { store ->
            val m=DesktopMatch(store,clock={99L})
            val deck=m.library.decks.first{d->d.entries.any{it.card.id==CardId("TWM","95")}}
            val zorua=CardId("JTG","97");val dark=CardId("MEE","15")
            val human=PlayerBoard(PokemonInPlay("source",zorua,0,damage=30),listOf(
                PokemonInPlay("munk",CardId("TWM","95"),0,energies=listOf(AttachedEnergy("dark",dark)))),knownDeckCount=46,handCount=5)
            val bot=PlayerBoard(PokemonInPlay("target",zorua,0),listOf(PokemonInPlay("bench1",zorua,0),PokemonInPlay("bench2",zorua,0)),knownDeckCount=46,handCount=5)
            val state=GameState("counter-fixture",human,bot,List(5){dark},TurnState(3,PlayerId.HUMAN,drawPending=false),
                ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,humanDeckEntries=deck.entries,botDeckEntries=deck.entries)
            val session=TrainingSession(state,deck,deck,Difficulty.INTERMEDIATE,1,1,botAutopilot=false)
            store.save(session);block(store,m,session)
        }
    }
    @Test fun munkidoriChoicesShowOneTwoThreeCountersAndExecuteOnlySelectedLegalAction()=fixture { _,m,start ->
        val use=m.actions(start).single{it.action==GameAction.UseAbility("munk")}
        val source=m.executeHuman(start,use.id)
        val pick=m.actions(source).single{it.action==GameAction.ResolveEffect(targetId="source")}
        val pending=m.executeHuman(source,pick.id)
        val actions=m.actions(pending)
        val choices=desktopCounterChoices(pending.state,actions)
        val target=choices.single{it.targetId=="target"}
        assertEquals(listOf(1,2,3),target.quantities)
        assertEquals(3,choices.size)
        assertEquals(2,adjustedCounterQuantity(target,1,1));assertEquals(3,adjustedCounterQuantity(target,3,1))
        assertEquals(1,adjustedCounterQuantity(target,1,-1))
        val label=counterChoiceTitle(pending.state,target,2,m::name)
        assertTrue(label,label.contains("2 marcadores (20 de dano)"));assertTrue(label.contains(m.name(CardId("JTG","97"))))
        assertTrue(actionTitle(pending.state,target.options.getValue(3),m).contains("3 marcadores (30 de dano)"))
        var draft=adjustCounterDistribution(choices,emptyMap(),"target",1)
        assertEquals(mapOf("target" to 1),draft)
        assertEquals(draft,adjustCounterDistribution(choices,draft,"bench1",1))
        draft=adjustCounterDistribution(choices,draft,"target",1)
        assertTrue(validCounterDistribution(choices,draft))
        assertFalse(validCounterDistribution(choices,mapOf("target" to 1,"bench1" to 1)))
        assertEquals(pending,m.reload(pending.state.id))
        val after=m.distributeCounters(pending,draft)
        assertEquals(10,after.state.human.active!!.damage);assertEquals(20,after.state.bot.active!!.damage)
        assertTrue(after.state.effects.isEmpty())
        val restored=m.undo(after).state
        assertEquals(pending.state,restored.copy(events=pending.state.events))
        assertTrue(restored.events.last().description.contains("desfeita"))
        val skipped=m.distributeCounters(m.reload(pending.state.id),emptyMap())
        assertTrue(skipped.state.effects.isEmpty())
        assertEquals(30,skipped.state.human.active!!.damage)
        assertEquals(0,skipped.state.bot.active!!.damage)
        val sparse=target.copy(options=target.options.filterKeys{it!=2})
        assertEquals(3,adjustedCounterQuantity(sparse,1,1))
    }
    @Test fun groupedCounterPlacementPreservesSixtyCardsAndIsAtomicAndUndoable()=fixture { store,m,initial ->
        val pending=initial.copy(state=initial.state.copy(effects=listOf(EffectStep("counters",PlayerId.HUMAN,6))))
        store.save(pending)
        val group=desktopCounterChoices(pending.state,m.actions(pending)).single{it.targetId=="bench1"}
        assertEquals((1..6).toList(),group.quantities)
        assertTrue(counterChoiceTitle(pending.state,group,3,m::name).contains("3 marcadores (30 de dano)"))
        assertEquals(60,CardAccounting.count(pending.state,PlayerId.HUMAN).total)
        assertEquals(60,CardAccounting.count(pending.state,PlayerId.BOT).total)
        val choices=desktopCounterChoices(pending.state,m.actions(pending))
        var draft=emptyMap<String,Int>()
        repeat(3){draft=adjustCounterDistribution(choices,draft,"bench1",1)}
        draft=adjustCounterDistribution(choices,draft,"bench1",-1)
        repeat(4){draft=adjustCounterDistribution(choices,draft,"bench2",1)}
        assertEquals(mapOf("bench1" to 2,"bench2" to 4),draft)
        assertEquals(draft,adjustCounterDistribution(choices,draft,"bench1",1))
        assertTrue(validCounterDistribution(choices,draft))
        assertFalse(validCounterDistribution(choices,mapOf("bench1" to 2)))
        assertFalse(validCounterDistribution(choices,emptyMap()))
        assertEquals(pending,store.sessions().single())
        assertThrows(IllegalArgumentException::class.java){m.distributeCounters(pending,mapOf("bench1" to 2))}
        assertThrows(IllegalArgumentException::class.java){m.distributeCounters(pending,mapOf("missing" to 6))}
        assertThrows(IllegalArgumentException::class.java){m.distributeCounters(pending,mapOf("bench1" to -1,"bench2" to 7))}
        assertEquals(pending,store.sessions().single())
        val finished=m.distributeCounters(pending,draft)
        assertEquals(20,finished.state.bot.bench[0].damage)
        assertEquals(40,finished.state.bot.bench[1].damage)
        assertTrue(finished.state.effects.isEmpty())
        assertEquals(pending.undo.size+1,finished.undo.size)
        assertEquals(60,CardAccounting.count(finished.state,PlayerId.HUMAN).total)
        assertEquals(60,CardAccounting.count(finished.state,PlayerId.BOT).total)
        val restored=m.undo(finished).state
        assertEquals(pending.state,restored.copy(events=pending.state.events))
        assertTrue(restored.events.last().description.contains("desfeita"))
    }
}
