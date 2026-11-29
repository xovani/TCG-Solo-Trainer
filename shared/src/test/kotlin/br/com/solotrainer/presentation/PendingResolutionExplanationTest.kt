package br.com.solotrainer.presentation

import br.com.solotrainer.domain.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class PendingResolutionExplanationTest {
 private val judge=CardId("POR","76")
 private val basic=CardId("MEG","76")
 private val energy=CardId("SVE","6")
 private val helmet=CardId("TWM","158")
 private val mega=CardId("MEG","77")
 private val engine=SelectedRulesEngine({1L},{java.util.UUID.randomUUID().toString()})
 private fun name(id:CardId)=when(id){judge->"Juiz";helmet->"Capacete da Sorte";CardId("TWM","129")->"Drakloak";mega->"Mega Lucario ex";else->"CARTA PRIVADA"}
 private fun fixture():TrainingSession {
  val entries=listOf(DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(judge)!!,2),DeckEntry(CardCatalog.find(CardId("MEG","131"))!!,2),DeckEntry(CardCatalog.find(energy)!!,52))
  val deck=Deck("why-deck","Teste isolado",entries)
  val s=GameState("why-test",PlayerBoard(PokemonInPlay("human",basic,0),knownDeckCount=47,handCount=6),
   PlayerBoard(PokemonInPlay("bot",basic,0),knownDeckCount=47,handCount=6),listOf(judge)+List(5){energy},
   TurnState(3,PlayerId.BOT,PlayerId.BOT,drawPending=false),ruleset=CardCatalog.REAL_RULESET,
   humanHandCountKnown=true,humanDeckEntries=entries,botDeckEntries=entries)
  return TrainingSession(s,deck,deck,Difficulty.COMPETITIVE,1,1)
 }
 private fun apply(s:TrainingSession,a:GameAction,root:Boolean=false):TrainingSession {
  val input=if(root)s.state.copy(botDecisionHistory=s.state.botDecisionHistory+BotDecisionRecord.from(s.state.turn.number,a)) else s.state
  val result=engine.apply(input,a);assertTrue(result.toString(),result is ApplyResult.Applied)
  return SessionSetup.commit(s,(result as ApplyResult.Applied).state,s.updatedAt+1)
 }
 @Test fun judgeExplainsRemainingDrawAndSurvivesSerializationAndUndo() {
  var s=fixture()
  val play=engine.legalActions(s.state,PlayerId.BOT).single{(it.action as? GameAction.PlayTrainer)?.cardId==judge}
  s=apply(s,play.action,true)
  repeat(4){s=apply(s,GameAction.RecordDraw(energy))}
  assertEquals(PlayerId.HUMAN,s.state.effects.first().player)
  assertEquals("Compre 4 cartas porque o BOT jogou Juiz.",PendingResolutionExplanation.text(s,::name))
  val loaded=SessionTransfer.decode(SessionTransfer.encode(s))
  assertEquals(PendingResolutionExplanation.text(s,::name),PendingResolutionExplanation.text(loaded,::name))
  s=apply(loaded,GameAction.RecordDraw(null))
  assertEquals("Compre 3 cartas porque o BOT jogou Juiz.",PendingResolutionExplanation.text(s,::name))
  val restored=SessionSetup.undo(s,20)
  assertEquals("Compre 4 cartas porque o BOT jogou Juiz.",PendingResolutionExplanation.text(restored,::name))
  PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(s.state,it).total)}
 }
 @Test fun pokemonAbilityAndReactiveToolHaveTheirOwnPublicCause() {
  val start=fixture();val drak=CardId("TWM","129");val dreepy=CardId("TWM","128")
  val abilityEntries=listOf(DeckEntry(CardCatalog.find(drak)!!,4),DeckEntry(CardCatalog.find(dreepy)!!,4),
   DeckEntry(CardCatalog.find(judge)!!,2),DeckEntry(CardCatalog.find(CardId("MEG","131"))!!,2),DeckEntry(CardCatalog.find(energy)!!,48))
  val abilityDeck=Deck("ability-deck","Teste isolado",abilityEntries)
  val abilityState=start.state.copy(human=start.state.human.copy(active=PokemonInPlay("human",dreepy,0)),
   bot=start.state.bot.copy(active=PokemonInPlay("drak",drak,0,evolutionStack=listOf(dreepy)),knownDeckCount=46),
   humanDeckEntries=abilityEntries,botDeckEntries=abilityEntries)
  val used=apply(start.copy(state=abilityState,humanDeck=abilityDeck,botDeck=abilityDeck),GameAction.UseAbility("drak"),true)
  PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(used.state,it).total)}
  val reason=PendingResolutionExplanation.text(used,::name)!!
  assertTrue(reason,reason.contains("habilidade de Drakloak"));assertFalse(reason,reason.contains("CARTA PRIVADA"))
  val entries=listOf(DeckEntry(CardCatalog.find(mega)!!,3),DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(helmet)!!,2),DeckEntry(CardCatalog.find(judge)!!,1),DeckEntry(CardCatalog.find(CardId("MEG","131"))!!,2),DeckEntry(CardCatalog.find(energy)!!,48))
  val deck=Deck("helmet-deck","Teste isolado",entries)
  var s=start.copy(humanDeck=deck,botDeck=deck,state=start.state.copy(
   human=PlayerBoard(PokemonInPlay("human",mega,0,evolutionStack=listOf(basic),tool=helmet),knownDeckCount=45,handCount=6),
   bot=PlayerBoard(PokemonInPlay("bot",mega,0,evolutionStack=listOf(basic),energies=listOf(AttachedEnergy("f",energy))),knownDeckCount=45,handCount=6),
   botPrivateHand=List(6){energy},humanDeckEntries=entries,botDeckEntries=entries))
  val attack=engine.legalActions(s.state,PlayerId.BOT).single{(it.action as? GameAction.Attack)?.attackId=="aura-jab"}
  s=apply(s,attack.action,true)
  repeat(4){if(s.state.effects.firstOrNull()?.player==PlayerId.BOT){
   val finish=engine.legalActions(s.state,PlayerId.BOT).single{it.action==GameAction.ResolveEffect(option="finish")}
   s=apply(s,finish.action)
  }}
  assertEquals("draw",s.state.effects.first().kind);assertEquals(PlayerId.HUMAN,s.state.effects.first().player)
  val tool=PendingResolutionExplanation.text(s,::name)!!
  assertTrue(tool,tool.contains("Compre 2 cartas"));assertTrue(tool,tool.contains("Capacete da Sorte"));assertTrue(tool,tool.contains("seu Pokémon"))
  PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(s.state,it).total)}
 }
 @Test fun missingProvenanceNeverGuessesAndExplanationCannotChangeStateOrLeakCards() {
  val start=fixture();val s=start.copy(state=start.state.copy(effects=listOf(EffectStep("draw",PlayerId.HUMAN,1)),
   publicTrainerPlays=listOf(PublicItemPlay(PlayerId.BOT,3,judge)),events=listOf(GameEvent("fake",3,1,InformationOrigin.USER_REPORTED,"Treinador Juiz. CARTA PRIVADA"))))
  val before=Json.encodeToString(s)
  assertEquals("Compre 1 carta para concluir o efeito pendente.",PendingResolutionExplanation.text(s,::name))
  assertEquals(before,Json.encodeToString(s))
  val hidden=s.copy(state=s.state.copy(virtualBot=VirtualBotZones(listOf(energy,judge),listOf(judge),999)))
  assertEquals(PendingResolutionExplanation.text(s,::name),PendingResolutionExplanation.text(hidden,::name))
  assertNull(PendingResolutionExplanation.text(start,::name))
  assertNull(PendingResolutionExplanation.text(s.copy(botAcknowledgement="Resumo"),::name))
  assertNull(PendingResolutionExplanation.text(s.copy(state=s.state.copy(result=GameResult(PlayerId.HUMAN,"Fim"))),::name))
 }
}
