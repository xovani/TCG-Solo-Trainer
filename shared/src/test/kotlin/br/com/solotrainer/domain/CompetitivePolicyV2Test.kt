package br.com.solotrainer.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class CompetitivePolicyV2Test {
 private val mega=CardId("MEG","77")
 private val basic=CardId("MEG","76")
 private val energy=CardId("SVE","6")
 private val power=CardId("MEG","124")
 private val engine=SelectedRulesEngine({1L},{java.util.UUID.randomUUID().toString()})
 private fun deck()=Deck("competitive-fixture","Teste isolado",listOf(DeckEntry(CardCatalog.find(mega)!!,3),DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(power)!!,4),DeckEntry(CardCatalog.find(energy)!!,49)))
 private fun state():GameState {
  val entries=deck().entries
  return GameState("competitive-v2-test",
   PlayerBoard(PokemonInPlay("human",mega,0,evolutionStack=listOf(basic)),listOf(PokemonInPlay("human-bench",basic,0)),knownDeckCount=45,handCount=6),
   PlayerBoard(PokemonInPlay("bot",mega,0,evolutionStack=listOf(basic),energies=listOf(AttachedEnergy("f1",energy))),prizesRemaining=3,knownDeckCount=50,handCount=4),
   listOf(energy,power,power,power),TurnState(3,PlayerId.BOT,drawPending=false),ruleset=CardCatalog.REAL_RULESET,
   humanHandCountKnown=true,humanDeckEntries=entries,botDeckEntries=entries)
 }
 private fun request(s:GameState,level:Difficulty=Difficulty.COMPETITIVE,version:Int=2,budget:BotSearchBudget=BotSearchBudget(2048,500,8))=
  BotDecisionRequest(BotViewProjector.project(s),engine.legalActions(s,PlayerId.BOT),level,strategy=BotStrategyConfig.forDeck(deck()),budget=budget,policyVersion=version)
 private fun decide(r:BotDecisionRequest)=runBlocking { KotlinStrategicBot(D6(Random(71)),{0L}).decide(r) as BotDecisionResult.Selected }.explanation
 @Test fun intermediatePreservesOldCompetitiveAndSessionsPinPolicyVersion() {
  val s=state()
  val old=decide(request(s,version=1))
  val intermediate=decide(request(s,Difficulty.INTERMEDIATE))
  assertEquals(old.actionId,intermediate.actionId);assertEquals(old.score,intermediate.score)
  assertEquals(old.diceRolls,intermediate.diceRolls);assertEquals(old.searchedNodes,intermediate.searchedNodes)
  val a=TrainingSession(s,deck(),deck(),Difficulty.COMPETITIVE,1,1)
  assertEquals(1,Json.decodeFromString<TrainingSession>(Json.encodeToString(a)).botPolicyVersion)
  val fresh=MatchSeriesRules.configure(a,MatchFormat.MD3)
  assertEquals(2,fresh.botPolicyVersion)
  assertEquals(fresh,SessionTransfer.decode(SessionTransfer.encode(fresh)))
  val won=MatchSeriesRules.reconcile(fresh.copy(botPolicyVersion=1,state=s.copy(result=GameResult(PlayerId.BOT,"Teste"))),2)
  val next=MatchSeriesRules.next(won,fresh.copy(state=s.copy(id="next")))
  assertEquals(1,next.botPolicyVersion)
  assertEquals(1,SessionSetup.undo(fresh.copy(undo=listOf(s),botPolicyVersion=1),3).botPolicyVersion)
 }
 @Test fun competitivePlansEnergyAndThreeBoostsBeforeWinningAttackLegally() {
  var s=state();val original=s
  var foundPlan=false
  repeat(7) {
   if((s.pendingPrizeClaims[PlayerId.BOT] ?: 0)>=3 || s.result?.winner==PlayerId.BOT)return@repeat
   val r=request(s,budget=BotSearchBudget());val before=Json.encodeToString(s);val chosen=decide(r)
   assertEquals(before,Json.encodeToString(s));assertTrue(chosen.searchedNodes<=r.budget.maxNodes)
   if(chosen.reason.contains("sequência legal"))foundPlan=true
   val action=r.legalActions.single{it.id==chosen.actionId}.action
   s=(engine.apply(s,action) as ApplyResult.Applied).state
   PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(s,it).total)}
  }
  assertTrue("Deve identificar o fechamento com Energias e bônus, sem atacar cedo: "+s,foundPlan)
  assertTrue((s.pendingPrizeClaims[PlayerId.BOT] ?: 0)>=3 || s.result?.winner==PlayerId.BOT)
  assertEquals(0,original.powerBonus);assertEquals(4,original.botPrivateHand.size)
 }
 @Test fun hiddenZonesChanceUnsupportedEffectsAndLargeActionBudgetsStaySafe()=runBlocking {
  val s=state();val hidden=s.copy(virtualBot=VirtualBotZones(listOf(power,energy),listOf(mega),123))
  val other=hidden.copy(virtualBot=VirtualBotZones(listOf(energy,power),listOf(basic),999),events=listOf(GameEvent("private",1,1,InformationOrigin.UNKNOWN,"secret")))
  assertEquals(BotViewProjector.project(hidden),BotViewProjector.project(other))
  assertEquals(decide(request(hidden)).actionId,decide(request(other)).actionId)
  val pending=s.copy(effects=listOf(EffectStep("gust",PlayerId.BOT)))
  assertNotNull(BotViewProjector.project(pending).tacticalEffects)
  val blocked=pending.copy(effects=listOf(EffectStep("search",PlayerId.BOT,chosen=listOf(power))))
  assertNull(BotViewProjector.project(blocked).tacticalEffects)
  val queue=pending.copy(effects=listOf(EffectStep("gust",PlayerId.BOT,ordered=listOf(power))))
  assertNull(BotViewProjector.project(queue).tacticalEffects)
  val reserveIds=listOf(basic,basic,basic,CardId("MEG","75"),CardId("MEG","74"))
  val manyEntries=listOf(DeckEntry(CardCatalog.find(mega)!!,3),DeckEntry(CardCatalog.find(basic)!!,4),
   DeckEntry(CardCatalog.find(power)!!,4),DeckEntry(CardCatalog.find(CardId("MEG","75"))!!,1),
   DeckEntry(CardCatalog.find(CardId("MEG","74"))!!,1),DeckEntry(CardCatalog.find(energy)!!,47))
  val many=s.copy(botPrivateHand=List(42){energy},botDeckEntries=manyEntries,
   bot=s.bot.copy(knownDeckCount=7,handCount=42,bench=reserveIds.mapIndexed{i,id->PokemonInPlay("reserve-$i",id,0)}))
  assertEquals(60,CardAccounting.count(many,PlayerId.BOT).total)
  val r=request(many,budget=BotSearchBudget(32,20,4));assertTrue(r.legalActions.size>100)
  val start=System.nanoTime();val decision=decide(r)
  assertTrue(r.legalActions.any{it.id==decision.actionId});assertTrue(decision.searchedNodes<=32)
  assertTrue((System.nanoTime()-start)/1_000_000<2000)
  assertEquals(decision,decide(r))
  val measuredStart=System.nanoTime()
  val realTime=KotlinStrategicBot(D6(Random(71))).decide(r) as BotDecisionResult.Selected
  assertTrue(r.legalActions.any{it.id==realTime.explanation.actionId})
  assertTrue(realTime.explanation.searchedNodes<=32)
  assertTrue((System.nanoTime()-measuredStart)/1_000_000<2000)
  assertTrue(KotlinStrategicBot().decide(r.copy(legalActions=emptyList())) is BotDecisionResult.Unavailable)
  assertTrue(KotlinStrategicBot().decide(r.copy(policyVersion=99)) is BotDecisionResult.Unavailable)
  val coin=s.copy(effects=listOf(EffectStep("coin",PlayerId.BOT,sourceId="nov:hammer")))
  val cr=request(coin)
  assertEquals(decide(cr.copy(policyVersion=1)).actionId,decide(cr).actionId)
 }
}
