package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class DesktopMatchTest {
    private fun fixture(block:(DesktopStore,DesktopMatch)->Unit) {
        val path=Files.createTempDirectory("desktop-test-").resolve("isolated.db")
        DesktopStore(path).use{store->block(store,DesktopMatch(store,clock={99L}))}
    }
    private fun create(m:DesktopMatch,mode:TrainingMode=TrainingMode.AUTONOMOUS):TrainingSession {
        val deck=m.library.decks.first()
        return m.create(deck,deck,Difficulty.INTERMEDIATE,PlayerId.HUMAN,deck.entries.first{it.card.basic}.card.id,emptyList(),m.opening(deck,77),mode,VirtualSessionSetup.checklist.indices.toSet())
    }
    @Test fun allBundledDecksUseFixedKnowledgeWithoutMutatingGlobalCatalog()=fixture{store,m->
        val before=CardCatalog.all.toList()
        m.library.decks.forEachIndexed{i,deck->
            assertTrue(deck.name,DesktopGameData.ready(deck))
            Difficulty.entries.forEach { level->
                val s=m.create(deck,deck,level,PlayerId.BOT,deck.entries.first{it.card.basic}.card.id,emptyList(),m.opening(deck,20L+i),TrainingMode.AUTONOMOUS,VirtualSessionSetup.checklist.indices.toSet())
                assertNotNull(s.state.effectKnowledge);assertFalse(AutomaticRules.mismatch(s.state));VirtualBot.validate(s.state)
                assertTrue(s.state.cardLookup.supports(s.botDeck));assertTrue(m.actions(s).isNotEmpty())
            }
        }
        assertEquals(before,CardCatalog.all)
        assertEquals(m.library.decks.size*Difficulty.entries.size,store.sessions().size)
    }
    @Test fun humanDrawPersistsUndoAndRejectsStaleOrNonexistentActions()=fixture{store,m->
        val start=create(m);val draw=m.humanReports(start).single()
        val next=m.executeHuman(start,draw.id)
        assertEquals(start.state.human.handCount+1,next.state.human.handCount)
        assertEquals(next,store.sessions().single())
        try{m.executeHuman(next,draw.id);fail("stale")}catch(_:IllegalArgumentException){}catch(_:IllegalStateException){}
        try{m.executeHuman(next,"invented");fail("arbitrary")}catch(_:IllegalArgumentException){}catch(_:IllegalStateException){}
        assertEquals(start.state.human,m.undo(next).state.human)
    }
    @Test fun maliciousProviderCannotInjectAction()=runBlocking {
        val path=Files.createTempDirectory("bad-provider-").resolve("test.db")
        DesktopStore(path).use{store->val normal=DesktopMatch(store);val s=create(normal);val next=normal.executeHuman(s,normal.humanReports(s).single().id);val ended=normal.executeHuman(next,"end")
            val m=DesktopMatch(store,BotDecisionProvider{BotDecisionResult.Selected(DecisionExplanation("injected","test"))})
            try{m.propose(ended);fail("illegal id")}catch(_:IllegalArgumentException){}
            assertEquals(ended,store.sessions().single())
        }
    }
    @Test fun botVirtualAcknowledgementIsPersistedAndUndoRemovesMove()=runBlocking {
        val path=Files.createTempDirectory("virtual-").resolve("test.db")
        DesktopStore(path).use{store->val m=DesktopMatch(store);val s=create(m,TrainingMode.VIRTUAL);val draw=m.executeHuman(s,m.humanReports(s).single().id);val ended=m.executeHuman(draw,"end")
            val proposed=m.propose(ended);val moved=m.confirm(proposed)
            assertNotNull(moved.botAcknowledgement);assertTrue(m.actions(moved).isEmpty())
            assertEquals(moved,store.sessions().single());val acknowledged=m.acknowledge(moved);assertNull(acknowledged.botAcknowledgement)
            assertEquals(ended.state.human,m.undo(acknowledged).state.human)
        }
    }
    @Test fun sqliteReopenTransferIdempotenceConflictAndTransactionRollback() {
        val path=Files.createTempDirectory("persistence-").resolve("test.db")
        lateinit var original:TrainingSession
        DesktopStore(path).use{store->val m=DesktopMatch(store);original=create(m);store.preference("test","kept",true)}
        DesktopStore(path).use{store->
            assertEquals(original,store.sessions().single());assertEquals("kept",store.preference("test","missing"))
            assertFalse(store.importSession(SessionTransfer.encode(original)))
            val changed=original.copy(updatedAt=original.updatedAt+1)
            try{store.importSession(SessionTransfer.encode(changed));fail("conflict")}catch(_:IllegalArgumentException){}
            try{store.transaction{store.save(changed);error("force rollback")}}catch(_:IllegalStateException){}
            assertEquals(original,store.sessions().single())
        }
        DesktopStore(Files.createTempDirectory("target-").resolve("test.db")).use{store->assertTrue(store.importSession(SessionTransfer.encode(original)));assertEquals(original,store.sessions().single());assertFalse(store.importSession(SessionTransfer.encode(original)))}
    }
    @Test fun transferRejectsCorruptionFutureVersionsExcessiveDepthAndMissingCards()=fixture{_,m->
        val s=create(m);val encoded=SessionTransfer.encode(s)
        assertEquals(s,SessionTransfer.decode(encoded))
        listOf(encoded.replace("solo-trainer-session","unknown"),encoded.replace("\"version\":1","\"version\":99"),encoded.dropLast(5),"[".repeat(97)+"]".repeat(97)).forEach{bad->try{SessionTransfer.decode(bad);fail("accepted malicious input")}catch(_:IllegalArgumentException){}}
        try{SessionTransfer.encode(s.copy(state=s.state.copy(human=s.state.human.copy(knownDeckCount=1))));fail("conservation")}catch(_:IllegalArgumentException){}
    }
    @Test fun staleWindowsCannotOverwriteNewerActions()=fixture{store,m->val initial=create(m);val next=m.executeHuman(initial,m.humanReports(initial).single().id)
        try{m.randomEvent(initial,true);fail("stale overwrite")}catch(_:IllegalArgumentException){}
        assertEquals(next,store.sessions().single())
    }
    @Test fun effectDrawRemainsAvailableBetweenTurns()=fixture{_,m->val s=create(m);val state=s.state.copy(betweenTurns=true,checkupPending=true,effects=listOf(EffectStep("draw",PlayerId.HUMAN)))
        assertFalse(m.checkup(s.copy(state=state)))
        assertTrue(m.humanReports(s.copy(state=state)).any{it.action is GameAction.RecordDraw})
    }
    @Test fun checkupWaitsForAllCardContinuations()=fixture{_,m->val original=create(m)
        val state=original.state.copy(betweenTurns=true,checkupPending=true,effects=listOf(EffectStep("draw",PlayerId.HUMAN)))
        assertFalse(m.checkup(original.copy(state=state)))
        assertTrue(m.checkup(original.copy(state=state.copy(effects=emptyList()))))
    }
    @Test fun diceAndCoinDoNotMoveCardsAndCanBeUndone()=fixture{_,m->val s=create(m);val next=m.randomEvent(s,true);assertEquals(s.state.human,next.state.human);assertEquals(s.state.bot,next.state.bot);assertEquals(s.state.human,m.undo(next).state.human)}
    @Test fun guidedUsesPhysicalSetupAndSameConservation()=fixture{_,m->val d=m.library.decks.first();val opening=m.opening(d,9);val a=d.entries.first{it.card.basic}.card.id
        val s=m.createGuided(d,d,Difficulty.INTERMEDIATE,PlayerId.HUMAN,a,opening.active,opening.hand,emptyList(),opening.bench,SoloGuidedTraining.checklist.indices.toSet())
        val draw=m.guidedDraw(s,null);assertEquals(s.state.human.handCount+1,draw.state.human.handCount);assertEquals(SoloGuidedTraining.RULESET,SessionTransfer.decode(SessionTransfer.encode(draw)).state.ruleset)
    }
}
