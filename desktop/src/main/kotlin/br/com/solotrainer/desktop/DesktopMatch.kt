package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import br.com.solotrainer.domain.effects.KnowledgeCardResolver
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.ensureActive

/** Platform orchestration only. Card effects and BOT policy are exclusively in :shared. */
class DesktopMatch(private val store:DesktopStore,
    private val provider:BotDecisionProvider=KotlinStrategicBot(),
    private val clock:()->Long=System::currentTimeMillis,
    private val random:Random=Random.Default) {
    private val engine=SelectedRulesEngine(clock) { UUID.randomUUID().toString() }
    private val benchPositions=DesktopBenchPositions(store)
    private val matchClockRuntime=MatchClockRuntime()
    private var clockVisible=false
    internal fun clockPreview(s:TrainingSession)=matchClockRuntime.preview(s)
    internal fun clockDeadline(s:TrainingSession)=MatchSeriesRules.deadlineReached(s,matchClockRuntime.preview(s))
    internal fun checkMatchTime(s:TrainingSession)=if(clockDeadline(s))update(s,s) else s
    internal fun clockVisible(s:TrainingSession,enabled:Boolean):TrainingSession {
        val timed=update(s,s)
        clockVisible=enabled;matchClockRuntime.active(timed,enabled)
        return timed
    }
    internal fun benchLayout(state:GameState)=benchPositions.read(state)
    internal fun benchSlots(state:GameState,side:PlayerId):List<PokemonInPlay?> {
        val board=state.board(side);val slots=benchLayout(state).side(side)
        val count=maxOf(5,RulesSupport.benchLimit(state,side),(slots.values.maxOrNull() ?: -1)+1)
        val bySlot=board.bench.associateBy{slots.getValue(it.instanceId)}
        return List(count){bySlot[it]}
    }
    internal fun target(state:GameState,id:String)=desktopActionTarget(state,id,::name,benchLayout(state))
    val library=DesktopGameData.loadLibrary()
    val identities=library.references.associateBy { catalogKey(it.id) }
    private val localizer=CardTextLocalizer(identities,CardLanguage.PORTUGUESE)
    fun name(id:CardId)=identities[catalogKey(id)]?.portuguese?.name ?: CardCatalog.label(id)
    fun details(id:CardId)=identities[catalogKey(id)]?.portuguese?.lines.orEmpty().map(localizer::text).joinToString("\n").ifBlank { "Texto de referência indisponível para esta impressão." }
    fun text(value:String)=localizer.text(value).replace("Declaro possuir e ligar ","Ligar ").replace("Declaro possuir ","Jogar ").replace("Declaro ","")
    internal val knowledgeLibrary=DesktopKnowledge(store,identities)
    fun resolve(deck:Deck)=KnowledgeCardResolver.resolve(deck,identities,knowledgeLibrary.current())
    fun ready(deck:Deck)=runCatching {val d=resolve(deck);SessionEffectKnowledge.capture(listOf(d),identities).lookup.supports(d)}.getOrDefault(false)
    fun opening(bot:Deck,seed:Long):VirtualSessionSetup.Opening {val d=resolve(bot);return VirtualSessionSetup.opening(d,seed,SessionEffectKnowledge.capture(listOf(d),identities))}
    fun create(human:Deck,bot:Deck,difficulty:Difficulty,first:PlayerId,active:CardId,bench:List<CardId>,
        opening:VirtualSessionSetup.Opening,mode:TrainingMode,checked:Set<Int>,humanMulligans:Int=0,humanExtra:Int=0,hidden:Boolean=false,format:MatchFormat=MatchFormat.MD1,seriesSource:TrainingSession?=null):TrainingSession {
        require(mode!=TrainingMode.SOLO_GUIDED)
        val knowledge=SessionEffectKnowledge.capture(listOf(resolve(human),resolve(bot)),identities,opening.knowledge)
        val s=VirtualSessionSetup.create(UUID.randomUUID().toString(),resolve(human),resolve(bot),difficulty,first,active,bench,opening,checked,clock(),humanMulligans,humanExtra,knowledge)
            .copy(botDeckHidden=hidden,botVirtual=mode==TrainingMode.VIRTUAL,botAutopilot=true,botStrategy=BotStrategyConfig.forDeck(bot))
        return persist(MatchSeriesRules.configure(s.copy(state=engine.advanceVirtual(s.state)),format),seriesSource)
    }
    fun createGuided(human:Deck,bot:Deck,difficulty:Difficulty,first:PlayerId,humanActive:CardId,botActive:CardId,
        hand:List<CardId>,humanBench:List<CardId>,botBench:List<CardId>,checked:Set<Int>,format:MatchFormat=MatchFormat.MD1,seriesSource:TrainingSession?=null):TrainingSession = persist(MatchSeriesRules.configure(
        SoloGuidedTraining.create(UUID.randomUUID().toString(),human,bot,identities,difficulty,first,humanActive,botActive,hand,checked,clock(),0,0,0,0,humanBench,botBench),format),seriesSource)
    fun actions(s:TrainingSession):List<LegalAction> {
        val state=s.state
        if(state.result!=null || state.physicalBot!=null || s.botAcknowledgement!=null)return emptyList()
        val actor=state.actingPlayer
        val legal=engine.legalActions(state,actor)
        if(actor==PlayerId.BOT)return legal
        return (legal+engine.reportedHumanActions(state)).distinctBy { it.id }
    }
    /** Special physical reports are also validated by the motor, not inferred as card effects. */
    fun humanReports(s:TrainingSession):List<LegalAction> {
        val st=s.state
        if(st.physicalBot!=null || st.result!=null || s.botAcknowledgement!=null )return emptyList()
        if(st.effects.firstOrNull()?.kind=="training-reveal-hand") {
            val step=st.effects.first();return CardCatalog.cardsFor(st,PlayerId.HUMAN).filter { RulesSupport.remaining(st,PlayerId.HUMAN,it.id)>step.chosen.count { chosen->catalogKey(chosen)==catalogKey(it.id) } }.map { LegalAction("reveal:${catalogKey(it.id)}",GameAction.RecordPeek(it.id),"Revelar ${name(it.id)} da mão conforme exigido pela carta") }
        }
        if(st.actingPlayer!=PlayerId.HUMAN)return emptyList()
        val step=st.effects.firstOrNull()
        val reports=mutableListOf<LegalAction>()
        if(!st.humanHandCountKnown) return (0..60).map { LegalAction("hand-count:$it",GameAction.ReportHumanHandCount(it),"Mão: $it cartas") }
        if(st.prizesDue>0)reports+=LegalAction("human-prize",GameAction.TakePrize(null),"Peguei 1 Prêmio físico sem revelar a identidade")
        else if(step?.kind=="draw" || step==null && (st.turn.drawPending || st.pendingEffectDraws>0) && st.human.active!=null && !st.betweenTurns)
            reports+=LegalAction("human-draw",GameAction.RecordDraw(null),"Comprei 1 carta física sem revelar a identidade")
        if(step?.kind in setOf("four-slowking-top","four-explorers-look")) {
            CardCatalog.cardsFor(st,PlayerId.HUMAN).filter { RulesSupport.remaining(st,PlayerId.HUMAN,it.id)>step!!.chosen.count { chosen->catalogKey(chosen)==catalogKey(it.id) } }.forEach { card->reports+=LegalAction("peek:${catalogKey(card.id)}",GameAction.RecordPeek(card.id),"Revelar do topo: ${name(card.id)}") }
        }
        return reports
    }
    fun checkup(s:TrainingSession):Boolean=s.state.effects.isEmpty() && s.state.pendingEffectDraws==0 && s.state.betweenTurns && s.state.checkupPending && s.state.prizesDue==0 && PlayerId.entries.none { s.state.board(it).active==null && s.state.board(it).bench.isNotEmpty() }
    private fun applied(state:GameState,action:GameAction):GameState=when(val result=ConfirmedActionExecution.apply(engine,state,action)) {
        is ApplyResult.Applied->result.state
        is ApplyResult.Rejected->error(result.reason)
        is ApplyResult.PendingValidation->error(result.reason)
    }
    private fun audited(s:GameState,message:String)=s.copy(events=s.events+GameEvent(UUID.randomUUID().toString(),s.turn.number,clock(),InformationOrigin.ENGINE_VERIFIED,message))
    private fun coin(s:GameState,action:GameAction):Pair<GameState,GameAction> {
        if(action is GameAction.Attack && SpecialCondition.CONFUSED in s.board(s.actingPlayer).active?.conditions.orEmpty()) {
            val heads=random.nextBoolean()
            return audited(s,"Moeda virtual de Confusão: ${if(heads)"Cara" else "Coroa"}.") to action.copy(confusionHeads=heads)
        }
        if(action is GameAction.ResolveEffect && s.effects.firstOrNull()?.kind=="coin" && action.option in setOf("heads","tails")) {
            val heads=random.nextBoolean()
            return audited(s,"Moeda virtual do efeito: ${if(heads)"Cara" else "Coroa"}.") to action.copy(option=if(heads)"heads" else "tails")
        }
        return s to action
    }
    fun executeHuman(s:TrainingSession,actionId:String):TrainingSession {
        if(clockDeadline(s))return update(s,s)
        require((s.state.actingPlayer==PlayerId.HUMAN || s.state.effects.firstOrNull()?.kind=="training-reveal-hand") && s.botAcknowledgement==null)
        val legal=(actions(s)+humanReports(s)).singleOrNull { it.id==actionId } ?: error("A ação mudou; selecione novamente.")
        val (input,action)=coin(s.state,legal.action)
        return commit(s,applied(input,action))
    }
    /** One undoable UI batch, composed only of the engine's currently legal counter placements. */
    fun distributeCounters(s:TrainingSession,targetId:String,quantity:Int):TrainingSession {
        require(s.botAcknowledgement==null && s.state.actingPlayer==PlayerId.HUMAN && s.state.physicalBot==null && s.state.result==null)
        val step=s.state.effects.firstOrNull()
        require(step?.kind=="counters" && step.player==PlayerId.HUMAN && quantity in 1..minOf(60,step.count)) {"Quantidade inválida para esta distribuição."}
        var next=s.state
        repeat(quantity) {
            require(next.effects.firstOrNull()?.kind=="counters" && next.effects.first().player==PlayerId.HUMAN)
            val legal=engine.legalActions(next,PlayerId.HUMAN).singleOrNull{it.action==GameAction.ResolveEffect(targetId=targetId)}
                ?: error("O alvo mudou; nenhuma distribuição foi salva.")
            next=applied(next,legal.action)
        }
        return commit(s,next)
    }
    /** A complete distribution is validated and persisted once, with one undo entry. */
    fun distributeCounters(s:TrainingSession,amounts:Map<String,Int>):TrainingSession {
        require(s.botAcknowledgement==null && s.state.actingPlayer==PlayerId.HUMAN && s.state.physicalBot==null && s.state.result==null)
        val legalActions=actions(s)
        val choices=desktopCounterChoices(s.state,legalActions)
        require(choices.isNotEmpty())
        if(amounts.isEmpty()) {
            val finish=legalActions.singleOrNull{it.action==GameAction.ResolveEffect(option="finish")}
                ?: throw IllegalArgumentException("Distribua todos os marcadores antes de confirmar.")
            return executeHuman(s,finish.id)
        }
        require(validCounterDistribution(choices,amounts)){"Distribuição inválida; confira os alvos e a quantidade de marcadores."}
        if(!choices.first().repeatable) {
            val (target,quantity)=amounts.entries.single()
            return executeHuman(s,choices.single{it.targetId==target}.options.getValue(quantity).id)
        }
        val step=s.state.effects.first()
        require(step.player==PlayerId.HUMAN)
        var next=s.state
        amounts.forEach{(target,quantity)->repeat(quantity){
            require(next.effects.firstOrNull()?.kind=="counters" && next.effects.first().player==PlayerId.HUMAN)
            val legal=engine.legalActions(next,PlayerId.HUMAN).singleOrNull{it.action==GameAction.ResolveEffect(targetId=target)}
                ?: error("O alvo mudou; nenhuma distribuição foi salva.")
            next=applied(next,legal.action)
        }}
        return commit(s,next)
    }
    fun resolveCheckup(s:TrainingSession):TrainingSession {
        require(checkup(s) && s.botAcknowledgement==null)
        val coins=RulesSupport.checkupCoins(s.state).associateWith { random.nextBoolean() }
        return commit(s,applied(audited(s.state,"Moedas do Checape: "+coins.entries.joinToString { it.key+": "+if(it.value)"Cara" else "Coroa" }),GameAction.ResolveCheckup(coins)))
    }
    suspend fun propose(s:TrainingSession):TrainingSession {
        require(s.botAcknowledgement==null && s.state.actingPlayer==PlayerId.BOT && s.state.physicalBot==null)
        val legal=actions(s)
        require(legal.isNotEmpty()) { "Conclua a compra, promoção, revelação ou Checape pendente." }
        val result=provider.decide(BotDecisionRequest(BotViewProjector.project(s.state),legal,s.difficulty,s.state.botDecisionHistory.takeLast(32),s.botStrategy ?: BotStrategyConfig.forDeck(s.botDeck),policyVersion=s.botPolicyVersion))
        val explanation=(result as? BotDecisionResult.Selected)?.explanation ?: error((result as BotDecisionResult.Unavailable).reason)
        require(legal.count { it.id==explanation.actionId }==1) { "BOT retornou identificador ilegal; nenhuma alteração aplicada." }
        return update(s,s.copy(pendingBotChoice=PendingBotChoice(explanation.actionId,explanation),updatedAt=clock()))
    }
    fun confirm(s:TrainingSession,acknowledge:Boolean=s.botVirtual,narrate:Boolean=false):TrainingSession {
        if(clockDeadline(s))return update(s,s)
        require(s.botAcknowledgement==null && s.state.actingPlayer==PlayerId.BOT)
        val pending=requireNotNull(s.pendingBotChoice)
        val selected=actions(s).singleOrNull { it.id==pending.actionId } ?: error("Decisão desatualizada.")
        val (input,action)=coin(s.state,selected.action)
        val withHistory=input.copy(botDecisionHistory=(input.botDecisionHistory+BotDecisionRecord.from(input.turn.number,action)).takeLast(64))
        val next=applied(withHistory,action)
        val narration=if(narrate)(s.botTurnNarration+summaryLine(s.state,next,selected)).takeLast(128) else s.botTurnNarration
        return update(s,SessionSetup.commit(s,next,clock()).copy(botAcknowledgement=if(acknowledge)text(selected.instruction) else null,botTurnNarration=narration))
    }
    /** Scheduling only: the provider still receives only BotView and every move uses a legal actionId. */
    fun shouldRun(s:TrainingSession):Boolean = !s.botStepByStep && !s.botAutopilotPaused && s.botAcknowledgement==null &&
        s.state.result==null && s.state.physicalBot==null && s.state.virtualBot!=null && s.state.realRules &&
        s.state.pendingManualEffect==null && s.state.humanHandCountKnown && !AutomaticRules.mismatch(s.state) &&
        humanReports(s).isEmpty() && (s.state.actingPlayer==PlayerId.BOT || s.state.turn.actor==PlayerId.BOT && checkup(s))
    fun setFlow(s:TrainingSession,enabled:Boolean):TrainingSession {
        require(s.botAcknowledgement==null){"Confira o resumo antes de mudar a condução."}
        return update(s,s.copy(botStepByStep=!enabled,botAutopilot=enabled,botAutopilotPaused=false,updatedAt=clock()))
    }
    fun reload(id:String)=store.sessions().single{it.state.id==id}
    internal fun summaryLine(before:GameState,after:GameState,selected:LegalAction):String {
        val title=when(selected.action) {
            is GameAction.RecordPeek->"O BOT examinou cartas privadas conforme o efeito, sem revelar suas identidades."
            is GameAction.ResolveEffect->"O BOT resolveu uma etapa do efeito da carta."
            else->actionTitle(before,selected,this)+"."
        }
        val public=DesktopPublicActionHistory.describe(before,after,selected.action,before.cardLookup,benchLayout(before),nextBenchLayout(before,after,benchLayout(before)))
        return text(listOf(title,public).filter{it.isNotBlank()}.distinct().joinToString("\n"))
    }
    suspend fun runBotSegment(initial:TrainingSession,maxActions:Int=128):TrainingSession {
        if(clockDeadline(initial))return update(initial,initial)
        require(maxActions in 1..256 && shouldRun(initial)){"Condução automática indisponível neste estado."}
        var current=initial
        var count=0
        try {
            while(shouldRun(current) && count<maxActions) {
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val advanced=engine.advanceVirtual(current.state)
                if(advanced!=current.state)current=update(current,SessionSetup.commit(current,advanced,clock()).copy(botTurnNarration=current.botTurnNarration+"Compras e Prêmios virtuais pendentes resolvidos sem expor identidades privadas."))
                if(!shouldRun(current))break
                if(checkup(current)) {
                    val before=current.state
                    current=resolveCheckup(current)
                    val changes=text(DesktopPublicActionHistory.describe(before,current.state,GameAction.ResolveCheckup(emptyMap()),before.cardLookup,benchLayout(before),benchLayout(current.state)))
                    val line=listOf("Checape Pokémon concluído; moedas necessárias sorteadas pelo aplicativo.",changes).filter{it.isNotBlank()}.joinToString("\n")
                    current=update(current,current.copy(botTurnNarration=current.botTurnNarration+line))
                } else {
                    if(actions(current).isEmpty()) break
                    if(current.pendingBotChoice==null)current=propose(current)
                    current=confirm(current,acknowledge=false,narrate=true)
                }
                count++
            }
            val limit=count==maxActions && shouldRun(current)
            val stalled=shouldRun(current) && actions(current).isEmpty() && !checkup(current)
            val reason=when {
                stalled->"Condução pausada: não há ação legal para esta pendência. Confira o histórico antes de retomar."
                limit->"Condução pausada no limite de segurança; confira a mesa antes de retomar."
                current.state.result!=null->"Partida encerrada."
                current.state.turn.actor==PlayerId.HUMAN && current.state.effects.isEmpty() && !current.state.betweenTurns->"Turno do BOT concluído. Sua vez."
                else->"Interação necessária: confira as instruções e atualize sua mesa antes de continuar."
            }
            val summary="Resumo do BOT:\n"+current.botTurnNarration.mapIndexed{i,line->"${i+1}. $line"}.joinToString("\n\n")+"\n\n"+reason
            return update(current,current.copy(botAcknowledgement=summary,botTurnNarration=emptyList(),botAutopilotPaused=limit || stalled,updatedAt=clock()))
        }catch(e:kotlinx.coroutines.CancellationException){throw e}
        catch(e:Exception){
            val latest=reload(initial.state.id)
            update(latest,latest.copy(botAutopilotPaused=true,updatedAt=clock()))
            throw e
        }
    }
    fun acknowledge(s:TrainingSession):TrainingSession { require(s.botAcknowledgement!=null);return update(s,s.copy(botAcknowledgement=null,updatedAt=clock())) }
    fun undo(s:TrainingSession):TrainingSession {
        require(s.matchSeries?.nextSessionId==null){"A próxima partida da série já começou; o resultado anterior foi preservado."}
        return update(s,SessionSetup.undo(s,clock()),s.undo.lastOrNull()?.let(::benchLayout))
    }
    fun finish(s:TrainingSession,winner:PlayerId?=null)=update(s,SessionLifecycle.finish(s,winner,"Encerramento solicitado no Desktop.",clock()))
    fun randomEvent(s:TrainingSession,coin:Boolean):TrainingSession {
        require(s.state.result==null)
        if(coin && s.state.effects.firstOrNull()?.kind=="coin"){
            require(s.botAcknowledgement==null){"Confirme Ciente antes de resolver a moeda."}
            val legal=engine.legalActions(s.state,s.state.actingPlayer)
            val native=legal.singleOrNull{(it.action as? GameAction.ResolveEffect)?.option=="flip"}
                ?: legal.firstOrNull{(it.action as? GameAction.ResolveEffect)?.option=="heads"}
                ?: error("Não há lançamento legal para este efeito.")
            val (input,action)=this.coin(s.state,native.action)
            return commit(s,applied(input,action))
        }
        val result=if(coin)if(random.nextBoolean())"Cara" else "Coroa" else (random.nextInt(6)+1).toString()
        return commit(s,audited(s.state,(if(coin)"Moeda" else "D6")+" virtual: $result. Registro livre; não resolve automaticamente efeitos pendentes."))
    }
    fun remove(s:TrainingSession,player:PlayerId,instance:String,destination:TableCorrection.Destination):TrainingSession=commit(s,audited(TableCorrection.removePokemon(s.state,player,instance,destination),"Correção da mesa: Pokémon e anexos enviados para ${destination.label}."))
    fun physicalCandidates(s:TrainingSession)=SoloGuidedTraining.candidates(s.state,identities,s.difficulty)
    fun guidedPropose(s:TrainingSession,approved:Set<String>,obvious:Set<String>)=commit(s,SoloGuidedTraining.propose(s.state,identities,s.difficulty,approved,obvious,SoloGuidedPolicy()))
    fun guidedConfirm(s:TrainingSession)=commit(s,PhysicalTraining.confirm(s.state,identities,s.difficulty))
    fun guidedDraw(s:TrainingSession,id:CardId?)=commit(s,PhysicalTraining.draw(s.state,id))
    fun guidedAcknowledge(s:TrainingSession)=commit(s,PhysicalTraining.acknowledge(s.state,"Movimentos e contagens conferidos fisicamente."))
    fun guidedEnd(s:TrainingSession)=commit(s,PhysicalTraining.endHuman(s.state))
    fun guidedNext(s:TrainingSession)=commit(s,PhysicalTraining.nextTurn(s.state))
    fun guidedBoard(s:TrainingSession,player:PlayerId,board:PlayerBoard,hand:List<CardId>?):TrainingSession {
        val next=PhysicalTraining.updateBoard(s.state,player,board,hand)
        PlayerId.entries.forEach { CardAccounting.requireComplete(next,it) }
        return commit(s,audited(next,"Mesa física reconciliada pelo usuário; conservação das 60 cartas conferida."))
    }
    fun commit(s:TrainingSession,state:GameState):TrainingSession=update(s,SessionSetup.commit(s,state,clock()))
    private fun update(previous:TrainingSession,next:TrainingSession,restoredLayout:DesktopBenchLayout?=null):TrainingSession {
        val timed=MatchSeriesRules.reconcile(matchClockRuntime.checkpoint(previous,next),clock(),previous.state.turn.number)
        val before=benchLayout(previous.state)
        val after=restoredLayout ?: nextBenchLayout(previous.state,next.state,before)
        store.transaction {
            store.saveNext(previous,timed)
            benchPositions.write(previous.state,before)
            benchPositions.write(next.state,after)
        }
        matchClockRuntime.active(timed,clockVisible)
        return timed
    }
    fun persist(s:TrainingSession,seriesSource:TrainingSession?=null):TrainingSession {
        if(seriesSource==null){store.transaction{store.save(s);benchPositions.write(s.state,benchLayout(s.state))};return s}
        return store.transaction {
            val source=store.sessions().firstOrNull{it.state.id==seriesSource.state.id} ?: error("Série não encontrada.")
            val next=MatchSeriesRules.next(source,s)
            require(store.sessions().none{it.state.id==next.state.id})
            store.saveNext(source,source.copy(matchSeries=source.matchSeries!!.copy(nextSessionId=next.state.id)))
            store.save(next);benchPositions.write(next.state,DesktopBenchLayout.initial(next.state));next
        }
    }
}
