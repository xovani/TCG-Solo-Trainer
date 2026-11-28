package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

/** Three selected release cases in total: these two motor cases and one Desktop integration. */
class LeagueDeckEngineTest {
    private val library by lazy { DeckLibrary.load { name -> javaClass.classLoader.getResourceAsStream(name)!!.bufferedReader().use{it.readText()} } }
    private val engine=SelectedRulesEngine({1L},{java.util.UUID.randomUUID().toString()})
    private val knowledge by lazy { SessionEffectKnowledge.capture(library.decks,library.references.associateBy{catalogKey(it.id)}) }
    private val core by lazy { DeckEffects(engine,{java.util.UUID.randomUUID().toString()},knowledge.lookup) }
    private fun id(s:String)=s.split(":").let{CardId(it[0],it[1])}
    private fun poke(s:String,name:String=s,energy:List<String> = emptyList(),damage:Int=0)=PokemonInPlay(name,id(s),0,damage=damage,energies=energy.mapIndexed{i,e->AttachedEnergy("$name-e$i",id(e))})
    private fun fixture(active:PokemonInPlay,bench:List<PokemonInPlay> = emptyList(),opponent:PokemonInPlay=poke("SCR:14","other"),otherBench:List<PokemonInPlay> = emptyList(),stadium:String?=null,discard:List<CardId> = emptyList(),deck:String="preset-greninja-ex-v1"):GameState {
        fun board(a:PokemonInPlay,b:List<PokemonInPlay>,d:List<CardId>,hasStadium:Boolean):PlayerBoard {
            val field=(listOf(a)+b).sumOf{1+it.evolutionStack.size+it.energies.size+if(it.tool!=null)1 else 0}
            return PlayerBoard(a,b,knownDeckCount=60-6-6-field-d.size-if(hasStadium)1 else 0,handCount=6,discard=d)
        }
        val entries=library.decks.single{it.id==deck}.entries
        return GameState("league-test",board(active,bench,discard,stadium!=null),board(opponent,otherBench,emptyList(),false),List(6){id("MEE:15")},TurnState(3,PlayerId.HUMAN,drawPending=false),ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,humanDeckEntries=entries,botDeckEntries=entries,effectKnowledge=knowledge,stadium=stadium?.let{StadiumCard(id(it),PlayerId.HUMAN)})
    }
    private fun conserved(s:GameState) {PlayerId.entries.forEach{assertEquals(it.name,60,CardAccounting.count(s,it).total)}}
    private fun actions(s:GameState)=engine.legalActions(s,s.actingPlayer)+if(s.actingPlayer==PlayerId.HUMAN)engine.reportedHumanActions(s) else emptyList()
    private fun move(s:GameState,match:(GameAction)->Boolean):GameState {
        val a=actions(s).firstOrNull{match(it.action)} ?: error("Missing action: ${s.effects} / ${actions(s)}")
        return (engine.apply(s,a.action) as? ApplyResult.Applied)?.state?.also(::conserved) ?: error("Rejected ${a.action}: ${engine.apply(s,a.action)}")
    }
    private fun pick(s:GameState,target:String?=null,card:String?=null)=move(s){it is GameAction.ResolveEffect && (target==null || it.targetId==target) && (card==null || it.cardId==id(card)) && it.option!="finish"}
    @Test fun libraryContinuousRulesEnergyAndOncePerTurnAbilities() {
        assertEquals(19,library.decks.size);assertEquals(253,library.references.size)
        assertFalse(library.decks.any(DeckLibrary::isRetired))
        library.decks.forEach{d->assertEquals(60,d.total);assertTrue(d.name,knowledge.lookup.supports(d));assertTrue(DeckValidator.validate(d,library.references.associateBy{catalogKey(it.id)}).errors.isEmpty());val o=VirtualSessionSetup.opening(d,7,knowledge);assertEquals(o,VirtualSessionSetup.opening(d,7,knowledge));VirtualBot.validate(VirtualSessionSetup.create("test",d,d,Difficulty.INTERMEDIATE,PlayerId.HUMAN,o.active,emptyList(),o,VirtualSessionSetup.checklist.indices.toSet(),1).state)}
        assertFalse(RulesCoverage.implemented(CardCatalog.find(id("SCR:14"))!!.copy(ability="unknown-effect")))
        assertEquals(4,CardCatalog.find(id("WHT:86"))!!.copyLimit);assertEquals(4,CardCatalog.find(id("CRI:84"))!!.copyLimit)
        var s=fixture(poke("SCR:14","hydra",listOf("MEE:9"),60),listOf(poke("MEG:10","mega1",listOf("MEE:9")),poke("MEG:10","mega2")),deck="preset-hydrapple-v1")
        conserved(s);assertEquals(4,RulesSupport.grassUnits(s,PlayerId.HUMAN));assertTrue(RulesSupport.pays(s,PlayerId.HUMAN,s.human.active!!,listOf(EnergyType.COLORLESS,EnergyType.COLORLESS)))
        assertEquals(150,RulesSupport.attackDamage(s,PlayerId.HUMAN,CardCatalog.find(id("SCR:14"))!!.attacks[0],s.bot.active!!))
        s=move(s){it==GameAction.UseAbility("hydra")};s=pick(s,"hydra","MEE:9")
        assertEquals(30,s.human.active!!.damage);assertEquals(2,s.human.active!!.energies.size);assertEquals(5,s.human.handCount);assertTrue(actions(s).any{it.action is GameAction.Retreat})
        assertFalse(actions(s).any{it.action==GameAction.UseAbility("hydra")})
        val forest=fixture(poke("ASC:8","chiko").copy(enteredOnTurn=3),stadium="MEG:117",deck="preset-hydrapple-v1")
        assertTrue(RulesSupport.canEvolve(forest,forest.human.active!!,CardCatalog.find(id("MEG:9"))!!))
        assertFalse(RulesSupport.canEvolve(forest.copy(turn=forest.turn.copy(number=1)),forest.human.active!!,CardCatalog.find(id("MEG:9"))!!))
        val evolved=core.evolve(forest,PlayerId.HUMAN,"chiko",id("MEG:9"))
        assertTrue(RulesSupport.canEvolve(evolved,evolved.human.active!!,CardCatalog.find(id("MEG:10"))!!))
        val castle=fixture(poke("JTG:98","n"),stadium="JTG:152")
        assertEquals(0,RulesSupport.retreatCost(castle,castle.human.active!!))
        val ignition=fixture(poke("TWM:106","ninja",listOf("MEE:11","WHT:86")))
        assertEquals(4,RulesSupport.effectiveEnergyUnits(ignition,PlayerId.HUMAN,ignition.human.active!!))
        assertTrue(RulesSupport.pays(ignition,PlayerId.HUMAN,ignition.human.active!!,listOf(EnergyType.WATER,EnergyType.COLORLESS,EnergyType.COLORLESS)))
        val ended=move(ignition){it==GameAction.EndTurn};assertEquals(listOf(id("WHT:86")),ended.human.discard);assertEquals(1,ended.human.active!!.energies.size)
        val wet=fixture(poke("ASC:46","snow",listOf("CRI:84")).copy(conditions=SpecialCondition.entries.toSet()))
        assertTrue(core.league.enforce(wet).human.active!!.conditions.isEmpty())
        val dry=fixture(poke("JTG:98","dark",listOf("CRI:84")).copy(conditions=setOf(SpecialCondition.POISONED)))
        assertTrue(SpecialCondition.POISONED in core.league.enforce(dry).human.active!!.conditions)
        assertEquals(BotViewProjector.project(ignition),BotViewProjector.project(ignition.copy(humanDeckEntries=emptyList())))
    }
    @Test fun choicesCostsEvolutionDamagePrizesRecoveryAndProtection() {
        var s=fixture(poke("PRE:36","curse"),listOf(poke("CRI:20","backup")))
        s=move(s){it==GameAction.UseAbility("curse")};s=pick(s,"other")
        assertEquals(50,s.bot.active!!.damage);assertNull(s.human.active);assertTrue(id("PRE:36") in s.human.discard)
        assertEquals(1,s.prizesDue)
        var tree=fixture(poke("SCR:12","apple"),stadium="SCR:136",deck="preset-hydrapple-v1")
        tree=move(tree){it==GameAction.UseStadium};tree=pick(tree,"apple");tree=pick(tree,card="TWM:18");tree=pick(tree,card="SCR:14")
        assertEquals(id("SCR:14"),tree.human.active!!.cardId);assertEquals(listOf(id("SCR:12"),id("TWM:18")),tree.human.active!!.evolutionStack)
        assertFalse(actions(tree).any{it.action==GameAction.UseStadium})
        var cyclone=fixture(poke("SCR:14","hydra",listOf("MEE:9")).copy(evolutionStack=listOf(id("SCR:12"),id("TWM:18")),tool=id("ASC:181")),listOf(poke("MEG:12","backup")),deck="preset-hydrapple-v1")
        cyclone=move(cyclone){it is GameAction.PlayTrainer && it.cardId==id("TWM:162")};cyclone=pick(cyclone,"hydra")
        assertEquals(10,cyclone.human.handCount);assertNull(cyclone.human.active);assertEquals(listOf(id("TWM:162")),cyclone.human.discard)
        var mirage=fixture(poke("TWM:106","ninja",listOf("MEE:11","WHT:86")),otherBench=listOf(poke("TWM:106","tera")))
        val attack=CardCatalog.find(id("TWM:106"))!!.attacks[1]
        mirage=move(mirage){it is GameAction.Attack && it.attackId==attack.id};mirage=pick(mirage,"ninja-e1")
        assertEquals(1,mirage.human.active!!.energies.size);assertEquals(listOf(id("WHT:86")),mirage.human.discard)
        mirage=pick(mirage,"other");assertFalse(actions(mirage).any{(it.action as? GameAction.ResolveEffect)?.targetId=="other"});mirage=pick(mirage,"tera")
        assertEquals(120,mirage.bot.active!!.damage);assertEquals(0,mirage.bot.bench.single().damage)
        val star=fixture(poke("POR:21","star"));val shielded=star.copy(attackShields=mapOf("other" to 3))
        assertEquals(210,RulesSupport.attackDamage(shielded,PlayerId.HUMAN,CardCatalog.find(id("POR:21"))!!.attacks[1],shielded.bot.active!!))
        val grown=core.normalize(fixture(poke("ASC:8","chiko")).copy(effects=listOf(EffectStep("league-growl",PlayerId.HUMAN,sourceId="other"))))
        assertEquals(20,grown.attackReductions["other:4"])
        val switched=core.league.afterAction(grown,grown.copy(bot=grown.bot.copy(active=poke("TWM:106","swapped"))),GameAction.EndTurn)
        assertTrue(switched.attackReductions.isEmpty())
        val reduced=grown.copy(turn=grown.turn.copy(number=4,actor=PlayerId.BOT))
        assertEquals(10,RulesSupport.attackDamage(reduced,PlayerId.BOT,CardCatalog.find(id("SCR:14"))!!.attacks[0],reduced.human.active!!))
        val boosted=fixture(poke("SCR:14","human"),opponent=poke("SCR:14","other").copy(tool=CardCatalog.realCards.first{it.effect=="maximum-belt"}.id)).let{it.copy(turn=it.turn.copy(number=4,actor=PlayerId.BOT),attackReductions=mapOf("other:4" to 20))}
        assertEquals(40,RulesSupport.attackDamage(boosted,PlayerId.BOT,AttackDefinition("probe","Ataque",emptyList(),10),boosted.human.active!!))
        var largeCurse=fixture(poke("PRE:37","curse13"),listOf(poke("CRI:20","backup")))
        largeCurse=move(largeCurse){it==GameAction.UseAbility("curse13")};largeCurse=pick(largeCurse,"other")
        assertEquals(130,largeCurse.bot.active!!.damage);assertTrue(id("PRE:37") in largeCurse.human.discard)
        val botState=fixture(poke("SCR:14","human"),opponent=poke("TWM:106","bot-ninja",listOf("MEE:11","WHT:86"))).let{it.copy(turn=it.turn.copy(actor=PlayerId.BOT))}
        val available=actions(botState)
        Difficulty.entries.forEach{level->val decision=kotlinx.coroutines.runBlocking{KotlinStrategicBot().decide(BotDecisionRequest(BotViewProjector.project(botState),available,level))}
            assertTrue(decision is BotDecisionResult.Selected);assertTrue(available.any{it.id==(decision as BotDecisionResult.Selected).explanation.actionId})}
        var recovered=fixture(poke("PRE:35","skull",listOf("MEE:13")),discard=listOf(id("PRE:35")))
        recovered=move(recovered){it is GameAction.Attack && it.attackId==CardCatalog.find(id("PRE:35"))!!.attacks[0].id};recovered=pick(recovered,card="PRE:35")
        assertTrue(recovered.human.discard.isEmpty());assertEquals(id("PRE:35"),recovered.human.bench.single().cardId)
        val frozen=kotlinx.serialization.json.Json.encodeToString(GameState.serializer(),grown)
        assertEquals(grown,kotlinx.serialization.json.Json.decodeFromString(GameState.serializer(),frozen))
    }
}
