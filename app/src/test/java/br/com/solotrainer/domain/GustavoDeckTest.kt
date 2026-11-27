package br.com.solotrainer.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class GustavoDeckTest {
    private val json=Json
    private var serial=0
    private val engine=SelectedRulesEngine({1L},{"gustavo-${serial++}"})
    private fun id(set:String,n:Int)=CardId(set,n.toString())
    private fun library()=DeckLibrary.load{javaClass.getResourceAsStream("/$it")!!.bufferedReader().use{it.readText()}}
    private fun deck()=library().decks.single{it.id=="preset-mewtwo-rocket-gustavo-v1"}
    private fun state():GameState {
        val d=deck()
        return GameState("gustavo",PlayerBoard(PokemonInPlay("human",id("DRI",19),0),knownDeckCount=47,handCount=6),
            PlayerBoard(PokemonInPlay("bot",id("DRI",81),0),knownDeckCount=53),emptyList(),TurnState(3,PlayerId.HUMAN,drawPending=false),
            humanDeckEntries=d.entries,botDeckEntries=d.entries,ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true)
    }
    private fun balance(raw:GameState)=PlayerId.entries.fold(raw){s,p->val c=CardAccounting.count(s,p);s.withBoard(p,s.board(p).copy(knownDeckCount=60-c.table-c.hand!!))}
    private fun apply(s:GameState,a:GameAction):GameState {
        val result=engine.apply(s,a);assertTrue("$a => $result",result is ApplyResult.Applied)
        return (result as ApplyResult.Applied).state.also{n->PlayerId.entries.forEach{CardAccounting.requireComplete(n,it)}}
    }
    @Test fun originalAndPortugueseListsKeepAllSixtyExactPrintings() {
        val d=deck();val original=javaClass.getResourceAsStream("/decks/mewtwo-rocket-gustavo-original.txt")!!.bufferedReader().use{it.readText()}
        val imported=DeckImporter.parse(original)
        assertTrue(imported.issues.toString(),imported.issues.isEmpty())
        assertEquals(DeckLibrary.fingerprint(Deck("original","original",imported.entries)),DeckLibrary.fingerprint(d))
        assertEquals(60,d.total);assertEquals(24,d.entries.size)
        assertEquals(14,d.entries.filter{it.card.category==CardCategory.POKEMON}.sumOf{it.quantity})
        assertEquals(34,d.entries.filter{it.card.category==CardCategory.TRAINER}.sumOf{it.quantity})
        assertEquals(12,d.entries.filter{it.card.category==CardCategory.ENERGY}.sumOf{it.quantity})
        assertTrue(DeckValidator.validate(d).toString(),DeckValidator.validate(d).readyForValidatedGame)
        assertEquals(60,RulesCoverage.forDeck(d).implemented)
        val resolved=CardCatalog.resolve(Deck("original","original",imported.entries))
        assertTrue(DeckValidator.validate(resolved).toString(),DeckValidator.validate(resolved).readyForValidatedGame)
        assertNotEquals(DeckLibrary.fingerprint(library().decks.single{it.id=="preset-mewtwo-rocket-limitless-v1"}),DeckLibrary.fingerprint(d))
    }
    @Test fun fourNewPrintingsReuseEquivalentNativeDefinitionsAndAliases() {
        for((fresh,old) in listOf(id("PRE",102) to id("TWM",143),id("MEG",173) to id("SFA",61),id("PRE",117) to id("TEF",154),id("MEE",1) to id("MEE",9))){
            val a=CardCatalog.find(fresh)!!;val b=CardCatalog.find(old)!!
            assertEquals(b,a.copy(id=b.id,source=b.source))
            RocketGustavoCatalog.aliases.getValue(catalogKey(fresh)).forEach{name->assertTrue(name,CardCatalog.matchesName(a.copy(originalName=name)))}
        }
    }
    @Test fun maximumBeltAttachesAddsFiftyOnlyAgainstExAndKeepsAceSpecLimit() {
        val s=state();val n=apply(s,GameAction.PlayTrainer(id("PRE",117),"human"))
        assertEquals(id("PRE",117),n.human.active!!.tool)
        val attack=AttackDefinition("test","Teste",emptyList(),100)
        assertEquals(150,RulesSupport.attackDamage(n,PlayerId.HUMAN,attack,n.bot.active!!))
        val weakTarget=n.bot.active!!.copy(cardId=id("JTG",98))
        assertEquals(EnergyType.GRASS,CardCatalog.find(weakTarget.cardId)!!.weakness)
        assertEquals(300,RulesSupport.attackDamage(n.copy(bot=n.bot.copy(active=weakTarget)),PlayerId.HUMAN,attack,weakTarget))
        val ordinary=PokemonInPlay("ordinary",id("DRI",19),0)
        assertEquals(100,RulesSupport.attackDamage(n.copy(bot=n.bot.copy(active=ordinary)),PlayerId.HUMAN,attack,ordinary))
        val d=deck();val bad=d.copy(entries=d.entries.map{when(it.card.id){id("PRE",117)->it.copy(quantity=2);id("MEE",1)->it.copy(quantity=5);else->it}})
        assertEquals(60,bad.total)
        assertTrue(DeckValidator.validate(bad).errors.any{it.contains("ACE SPEC")})
    }
    @Test fun alternateNightStretcherRecoversBasicEnergyButNeverRocketSpecialEnergy() {
        val s=balance(state().copy(human=state().human.copy(discard=listOf(id("MEE",1),id("DRI",182),id("DRI",19)))))
        val n=apply(s,GameAction.PlayTrainer(id("MEG",173)))
        val choices=engine.legalActions(n,PlayerId.HUMAN).mapNotNull{it.action as? GameAction.ResolveEffect}
        assertTrue(choices.any{it.cardId==id("MEE",1)});assertTrue(choices.any{it.cardId==id("DRI",19)})
        assertFalse(choices.any{it.cardId==id("DRI",182)})
        val after=apply(n,choices.single{it.cardId==id("MEE",1)})
        assertTrue(after.effects.isEmpty());assertFalse(id("MEE",1) in after.human.discard)
        assertEquals(after,json.decodeFromString<GameState>(json.encodeToString(after)))
    }
    @Test fun bugCatchingSetUsesOnlyTopSevenGrassCardsAndLimitsSelectionToTwo() {
        val d=deck();val active=PokemonInPlay("bot",id("DRI",81),0);val item=id("PRE",102)
        val top=listOf(id("DRI",19),id("MEE",1),id("SVE",5),id("DRI",81),id("SVI",196),id("DRI",171),id("DRI",20))
        var remaining=d.entries.flatMap{e->List(e.quantity){e.card.id}}
        (listOf(active.cardId,item)+top).forEach{remaining=VirtualBot.remove(remaining,it)}
        val cards=top+remaining
        val s=state().copy(turn=TurnState(3,PlayerId.BOT,drawPending=false),bot=PlayerBoard(active,knownDeckCount=cards.size-6),botPrivateHand=listOf(item),virtualBot=VirtualBotZones(cards.dropLast(6),cards.takeLast(6),92))
        VirtualBot.validate(s)
        val play=engine.legalActions(s,PlayerId.BOT).single{(it.action as? GameAction.PlayTrainer)?.cardId==item}
        val n=apply(s,play.action)
        val choices=engine.legalActions(n,PlayerId.BOT).mapNotNull{(it.action as? GameAction.ResolveEffect)?.cardId}.toSet()
        assertEquals(setOf(id("DRI",19),id("MEE",1),id("DRI",20)),choices)
        val first=apply(n,engine.legalActions(n,PlayerId.BOT).single{(it.action as? GameAction.ResolveEffect)?.cardId==id("DRI",19)}.action)
        val resumed=json.decodeFromString<GameState>(json.encodeToString(first))
        val after=apply(resumed,engine.legalActions(resumed,PlayerId.BOT).single{(it.action as? GameAction.ResolveEffect)?.cardId==id("MEE",1)}.action)
        assertTrue(after.effects.isEmpty());assertEquals(2,after.botPrivateHand.size)
        assertEquals(setOf(id("DRI",19),id("MEE",1)),after.botPrivateHand.toSet());VirtualBot.validate(after)
    }
    @Test fun allBotDifficultiesUseLegalActionsWithFrozenKnowledgeAndPortableSnapshots()=runBlocking {
        val contents=library();val d=deck();val knowledge=SessionEffectKnowledge.capture(listOf(d),contents.references.associateBy{catalogKey(it.id)})
        for(level in Difficulty.entries){
            val opening=VirtualSessionSetup.opening(d,37,knowledge)
            val session=VirtualSessionSetup.create("gustavo-$level",d,d,level,PlayerId.BOT,id("DRI",19),emptyList(),opening,VirtualSessionSetup.checklist.indices.toSet(),1,knowledge=knowledge)
            val state=engine.advanceVirtual(session.state);val legal=engine.legalActions(state,PlayerId.BOT)
            val selected=KotlinStrategicBot().decide(BotDecisionRequest(BotViewProjector.project(state),legal,level,strategy=BotStrategyConfig.forDeck(d))) as BotDecisionResult.Selected
            assertTrue(legal.any{it.id==selected.explanation.actionId})
            val portable=session.copy(state=state)
            assertEquals(portable,SessionTransfer.decode(SessionTransfer.encode(portable)))
            PlayerId.entries.forEach{CardAccounting.requireComplete(state,it)}
        }
    }
}
