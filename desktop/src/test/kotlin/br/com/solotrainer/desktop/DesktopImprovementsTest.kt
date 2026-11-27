package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class DesktopImprovementsTest {
    private fun endProvider()=BotDecisionProvider {request->
        val action=request.legalActions.firstOrNull{it.action==GameAction.EndTurn} ?: request.legalActions.first()
        BotDecisionResult.Selected(DecisionExplanation(action.id,"Teste controlado de condução"))
    }
    private fun fixture(block:suspend (DesktopStore,DesktopMatch)->Unit)=runBlocking {
        DesktopStore(Files.createTempDirectory("desktop-021-").resolve("isolated.db")).use{store->block(store,DesktopMatch(store,endProvider()))}
    }
    private fun create(m:DesktopMatch,first:PlayerId=PlayerId.BOT):TrainingSession {
        val deck=m.library.decks.first()
        return m.create(deck,deck,Difficulty.INTERMEDIATE,first,deck.entries.first{it.card.basic}.card.id,emptyList(),m.opening(deck,500),TrainingMode.VIRTUAL,VirtualSessionSetup.checklist.indices.toSet())
    }
    @Test fun botRunsThroughCheckupAndStopsWithSinglePersistentSummary()=fixture{store,m->
        val start=create(m);assertTrue(m.shouldRun(start))
        val done=m.runBotSegment(start)
        assertEquals(PlayerId.HUMAN,done.state.turn.actor);assertFalse(done.state.betweenTurns)
        assertNotNull(done.botAcknowledgement);assertTrue(done.botAcknowledgement!!.contains("Turno do BOT concluído"))
        assertTrue(done.botTurnNarration.isEmpty());assertFalse(m.shouldRun(done))
        assertEquals(done,store.sessions().single())
        VirtualBot.validate(done.state);PlayerId.entries.forEach{CardAccounting.requireComplete(done.state,it)}
        assertFalse(m.shouldRun(m.acknowledge(done)))
    }
    @Test fun humanInteractionStopsFlowAndResumesAfterExplicitPhysicalDraw()=fixture{store,m->
        val start=create(m)
        val interrupted=start.copy(state=start.state.copy(effects=listOf(EffectStep("draw",PlayerId.BOT),EffectStep("draw",PlayerId.HUMAN),EffectStep("draw",PlayerId.BOT))))
        store.save(interrupted)
        val paused=m.runBotSegment(interrupted)
        assertEquals(PlayerId.HUMAN,paused.state.actingPlayer)
        assertNotNull(paused.botAcknowledgement);assertTrue(paused.botAcknowledgement!!.contains("Interação necessária"))
        val acknowledged=m.acknowledge(paused)
        assertFalse(m.shouldRun(acknowledged))
        val human=m.executeHuman(acknowledged,m.humanReports(acknowledged).single().id)
        assertTrue(m.shouldRun(human))
        val done=m.runBotSegment(human)
        assertEquals(PlayerId.HUMAN,done.state.turn.actor)
        assertTrue(SessionTransfer.decode(SessionTransfer.encode(done))==done)
    }
    @Test fun stepByStepAndUndoRequireExplicitResumption()=fixture{_,m->
        val start=create(m);val manual=m.setFlow(start,false);assertFalse(m.shouldRun(manual))
        val flow=m.setFlow(manual,true);val done=m.runBotSegment(flow)
        val undone=m.undo(done);assertTrue(undone.botAutopilotPaused);assertFalse(m.shouldRun(undone))
        assertFalse(m.setFlow(undone,true).botAutopilotPaused)
    }
    @Test fun summaryNeverEnumeratesPrivateHandOrDeckOrder()=fixture{_,m->
        val s=create(m);val summary=m.runBotSegment(s).botAcknowledgement!!
        s.state.botPrivateHand.map(m::name).forEach{assertFalse(summary,summary.contains(it))}
        assertFalse(summary.contains(s.state.virtualBot!!.seed.toString()))
    }
    @Test fun playedSupporterUsesPublicLaneAndUndoRestoresPreviousPresentation()=fixture{store,m->
        val initial=create(m,PlayerId.HUMAN)
        val state=initial.state.copy(turn=initial.state.turn.copy(number=3,drawPending=false))
        val prepared=initial.copy(state=state);store.save(prepared)
        val legal=m.actions(prepared).first{a->(a.action as? GameAction.PlayTrainer)?.cardId?.let{state.cardLookup.find(it)?.supporter}==true}
        val played=m.executeHuman(prepared,legal.id)
        assertTrue(visibleTrainers(played.state).any{it.player==PlayerId.HUMAN && it.cardId==(legal.action as GameAction.PlayTrainer).cardId})
        assertTrue(played.state.publicItemPlays.isEmpty())
        val publicView=BotViewProjector.project(played.state)
        assertEquals(publicView,BotViewProjector.project(played.state.copy(publicTrainerPlays=emptyList())))
        assertTrue(visibleTrainers(m.undo(played).state).isEmpty())
    }
    @Test fun deletingOneSessionKeepsDecksKnowledgePreferencesAndOtherSessions()=fixture{store,m->
        val first=create(m);val second=create(m)
        store.saveDeck(first.humanDeck);store.preference("preserve","yes",true)
        store.deleteSession(first)
        assertEquals(listOf(second),store.sessions());assertEquals(listOf(first.humanDeck),store.decks());assertEquals("yes",store.preference("preserve","no"))
        assertTrue(m.knowledgeLibrary.rows().isEmpty())
        try{store.deleteSession(first);fail("duplicate deletion")}catch(_:IllegalArgumentException){}
        val changed=m.randomEvent(second,true)
        try{store.deleteSession(second);fail("stale deletion")}catch(_:IllegalArgumentException){}
        assertEquals(changed,store.sessions().single())
    }
    @Test fun trainerLaneDoesNotDoubleCountCompatibilityRecords()=fixture{_,m->
        val s=create(m).state;val id=CardId("SVI","196")
        val row=PublicItemPlay(PlayerId.BOT,s.turn.number,id,2)
        val state=s.copy(publicTrainerPlays=listOf(row),publicItemPlays=listOf(row),botDecisionHistory=listOf(BotDecisionRecord(s.turn.number,"trainer",id),BotDecisionRecord(s.turn.number,"trainer",id)))
        assertEquals(2,visibleTrainers(state).single().quantity)
    }    @Test fun trainersFromCompletedBotTurnRemainVisibleUntilAcknowledgement()=fixture{_,m->
        val base=create(m).state
        val row=PublicItemPlay(PlayerId.BOT,base.turn.number,CardId("MEG","119"))
        val next=base.copy(turn=base.turn.copy(number=base.turn.number+1,actor=PlayerId.HUMAN),publicTrainerPlays=listOf(row))
        assertTrue(visibleTrainers(next).isEmpty());assertEquals(listOf(row),visibleTrainers(next,true))
    }
    @Test fun unavailableContinuationPausesInsteadOfStartingAnAutomaticRetryLoop()=fixture{store,m->
        val s=create(m);val blocked=s.copy(state=s.state.copy(effects=listOf(EffectStep("unavailable-test-continuation",PlayerId.BOT))))
        store.save(blocked)
        val paused=m.runBotSegment(blocked)
        assertTrue(paused.botAutopilotPaused);assertFalse(m.shouldRun(m.acknowledge(paused)))
    }
    @Test fun desktopCardDetailsUseSharedPortugueseTypeFormatting()=fixture{_,m->
        val details=m.details(CardId("PFL","92"))
        assertTrue(details.contains("Escuridão"));assertFalse(details.contains("{D}"))
    }
    @Test fun responsiveCardSizesKeepBothFullBoardsInsideTheMainViewport(){
        val normal=(1..5).map{PokemonInPlay("p$it",CardId("MEG","76"),0)}
        val attached=normal.map{it.copy(tool=CardId("ASC","181"),conditions=setOf(SpecialCondition.POISONED),evolutionStack=listOf(CardId("MEG","76")))}
        for(h in listOf(280,340,410,460,520))for(w in listOf(360,600,1000))for(bench in listOf(emptyList(),normal,attached)){
            val size=tableCardSizes(h,w,bench)
            assertTrue("$h/$w/$size",size.active+size.bench+size.captions+size.reserved<=h)
            assertTrue(size.active>0)
        }
        assertTrue(tableCardSizes(500,1000,normal).bench>tableCardSizes(340,1000,normal).bench)
        assertTrue(tableCardSizes(500,1000,emptyList()).active>190)
    }
    @Test fun identicalPokemonTargetsKeepDistinctNamesAndPositions()=fixture{_,m->
        val base=create(m,PlayerId.HUMAN).state
        val active=base.human.active!!
        val state=base.copy(human=base.human.copy(bench=listOf(active.copy(instanceId="bench-1")),handCount=base.human.handCount-1))
        val first=LegalAction("first",GameAction.ReportEnergy(active.instanceId,CardId("MEE","14")),"instruction")
        val second=LegalAction("second",GameAction.ReportEnergy("bench-1",CardId("MEE","14")),"instruction")
        assertTrue(actionTitle(state,first,m).contains("Ativo"))
        assertTrue(actionTitle(state,second,m).contains("Banco 1"))
        assertNotEquals(actionTitle(state,first,m),actionTitle(state,second,m))
        assertFalse(actionTitle(state,first,m).contains("Jogador"))
    }
    @Test fun privateEffectChoicesNeverExposeSelectedCardsButPublicSearchStillReportsRevelation()=fixture{_,m->
        val state=create(m).state;val card=state.botPrivateHand.first();val name=m.name(card)
        val choice=LegalAction("private",GameAction.ResolveEffect(card),"Escolha $name")
        for(kind in listOf("four-cipher","four-cipher-order","pick-top","dialga-top-choice","four-explorers-choose","four-academy-top")){
            val before=state.copy(effects=listOf(EffectStep(kind,PlayerId.BOT)))
            assertFalse(kind,m.summaryLine(before,before,choice).contains(name))
        }
        val revealed=state.copy(effects=listOf(EffectStep("search",PlayerId.BOT)))
        assertTrue(m.summaryLine(revealed,revealed,choice).contains(name))
    }
    @Test fun automaticSummaryIncludesDamageAppliedDuringCheckup()=fixture{store,m->
        val initial=create(m)
        val prepared=initial.copy(state=initial.state.copy(human=initial.state.human.copy(active=initial.state.human.active!!.copy(conditions=setOf(SpecialCondition.BURNED)))))
        store.save(prepared)
        val done=m.runBotSegment(prepared)
        assertEquals(20,done.state.human.active!!.damage)
        assertTrue(done.botAcknowledgement!!,done.botAcknowledgement!!.contains("+20 de dano"))
        assertTrue(done.botAcknowledgement!!.contains(m.name(prepared.state.human.active!!.cardId)))
    }

    @Test fun toolsRequireExplicitLegalTargetAndAttachToTheSelectedPosition()=fixture{store,m->
        val initial=create(m,PlayerId.HUMAN)
        val active=initial.state.human.active!!
        val bench=active.copy(instanceId="tool-bench")
        val state=initial.state.copy(human=initial.state.human.copy(bench=listOf(bench),knownDeckCount=initial.state.human.knownDeckCount!!-1),turn=initial.state.turn.copy(number=3,drawPending=false))
        val prepared=initial.copy(state=state);store.save(prepared)
        val actions=m.actions(prepared)
        val tool=actions.first{a->(a.action as? GameAction.PlayTrainer)?.cardId?.let{state.cardLookup.find(it)?.trainerKind}=="Tool"}
        val targets=toolTargets(state,tool,actions)
        assertEquals(setOf(active.instanceId,bench.instanceId),targets.map{(it.action as GameAction.PlayTrainer).targetId}.toSet())
        assertEquals(1,actionChoices(state,targets).size)
        val selected=targets.single{(it.action as GameAction.PlayTrainer).targetId==bench.instanceId}
        val after=m.executeHuman(prepared,selected.id)
        assertNull(after.state.human.active!!.tool)
        assertEquals((tool.action as GameAction.PlayTrainer).cardId,after.state.human.bench.single().tool)
        PlayerId.entries.forEach{CardAccounting.requireComplete(after.state,it)}
        val undone=m.undo(after)
        assertNull(undone.state.human.bench.single().tool)
        val remaining=m.actions(after).filter{(it.action as? GameAction.PlayTrainer)?.cardId==(tool.action as GameAction.PlayTrainer).cardId}
        assertTrue(remaining.all{(it.action as GameAction.PlayTrainer).targetId!=bench.instanceId})
    }
    @Test fun energyAndToolLabelsShowPokemonAndExactPositionWithoutOwnPlayerPrefix()=fixture{_,m->
        val initial=create(m,PlayerId.HUMAN).state
        val active=initial.human.active!!
        val state=initial.copy(human=initial.human.copy(bench=listOf(active.copy(instanceId="same-name-bench"))))
        for((id,position) in listOf(active.instanceId to "Ativo","same-name-bench" to "Banco 1")){
            val energy=LegalAction("energy:$id",GameAction.ReportEnergy(id,CardId("MEE","14")),"")
            val tool=LegalAction("tool:$id",GameAction.PlayTrainer(CardId("ASC","181"),id),"")
            for(a in listOf(energy,tool)){
                assertTrue(actionTitle(state,a,m),actionTitle(state,a,m).contains("${m.name(active.cardId)} - $position"))
                assertFalse(actionTitle(state,a,m).contains("Jogador"))
            }
        }
    }

    @Test fun identicalGustavoPresetKeepsTheSavedUserNameAndIdentityWithoutDuplicates()=fixture{_,m->
        val preset=m.library.decks.single{it.id=="preset-mewtwo-rocket-gustavo-v1"}
        val saved=preset.copy(id="user-gustavo",name="Meu Gustavo")
        val visible=availableDecks(m.library.decks,listOf(saved))
        assertEquals(17,visible.size)
        assertEquals(listOf(saved),visible.filter{DeckLibrary.fingerprint(it)==DeckLibrary.fingerprint(preset)})
        assertTrue(visible.any{it.id=="preset-mewtwo-rocket-limitless-v1"})
    }
    @Test fun gustavoEnergyAttachmentPersistsAndUndoRestoresTheBoardAndFrozenKnowledge()=fixture{store,m->
        val d=m.library.decks.single{it.id=="preset-mewtwo-rocket-gustavo-v1"}
        val setup=m.create(d,d,Difficulty.INTERMEDIATE,PlayerId.HUMAN,CardId("DRI","19"),emptyList(),m.opening(d,37),TrainingMode.VIRTUAL,VirtualSessionSetup.checklist.indices.toSet())
        val start=m.executeHuman(setup,m.humanReports(setup).single().id)
        val action=m.actions(start).first{(it.action as? GameAction.ReportEnergy)?.cardId==CardId("MEE","1")}
        val after=m.executeHuman(start,action.id)
        assertEquals(CardId("MEE","1"),after.state.human.active!!.energies.single().cardId)
        assertEquals(after,store.sessions().single())
        val undone=m.undo(after)
        assertEquals(start.state.human,undone.state.human)
        assertEquals(start.state.effectKnowledge,undone.state.effectKnowledge)
        PlayerId.entries.forEach{CardAccounting.requireComplete(undone.state,it)}
    }

}
