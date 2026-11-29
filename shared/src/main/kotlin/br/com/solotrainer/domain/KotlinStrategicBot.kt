package br.com.solotrainer.domain

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Policy version is session metadata; old games keep the frozen version-one evaluator. */
class KotlinStrategicBot(private val dice:D6=D6(),private val nanoTime:()->Long=System::nanoTime):BotDecisionProvider {
 override suspend fun decide(request:BotDecisionRequest):BotDecisionResult {
  if(request.policyVersion !in 1..2)return BotDecisionResult.Unavailable("Versão de estratégia incompatível.")
  if(request.view.effectKnowledge?.usable==false)return BotDecisionResult.Unavailable("Conhecimento fixado incompatível.")
  val native=LegacyStrategicBot(dice,nanoTime,request.view.effectKnowledge?.lookup ?: LiveCardLookup)
  if(request.policyVersion==1 || request.difficulty==Difficulty.APPRENTICE || request.view.demonstrated)
   return native.decide(request)
  if(request.difficulty==Difficulty.INTERMEDIATE) {
   val old=native.decide(request.copy(difficulty=Difficulty.COMPETITIVE))
   return if(old is BotDecisionResult.Selected)old.copy(explanation=old.explanation.copy(
    reason=old.explanation.reason.replaceFirst("Competitivo:","Intermediário:"))) else old
  }
  // A coin remains chance. Unknown/incomplete continuation context uses the existing safe policy.
  if(request.view.effectKind=="coin" || request.view.effectKind!=null && request.view.tacticalEffects==null)
   return native.decide(request)
  val start=nanoTime()
  val baseBudget=BotSearchBudget(maxOf(1,request.budget.maxNodes/4),maxOf(1,request.budget.maxMillis/4),request.budget.beamWidth)
  val fallback=native.decide(request.copy(budget=baseBudget))
  if(fallback !is BotDecisionResult.Selected)return fallback
  return CompetitiveTurnPlanner(native,nanoTime,start).choose(request,fallback)
 }
}

/** Only complete public, deterministic continuations; never expose search/peek identities or deck order. */
internal object TacticalBotProjection {
 private val safe=setOf("gust","switch","counters","discard","attach-hand","attach-discard","recover","return","candy","rocket-giovanni")
 fun effects(s:GameState):List<EffectStep>? {
  val publicIds=(RulesSupport.inPlay(s.human)+RulesSupport.inPlay(s.bot)).map{it.instanceId}.toSet()
  return s.effects.takeIf{it.size<=32 && it.all{step->step.player==PlayerId.BOT && step.kind in safe &&
   step.chosen.isEmpty() && step.ordered.isEmpty() && step.targets.all{target->target in publicIds}}}?.toList()
 }
 fun safe(s:GameState)=effects(s)!=null
}

/** Archetype hints are inferred from implemented mechanics, never from a deck's marketing name. */
internal object StrategicDeckPlan {
 fun identify(cards:List<CardDefinition>):String?=when {
  cards.any{c->c.attacks.any{it.effect=="phantom"}}->"spread"
  cards.any{it.ability=="power-saver"}->"rocket"
  cards.any{c->c.attacks.any{it.effect=="powerful-hand"}}->"hand"
  cards.any{c->c.attacks.any{it.effect=="night-joker"}}->"copy"
  cards.any{c->c.attacks.any{it.effect=="aura"}}->"fighting"
  cards.any{it.type==EnergyType.GRASS && it.stage==2}->"grass"
  else->null
 }
}

private class CompetitiveTurnPlanner(val native:LegacyStrategicBot,val time:()->Long,val start:Long) {
 private data class Node(val root:LegalAction,val state:GameState,val value:Int,val length:Int,val spent:Int,val win:Boolean)
 private var nodes=0
 private var limited=false
 private fun take(r:BotDecisionRequest):Boolean {
  if(nodes>=r.budget.maxNodes || (time()-start)/1_000_000>=r.budget.maxMillis){limited=true;return false}
  nodes++;return true
 }
 private fun lookup(r:BotDecisionRequest)=r.view.effectKnowledge?.lookup ?: LiveCardLookup
 private fun priority(a:GameAction,c:CardLookup):Int=when(a) {
  is GameAction.Attack->0
  is GameAction.AttachEnergy,is GameAction.Evolve,is GameAction.Promote->1
  is GameAction.PlayTrainer->if(c.find(a.cardId)?.effect in setOf("power","gust","candy","switch","gravity"))1 else 4
  is GameAction.ResolveEffect->1
  is GameAction.UseAbility,is GameAction.Retreat->2
  GameAction.EndTurn->9
  else->3
 }
 private fun key(s:GameState,a:GameAction):String=when(a) {
  is GameAction.PlayTrainer->"trainer:${a.cardId}:${a.targetId}"
  is GameAction.AttachEnergy->"energy:${a.handInstanceId.toIntOrNull()?.let{s.botPrivateHand.getOrNull(it)}}:${a.pokemonId}"
  is GameAction.PlayBasic->"basic:${a.handInstanceId.toIntOrNull()?.let{s.botPrivateHand.getOrNull(it)}}"
  else->a.toString()
 }
 private fun cost(a:GameAction,c:CardLookup):Int=when(a) {
  is GameAction.PlayTrainer->if(c.find(a.cardId)?.aceSpec==true)35 else 4
  is GameAction.Retreat->a.energyIds.size*9+2
  else->1
 }
 private fun canExpand(s:GameState)=s.result==null && s.actingPlayer==PlayerId.BOT && s.prizesDue==0 &&
  !s.turn.drawPending && !s.betweenTurns && s.pendingEffectDraws==0 && TacticalBotProjection.safe(s)
 private fun profile(s:GameState,r:BotDecisionRequest):Int {
  val c=lookup(r);val own=RulesSupport.inPlay(s.bot)
  return when(r.strategy.deckPlan ?: StrategicDeckPlan.identify(own.mapNotNull{c.find(it.cardId)}+s.botPrivateHand.mapNotNull{c.find(it)})) {
   "hand"->s.botPrivateHand.size*12
   "rocket"->minOf(4,own.count{RulesSupport.rocket(it.cardId,c)})*18
   "copy"->s.bot.active?.let{RulesSupport.attacks(s,PlayerId.BOT,it).map{a->a.id}.distinct().size.coerceAtMost(8)*6} ?: 0
   "fighting"->s.bot.bench.sumOf{RulesSupport.effectiveEnergyUnits(s,PlayerId.BOT,it).coerceAtMost(3)*4}
   "grass"->own.sumOf{RulesSupport.effectiveEnergyUnits(s,PlayerId.BOT,it).coerceAtMost(6)*4}
   "spread"->s.human.bench.count{p->val hp=RulesSupport.effectiveHp(s,p);p.damage>0 && hp-p.damage in 1..60}*16
   else->0
  }
 }
 /** Threats already powered on the public board; no guessed hand, draw, gust or free retreat. */
 private fun publicReplyRisk(s:GameState,r:BotDecisionRequest):Int {
  val target=s.bot.active ?: return 0;val c=lookup(r)
  if(target.damage>=RulesSupport.effectiveHp(s,target))return 0
  val candidates=if(s.human.active==null)s.human.bench else listOfNotNull(s.human.active)
  val reply=s.copy(turn=s.turn.copy(actor=PlayerId.HUMAN,number=s.turn.number+if(s.turn.actor==PlayerId.BOT)1 else 0),powerBonus=0)
  val dangerous=candidates.any{native.readyDamage(reply,PlayerId.HUMAN,it,target)>=RulesSupport.effectiveHp(s,target)-target.damage}
  if(!dangerous)return 0
  val prizes=c.find(target.cardId)?.prizeValue ?: 1
  return (if(prizes>=s.human.prizesRemaining)6000 else prizes*55)*r.strategy.riskAversion/100
 }
 private fun evaluation(s:GameState,r:BotDecisionRequest):Int =
  native.position(s,r.strategy)+profile(s,r)-publicReplyRisk(s,r)
 suspend fun choose(r:BotDecisionRequest,fallback:BotDecisionResult.Selected):BotDecisionResult {
  nodes=fallback.explanation.searchedNodes
  var instance=0
  val engine=SelectedRulesEngine({0L},{"tactical-${instance++}"})
  val initial=native.projection(r.view).copy(effects=r.view.tacticalEffects.orEmpty(),
   pendingPrizeClaims=r.view.pendingPrizeClaims,legacyPrizeUsed=r.view.legacyPrizeUsed)
  val c=lookup(r);val baseline=evaluation(initial,r)
  val fallbackAction=r.legalActions.single{it.id==fallback.explanation.actionId}
  val rankLimit=maxOf(1,r.budget.maxNodes/4)
  fun estimate(s:GameState,a:LegalAction):Int=try {
   native.immediate(BotViewProjector.project(s),s,a.action,r).first
  }catch(_:NoSuchElementException){0}catch(_:IllegalArgumentException){0}
  val roots=r.legalActions.sortedWith(compareBy<LegalAction>{if(it.id==fallbackAction.id)-1 else priority(it.action,c)}.thenBy{it.id})
   .distinctBy{key(initial,it.action)}.take(rankLimit)
  val ranked=mutableListOf<Pair<LegalAction,Int>>()
  for(a in roots){currentCoroutineContext().ensureActive();if(!take(r))break;ranked+=a to estimate(initial,a)}
  val beam=r.budget.beamWidth
  val selected=(listOf(fallbackAction)+ranked.sortedByDescending{it.second}.map{it.first}).distinctBy{it.id}.take(beam)
  fun apply(s:GameState,a:GameAction):GameState?=try{native.simulate(engine,s,a)}catch(_:NoSuchElementException){null}
  fun node(root:LegalAction,s:GameState,length:Int,spent:Int):Node {
   val absolute=native.position(s,r.strategy)
   val win=absolute>=40000 && (s.result?.winner==PlayerId.BOT || s.effects.isEmpty())
   val value=when {win->1_000_000-spent-length;absolute<=-40000->-1_000_000
    else->evaluation(s,r)-baseline+estimate(initial,root)/2-spent-length*2}
   return Node(root,s,value,length,spent,win)
  }
  var frontier=mutableListOf<Node>()
  for(root in selected){if(!take(r))break;val after=apply(initial,root.action) ?: continue
   frontier+=node(root,after,1,cost(root.action,c))}
  var best=frontier.maxByOrNull{it.value}
  for(depth in 2..8) {
   if(limited || frontier.isEmpty() || best?.win==true)break
   val next=mutableListOf<Node>()
   for(parent in frontier.sortedByDescending{it.value}.take(beam)) {
    currentCoroutineContext().ensureActive()
    if(!canExpand(parent.state))continue
    val scored=mutableListOf<Pair<LegalAction,Int>>()
    for(option in engine.legalActions(parent.state,PlayerId.BOT).sortedBy{priority(it.action,c)}
     .distinctBy{key(parent.state,it.action)}.take(beam*3)) {
     if(!take(r))break
     scored+=option to estimate(parent.state,option)
    }
    val options=scored.sortedByDescending{it.second}.take(beam).map{it.first}
    for(option in options){if(!take(r))break
     val after=apply(parent.state,option.action) ?: continue
     next+=node(parent.root,after,depth,parent.spent+cost(option.action,c))}
    if(limited)break
   }
   next.maxByOrNull{it.value}?.let{if(best==null || it.value>best!!.value)best=it}
   frontier=next.filter{canExpand(it.state)}.sortedByDescending{it.value}.take(beam).toMutableList()
  }
  val chosen=best ?: return fallback.copy(explanation=fallback.explanation.copy(budgetLimited=true,searchedNodes=nodes))
  val reason=if(chosen.win)"Encontrei uma sequência legal de até ${chosen.length} ações que assegura os Prêmios necessários ou encerra o campo adversário, sem prever compras."
   else "Comparei sequências legais, Prêmios, recursos, preparação do deck e ameaças já visíveis; não conheço a mão nem as próximas compras do jogador."
  return BotDecisionResult.Selected(DecisionExplanation(chosen.root.id,"Competitivo: $reason ${chosen.root.instruction}"+
   if(limited)" Planejamento limitado pelo orçamento de cálculo." else "",score=chosen.value,searchedNodes=nodes,budgetLimited=limited))
 }
}
