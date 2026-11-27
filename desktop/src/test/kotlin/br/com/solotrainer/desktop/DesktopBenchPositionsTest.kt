package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class DesktopBenchPositionsTest {
    private val zorua=CardId("JTG","97")
    private fun create(m:DesktopMatch,energy:Boolean=false):TrainingSession {
        val deck=m.library.decks.first{d->d.entries.any{it.card.id==zorua}}
        val active=PokemonInPlay("active",zorua,0,energies=if(energy)listOf(AttachedEnergy("energy",CardId("MEE","15"))) else emptyList())
        val bench=(1..3).map{PokemonInPlay("b$it",zorua,0)}
        val human=PlayerBoard(active,bench,knownDeckCount=if(energy)44 else 45,handCount=5)
        val bot=PlayerBoard(PokemonInPlay("bot-active",zorua,0),knownDeckCount=48,handCount=5)
        return m.persist(TrainingSession(GameState("fixed-bench",human,bot,List(5){CardId("MEE","15")},
            TurnState(3,PlayerId.HUMAN,drawPending=false),ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,
            humanDeckEntries=deck.entries,botDeckEntries=deck.entries),deck,deck,Difficulty.INTERMEDIATE,1,1))
    }
    private fun slots(m:DesktopMatch,s:TrainingSession)=m.benchSlots(s.state,PlayerId.HUMAN).map{it?.instanceId}
    @Test fun promotionLeavesHoleRefillUsesVacancyAndPositionsSurviveReopenAndUndo() {
        val path=Files.createTempDirectory("fixed-bench-reopen").resolve("isolated.db")
        lateinit var promoted:TrainingSession
        DesktopStore(path).use{store->
            val m=DesktopMatch(store);val initial=create(m)
            val ko=m.commit(initial,initial.state.copy(human=initial.state.human.copy(active=null,discard=listOf(zorua))))
            assertEquals(listOf("b1","b2","b3",null,null),slots(m,ko))
            val move=m.actions(ko).single{it.action==GameAction.Promote("b2")}
            promoted=m.executeHuman(ko,move.id)
            assertEquals(listOf("b1",null,"b3",null,null),slots(m,promoted))
            assertTrue(m.target(promoted.state,"b3")!!.endsWith("Banco 3"))
            val attach=m.actions(promoted).first{(it.action as? GameAction.ReportEnergy)?.pokemonId=="b3"}
            assertTrue(actionTitle(promoted.state,attach,m).contains("Banco 3"))
            assertEquals(60,CardAccounting.count(promoted.state,PlayerId.HUMAN).total)
            val refill=m.actions(promoted).single{it.action==GameAction.ReportPlayBasic(CardId("TWM","95"))}
            val filled=m.executeHuman(promoted,refill.id)
            val newId=filled.state.human.bench.single{it.instanceId !in setOf("b1","b3")}.instanceId
            assertEquals(listOf("b1",newId,"b3",null,null),slots(m,filled))
            assertEquals(60,CardAccounting.count(filled.state,PlayerId.HUMAN).total)
            val restored=m.undo(filled)
            assertEquals(listOf("b1",null,"b3",null,null),slots(m,restored))
            promoted=restored
        }
        DesktopStore(path).use{store->val m=DesktopMatch(store);val reloaded=m.reload(promoted.state.id)
            assertEquals(promoted,reloaded)
            assertEquals(listOf("b1",null,"b3",null,null),slots(m,reloaded))
            val restored=m.undo(reloaded)
            assertEquals(listOf("b1","b2","b3",null,null),slots(m,restored))
        }
    }
    @Test fun retreatSwapEvolutionAndBothSidesKeepTheirSlotsAndHistoryMatchesTable() {
        DesktopStore(Files.createTempDirectory("fixed-bench-swap").resolve("isolated.db")).use{store->
            val m=DesktopMatch(store);val initial=create(m,true)
            val engine=SelectedRulesEngine({1L},{"event"})
            assertEquals((engine.legalActions(initial.state,PlayerId.HUMAN)+engine.reportedHumanActions(initial.state)).map{it.id}.toSet(),
                m.actions(initial).map{it.id}.toSet())
            val retreat=m.actions(initial).first{(it.action as? GameAction.Retreat)?.pokemonId=="b2"}
            val moved=m.executeHuman(initial,retreat.id)
            assertEquals(listOf("b1","active","b3",null,null),slots(m,moved))
            assertEquals("b2",moved.state.human.active!!.instanceId)
            assertEquals(60,CardAccounting.count(moved.state,PlayerId.HUMAN).total)
            assertEquals(PublicActionHistory.describe(initial.state,moved.state,retreat.action,initial.state.cardLookup),
                DesktopPublicActionHistory.describe(initial.state,moved.state,retreat.action,initial.state.cardLookup,m.benchLayout(initial.state),m.benchLayout(moved.state)))
            val removed=m.commit(moved,moved.state.copy(human=moved.state.human.copy(bench=moved.state.human.bench.filterNot{it.instanceId=="b1"},discard=moved.state.human.discard+zorua)))
            val evolved=m.commit(removed,removed.state.copy(human=removed.state.human.copy(handCount=removed.state.human.handCount-1,bench=removed.state.human.bench.map{if(it.instanceId=="b3")it.copy(cardId=CardId("JTG","98"),evolutionStack=listOf(zorua)) else it})))
            assertEquals(listOf(null,"active","b3",null,null),slots(m,evolved))
            val history=m.summaryLine(moved.state,removed.state,LegalAction("test",GameAction.ResolveEffect(),""))
            assertFalse(history.contains("Banco 2 → Banco 1"));assertFalse(history.contains("Banco 3 → Banco 2"))
            val botBefore=evolved.state.copy(bot=PlayerBoard(PokemonInPlay("ba",zorua,0),listOf(PokemonInPlay("x",zorua,0),PokemonInPlay("y",zorua,0),PokemonInPlay("z",zorua,0))))
            val botAfter=botBefore.copy(bot=botBefore.bot.copy(active=botBefore.bot.bench[1],bench=listOf(botBefore.bot.bench[0],botBefore.bot.bench[2])))
            val botLayout=nextBenchLayout(botBefore,botAfter,DesktopBenchLayout.initial(botBefore))
            assertEquals(mapOf("x" to 0,"z" to 2),botLayout.bot)
        }
    }
    @Test fun metadataAndSessionAreAtomicAndStaleUpdatesCannotChangeSlots() {
        DesktopStore(Files.createTempDirectory("fixed-bench-atomic").resolve("isolated.db")).use{store->
            val m=DesktopMatch(store);val initial=create(m)
            val changed=initial.state.copy(human=initial.state.human.copy(bench=initial.state.human.bench.drop(1),discard=listOf(zorua)))
            store.read{it.createStatement().use{st->st.execute("CREATE TRIGGER reject_bench BEFORE INSERT ON preferences WHEN NEW.key LIKE 'windows-bench-v1:%' BEGIN SELECT RAISE(ABORT,'test rollback'); END")}}
            assertThrows(java.sql.SQLException::class.java){m.commit(initial,changed)}
            assertEquals(initial,m.reload(initial.state.id))
            assertEquals(listOf("b1","b2","b3",null,null),slots(m,initial))
            store.read{it.createStatement().use{st->st.execute("DROP TRIGGER reject_bench")}}
            val saved=m.commit(initial,changed)
            assertEquals(listOf(null,"b2","b3",null,null),slots(m,saved))
            assertThrows(IllegalArgumentException::class.java){m.commit(initial,initial.state.copy(human=initial.state.human.copy(bench=emptyList(),discard=List(3){zorua})))}
            assertEquals(saved,m.reload(initial.state.id))
            assertEquals(listOf(null,"b2","b3",null,null),slots(m,saved))
        }
    }
}
