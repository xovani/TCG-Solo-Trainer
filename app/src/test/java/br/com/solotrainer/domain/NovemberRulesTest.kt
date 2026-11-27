package br.com.solotrainer.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

/** Exercita ações reais do motor; invariantes valem antes e depois de cada continuação. */
class NovemberRulesTest {
    private var serial=0
    private val engine=SelectedRulesEngine({1L},{"nov-test-${serial++}"})
    private fun id(s:String,n:Int)=CardId(s,n.toString())
    private fun mon(s:String,n:Int,key:String,energy:CardId=id("MEE",13))=PokemonInPlay(key,id(s,n),0,energies=List(4){AttachedEnergy("$key-e$it",energy)})
    private fun state(a:PokemonInPlay=mon("MEG",56,"a"),b:PokemonInPlay=mon("DRI",81,"b")):GameState {
        val entries=CardCatalog.realCards.map{DeckEntry(it,if(it.copyLimit==60)60 else 4)}
        return balance(GameState("nov",PlayerBoard(a,handCount=6),PlayerBoard(b),listOf(id("MEE",15),id("POR",81)),TurnState(3,PlayerId.HUMAN,drawPending=false),
            humanDeckEntries=entries,botDeckEntries=entries,ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true))
    }
    private fun balance(raw:GameState)=PlayerId.entries.fold(raw){s,p->val c=CardAccounting.count(s,p);s.withBoard(p,s.board(p).copy(knownDeckCount=60-c.table-c.hand!!))}
    private fun act(s:GameState,a:GameAction):GameState {
        val r=engine.apply(s,a);assertTrue("$a -> $r",r is ApplyResult.Applied)
        val n=(r as ApplyResult.Applied).state
        PlayerId.entries.forEach{assertEquals("Conservação $it em $a",CardAccounting.count(s,it).total,CardAccounting.count(n,it).total)}
        return n
    }
    private fun play(s:GameState,set:String,n:Int)=act(s,GameAction.PlayTrainer(id(set,n)))
    private fun attack(s:GameState,effect:String):GameState {
        val a=engine.legalActions(s,s.actingPlayer).first{(it.action as? GameAction.Attack)?.let{a->RulesSupport.attacks(s,s.actingPlayer,s.board(s.actingPlayer).active!!).first{it.id==a.attackId}.effect==effect}==true}
        return act(s,a.action)
    }
    private fun choose(s:GameState,id:CardId?=null,target:String?=null,option:String="pick")=act(s,GameAction.ResolveEffect(id,target,option))
    private fun nextTurn(s:GameState)=if(s.betweenTurns) act(s,GameAction.ResolveCheckup(emptyMap())) else s
    @Test fun `Budew blocks old and new Items for opponent turn but allows tools and supporters`() {
        val hit=attack(state(mon("ASC",16,"a")),"item-lock")
        assertEquals(4,hit.itemLocks[PlayerId.BOT])
        val n=nextTurn(hit).let{act(it,GameAction.RecordDraw(id("MEG",130)))}
        assertFalse(RulesSupport.canPlayFromHand(n,PlayerId.BOT,CardCatalog.find(id("MEG",130))!!))
        assertFalse(RulesSupport.canPlayFromHand(n,PlayerId.BOT,CardCatalog.find(id("POR",71))!!))
        assertTrue(RulesSupport.canPlayFromHand(n,PlayerId.BOT,CardCatalog.find(id("ASC",181))!!))
        assertTrue(RulesSupport.canPlayFromHand(n,PlayerId.BOT,CardCatalog.find(id("SCR",139))!!))
        assertTrue(RulesSupport.canPlayFromHand(n.copy(turn=n.turn.copy(number=6)),PlayerId.BOT,CardCatalog.find(id("MEG",130))!!))
    }
    @Test fun `Dig heads blocks damage and effects only next turn and switching clears it`() {
        val s=balance(state(mon("TEF",128,"a")).let{it.copy(human=it.human.copy(bench=listOf(mon("MEG",54,"bench"))))})
        val coin=attack(s,"dig-shield");val hit=choose(coin,option="heads")
        assertEquals(4,hit.attackShields["a"])
        val n=nextTurn(hit)
        assertTrue(RulesSupport.protectedFromAttackEffects(n,PlayerId.HUMAN,n.human.active!!))
        assertEquals(0,RulesSupport.attackDamage(n,PlayerId.BOT,AttackDefinition("x","Teste",emptyList(),200),n.human.active!!))
        val switched=act(n.copy(turn=n.turn.copy(actor=PlayerId.HUMAN,drawPending=false)),GameAction.Retreat("bench",emptyList()))
        assertFalse("a" in switched.attackShields)
        assertTrue(choose(coin,option="tails").attackShields.isEmpty())
    }
    @Test fun `Rayquaza gains ninety only after moving from bench this turn`() {
        val ray=mon("ASC",153,"ray")
        val s=balance(state().let{it.copy(human=it.human.copy(bench=listOf(ray)))})
        val n=act(s,GameAction.Retreat("ray",listOf("a-e0")))
        val a=RulesSupport.attacks(n,PlayerId.HUMAN,n.human.active!!).first()
        assertEquals(110,RulesSupport.attackDamage(n,PlayerId.HUMAN,a,n.bot.active!!))
        assertEquals(20,RulesSupport.attackDamage(n.copy(turn=n.turn.copy(number=5)),PlayerId.HUMAN,a,n.bot.active!!))
    }
    @Test fun `Settle Score uses public prizes from previous opponent turn only`() {
        val s=state(mon("ASC",122,"a",id("MEE",14)),mon("MEG",77,"b")).copy(prizeGains=mapOf("BOT:2" to 2,"BOT:1" to 4))
        val a=RulesSupport.attacks(s,PlayerId.HUMAN,s.human.active!!).last()
        assertEquals(200,RulesSupport.attackDamage(s,PlayerId.HUMAN,a,s.bot.active!!))
        assertEquals(80,RulesSupport.attackDamage(s.copy(prizeGains=emptyMap()),PlayerId.HUMAN,a,s.bot.active!!))
    }
    @Test fun `Great Tusk mills one or four only with Ancient supporter marker`() {
        val s=state(mon("PRE",55,"a",id("MEE",14)))
        assertEquals(1,attack(s,"land-collapse").effects.first().count)
        assertEquals(4,attack(s.copy(usedAbilities=setOf("ancient-supporter")),"land-collapse").effects.first().count)
    }
    @Test fun `grouped physical draws resolve three cards in a single engine transaction`() {
        val original = state().copy(effects = listOf(EffectStep("draw", PlayerId.HUMAN, 3)))
        val result = GroupedPhysicalExecution.drawHuman(engine, original, 3)
        assertTrue(result is ApplyResult.Applied)
        val after = (result as ApplyResult.Applied).state
        assertEquals(original.human.handCount + 3, after.human.handCount)
        assertEquals(original.human.knownDeckCount!! - 3, after.human.knownDeckCount)
        assertTrue(after.effects.isEmpty())
        assertEquals(original.botPrivateHand, after.botPrivateHand)
        assertEquals(original.human.active, after.human.active)
        assertTrue(GroupedPhysicalExecution.drawHuman(engine,
            original.copy(human = original.human.copy(knownDeckCount = 2)), 3) is ApplyResult.Rejected)
    }

    @Test fun `grouped physical discard checks every selection and rejects incomplete costs`() {
        val card = id("MEE",13)
        val original = state().copy(effects = listOf(EffectStep("discard", PlayerId.HUMAN, 2)))
        val selections = listOf(GameAction.ResolveEffect(card), GameAction.ResolveEffect(card))
        val result = GroupedPhysicalExecution.discardHuman(engine, original, selections)
        assertTrue(result is ApplyResult.Applied)
        val after = (result as ApplyResult.Applied).state
        assertEquals(original.human.discard.size + 2, after.human.discard.size)
        assertEquals(original.human.handCount - 2, after.human.handCount)
        assertTrue(after.effects.isEmpty())
        assertTrue(original.human.discard.isEmpty())
        assertTrue(runCatching {
            GroupedPhysicalExecution.discardHuman(engine, original,
                listOf(GameAction.ResolveEffect(card)))
        }.isFailure)
    }

    @Test fun `Hammer requires coin then discards selected opponent energy without inventing one`() {
        val s=play(state(),"POR",71)
        assertTrue(choose(s,option="tails").effects.isEmpty())
        val heads=choose(s,option="heads")
        assertTrue(engine.apply(heads,GameAction.ResolveEffect(targetId="b",option="missing")) is ApplyResult.Rejected)
        val n=choose(heads,target="b",option="b-e1")
        assertEquals(3,n.bot.active!!.energies.size);assertEquals(id("MEE",13),n.bot.discard.single())
    }
    @Test fun `Crispin requires different basic types and splits hand and attachment`() {
        val s=state();var n=play(s,"SCR",133)
        n=choose(n,id("MEE",13))
        assertTrue(engine.apply(n,GameAction.ResolveEffect(id("SVE",5))) is ApplyResult.Rejected)
        n=choose(n,id("MEE",14));n=choose(n,id("MEE",13));n=choose(n,target="a")
        assertEquals(s.human.handCount,n.human.handCount)
        assertEquals(5,n.human.active!!.energies.size);assertFalse(n.turn.energyAttached)
    }
    @Test fun `Crispin one found card goes to hand and failed search is allowed`() {
        val s=state();val p=play(s,"SCR",133)
        val n=choose(choose(p,id("MEE",13)),option="finish")
        assertEquals(s.human.handCount,n.human.handCount);assertEquals(4,n.human.active!!.energies.size)
        assertTrue(choose(p,option="finish").effects.isEmpty())
    }
    @Test fun `Rosa requires behind in prizes and Stage two then fixes attachment recipient`() {
        val s=balance(state().let{it.copy(human=it.human.copy(discard=listOf(id("MEE",13),id("MEE",14))),bot=it.bot.copy(prizesRemaining=4))})
        var n=choose(play(s,"POR",84),target="a")
        n=choose(n,id("MEE",13),"a");n=choose(n,id("MEE",14),"a")
        assertEquals(6,n.human.active!!.energies.size);assertFalse(n.turn.energyAttached)
        assertTrue(engine.apply(state(),GameAction.PlayTrainer(id("POR",84))) is ApplyResult.Rejected)
    }
    @Test fun `Salvatore evolves newly entered Pokemon but rejects printed abilities`() {
        val s=state(mon("ASC",150,"a").copy(enteredOnTurn=3))
        val p=play(s,"TEF",160)
        assertTrue(engine.apply(p,GameAction.ResolveEffect(id("ASC",151),"a")) is ApplyResult.Rejected)
        val t=play(state(mon("PBL",42,"a").copy(enteredOnTurn=3)),"TEF",160)
        val n=choose(t,id("PBL",43),"a");assertEquals(id("PBL",43),n.human.active!!.cardId)
        assertEquals(listOf(id("PBL",42)),n.human.active!!.evolutionStack)
    }
    @Test fun `Tarragon rejects other Pokemon and special energies`() {
        val s=balance(state().let{it.copy(human=it.human.copy(discard=listOf(id("PBL",42),id("MEG",54),id("MEE",14),id("DRI",182))))})
        val p=play(s,"POR",85)
        assertTrue(engine.apply(p,GameAction.ResolveEffect(id("MEG",54))) is ApplyResult.Rejected)
        assertTrue(engine.apply(p,GameAction.ResolveEffect(id("DRI",182))) is ApplyResult.Rejected)
        val n=choose(choose(p,id("PBL",42)),id("MEE",14));assertTrue(n.human.discard.none{it==id("MEE",14)})
    }
    @Test fun `Bug Catching Set accepts two grass Pokemon without category duplication restriction`() {
        val p=play(state(),"TWM",143)
        val first=choose(p,id("DRI",19));val n=choose(first,id("DRI",20))
        assertTrue(n.effects.isEmpty());assertEquals(7,n.human.handCount)
    }
    @Test fun `Naveen discards enough before drawing to five and cannot finish early`() {
        var n=play(state().let{balance(it.copy(human=it.human.copy(handCount=8)))},"POR",79)
        assertTrue(engine.legalActions(n,PlayerId.HUMAN).none{(it.action as? GameAction.ResolveEffect)?.option=="finish"})
        repeat(3){n=choose(n,id("MEE",13))}
        n=choose(n,option="finish");n=act(n,GameAction.RecordDraw(null))
        assertEquals(5,n.human.handCount);assertEquals(4,n.human.discard.size)
    }
    @Test fun `Energy Swatter can choose only energy from actual revealed bot hand`() {
        val s=state();val p=play(s,"POR",73)
        assertTrue(engine.apply(p,GameAction.ResolveEffect(id("POR",81))) is ApplyResult.Rejected)
        val n=choose(p,id("MEE",15));assertEquals(listOf(id("POR",81)),n.botPrivateHand)
        assertEquals(s.bot.knownDeckCount!!+1,n.bot.knownDeckCount)
    }
    @Test fun `Emma counts Pokemon only and does not reveal human hand outside requested effect`() {
        val s=balance(state().copy(botPrivateHand=listOf(id("MEG",54),id("MEE",15),id("POR",81))))
        val p=play(s,"CRI",77)
        assertEquals(1,p.effects.first().count)
        val n=act(p,GameAction.RecordDraw(null));assertEquals(s.human.handCount,n.human.handCount)
    }
    @Test fun `Fossil is Item outside play and can be discarded without knockout or prize`() {
        val c=CardCatalog.find(id("PBL",73))!!;assertFalse(c.basic);assertEquals(CardCategory.TRAINER,c.category)
        val p=play(state(),"PBL",73);val fossil=p.human.bench.single()
        assertEquals(60,c.hp)
        val n=choose(p,fossil.cardId,fossil.instanceId,"discard-fossil")
        assertTrue(n.human.bench.isEmpty());assertTrue(n.pendingPrizeClaims.values.all{it==0})
        assertTrue(id("PBL",73) in n.human.discard)
    }
    @Test fun `Fossil cannot retreat or receive conditions and evolves normally to Cranidos`() {
        val fossil=mon("PBL",73,"a");val s=balance(state(fossil).let{it.copy(human=it.human.copy(bench=listOf(mon("MEG",54,"bench"))))})
        assertTrue(engine.legalActions(s,PlayerId.HUMAN).none{it.action is GameAction.Retreat})
        assertTrue(engine.apply(s,GameAction.SetCondition(PlayerId.HUMAN,SpecialCondition.POISONED,"teste")) is ApplyResult.Rejected)
        assertEquals(id("PBL",44),act(s,GameAction.Evolve("a",id("PBL",44))).human.active!!.cardId)
    }
    @Test fun `Spiny Skull reflects thirty even when fossil is knocked out`() {
        val s=state(mon("ASC",153,"a").copy(energies=listOf(AttachedEnergy("f",id("MEE",2)),AttachedEnergy("l",id("MEE",4)),AttachedEnergy("c",id("MEE",13)))),mon("PBL",73,"b"))
        val a=RulesSupport.attacks(s,PlayerId.HUMAN,s.human.active!!).last()
        val n=act(s,GameAction.Attack("a",a.id))
        assertEquals(30,n.human.active!!.damage);assertTrue(id("PBL",73) in n.bot.discard)
    }
    @Test fun `Maximum Belt adds fifty before weakness and only against ex`() {
        val s=state(mon("MEG",77,"a",id("MEE",14)).copy(tool=id("TEF",154)))
        val a=AttackDefinition("x","Teste",emptyList(),100)
        assertEquals(RulesSupport.attackDamage(s.copy(human=s.human.copy(active=s.human.active!!.copy(tool=null))),PlayerId.HUMAN,a,s.bot.active!!)+50,RulesSupport.attackDamage(s,PlayerId.HUMAN,a,s.bot.active!!))
        val ordinary=mon("MEG",56,"other")
        assertEquals(100,RulesSupport.attackDamage(s,PlayerId.HUMAN,a,ordinary))
    }
    @Test fun `Haban Berry reduces dragon damage then is discarded even when all damage prevented`() {
        val s=state(mon("ASC",150,"a",id("MEE",3)).copy(energies=listOf(AttachedEnergy("w",id("MEE",3)),AttachedEnergy("l",id("MEE",4)))),mon("DRI",81,"b").copy(tool=id("PRE",111)))
        val a=RulesSupport.attacks(s,PlayerId.HUMAN,s.human.active!!).last()
        val n=act(s,GameAction.Attack("a",a.id))
        assertEquals(0,n.bot.active!!.damage);assertNull(n.bot.active!!.tool);assertTrue(id("PRE",111) in n.bot.discard)
    }
    @Test fun `Thick Scale reduces four specified types only on Dragon Pokemon`() {
        val target=mon("TWM",130,"b").copy(tool=id("ASC",211));val s=state(mon("ASC",16,"a"),target)
        val a=AttackDefinition("x","Teste",emptyList(),100)
        assertEquals(50,RulesSupport.attackDamage(s,PlayerId.HUMAN,a,target))
        assertEquals(100,RulesSupport.attackDamage(s.copy(human=s.human.copy(active=mon("MEG",56,"a"))),PlayerId.HUMAN,a,target))
    }
    @Test fun `Risky Ruins damages newly benched basics except Darkness but not evolutions`() {
        val s=state().copy(stadium=StadiumCard(id("MEG",127),PlayerId.BOT))
        val n=act(s,GameAction.ReportPlayBasic(id("MEG",54)))
        assertEquals(20,n.human.bench.single().damage)
        val dark=act(s,GameAction.ReportPlayBasic(id("JTG",97)))
        assertEquals(0,dark.human.bench.single().damage)
    }
    @Test fun `Lumiose search ends turn even if no Pokemon chosen`() {
        val s=state().copy(stadium=StadiumCard(id("POR",77),PlayerId.HUMAN))
        val p=act(s,GameAction.UseStadium)
        val n=choose(p,option="finish");assertEquals(4,n.turn.number);assertEquals(PlayerId.BOT,n.turn.actor)
    }
    @Test fun `Prism Tower pays two discards then draws one and cannot repeat`() {
        val s=state().copy(stadium=StadiumCard(id("CRI",80),PlayerId.HUMAN))
        var n=act(s,GameAction.UseStadium);n=choose(n,id("MEE",13));n=choose(n,id("MEE",14));n=act(n,GameAction.RecordDraw(null))
        assertEquals(5,n.human.handCount)
        assertTrue(engine.legalActions(n,PlayerId.HUMAN).none{it.action==GameAction.UseStadium})
    }
    @Test fun `Sudowoodo copy heads executes Dragapult damage and counters tails does not`() {
        val s=balance(state(mon("DRI",93,"a"),mon("TWM",130,"b")).let{it.copy(bot=it.bot.copy(bench=listOf(mon("DRI",20,"bench"))))})
        val p=attack(s,"imitate-opponent");assertEquals(0,choose(p,option="tails").bot.active!!.damage)
        val heads=choose(p,option="heads")
        val copied=CardCatalog.find(id("TWM",130))!!.attacks.first{it.effect=="phantom"}
        val n=choose(heads,option=copied.id);assertEquals(200,n.bot.active!!.damage);assertEquals(6,n.effects.first().count)
    }
    @Test fun `Public effect tracking round trips without changing legacy defaults`() {
        val s=state().copy(itemLocks=mapOf(PlayerId.BOT to 4),attackShields=mapOf("a" to 4),benchToActiveTurn=mapOf("a" to 3),prizeGains=mapOf("BOT:2" to 1))
        assertEquals(s,Json.decodeFromString<GameState>(Json.encodeToString(s)))
        val view=BotViewProjector.project(s)
        assertEquals(s.itemLocks,view.itemLocks);assertEquals(s.attackShields,view.attackShields)
    }
    @Test fun `Dragonair requires energy and Cynthia search excludes unrelated Pokemon`() {
        val s=state(mon("ASC",151,"a").copy(energies=emptyList()))
        assertTrue(engine.legalActions(s,PlayerId.HUMAN).none{it.action is GameAction.UseAbility})
        val ready=state(mon("ASC",151,"a"))
        val p=act(ready,GameAction.UseAbility("a"))
        assertTrue(engine.apply(p,GameAction.ResolveEffect(id("MEG",54))) is ApplyResult.Rejected)
        assertTrue(choose(p,id("MEG",56)).effects.isEmpty())
        val c=act(state(mon("ASC",110,"a")),GameAction.UseAbility("a"))
        assertTrue(engine.apply(c,GameAction.ResolveEffect(id("MEG",54))) is ApplyResult.Rejected)
        assertTrue(choose(c,id("ASC",109)).effects.isEmpty())
    }
    @Test fun `draw supporters preserve thresholds and shuffle counts`() {
        val s=state()
        assertEquals(4,play(s,"SCR",139).effects.first().count)
        val low=balance(s.copy(bot=s.bot.copy(prizesRemaining=3)))
        assertEquals(8,play(low,"SCR",139).effects.first().count)
        assertEquals(5,play(s,"SVI",198).effects.first().count)
        assertEquals(4,play(low,"DRI",163).effects.first().count)
    }
    @Test fun `Landorus recovers Fighting only to self then quake damages own bench`() {
        val s=balance(state(mon("BLK",53,"a",id("MEE",14))).let{it.copy(human=it.human.copy(bench=listOf(mon("MEG",54,"bench")),discard=listOf(id("MEE",14),id("MEE",13))))})
        val p=attack(s,"abundant-harvest")
        assertTrue(engine.apply(p,GameAction.ResolveEffect(id("MEE",13),"a")) is ApplyResult.Rejected)
        val n=choose(p,id("MEE",14),"a");assertEquals(5,n.human.active!!.energies.size)
        val quake=attack(s,"earthquake");assertEquals(10,quake.human.bench.single().damage)
    }
    @Test fun `Koraidon discards every attacker energy after Gaia Impact`() {
        val s=state(mon("PBL",47,"a",id("MEE",14)))
        val n=attack(s,"gaia-impact")
        assertTrue(n.human.active!!.energies.isEmpty());assertEquals(4,n.human.discard.size)
    }
    @Test fun `Gible ignores resistance without ignoring weakness`() {
        val s=state(mon("ASC",109,"a",id("MEE",14)))
        val n=attack(s,"ignore-resistance");assertEquals(20,n.bot.active!!.damage)
    }
    @Test fun `Prize tracking distinguishes turn knockouts from checkup claims and undo restores it`() {
        val s=state().copy(pendingPrizeClaims=mapOf(PlayerId.HUMAN to 1),prizeClaimsDuringTurn=mapOf(PlayerId.HUMAN to 1))
        val n=act(s,GameAction.TakePrize(null));assertEquals(1,n.prizeGains["HUMAN:3"])
        val checkup=act(s.copy(prizeClaimsDuringTurn=emptyMap()),GameAction.TakePrize(null))
        assertTrue(checkup.prizeGains.isEmpty())
        val d=Deck("fixture","fixture",emptyList())
        val session=TrainingSession(s,d,d,Difficulty.INTERMEDIATE,1,1)
        val committed=SessionSetup.commit(session,n,2)
        val restored=Json.decodeFromString<TrainingSession>(Json.encodeToString(committed))
        assertEquals(s.prizeGains,SessionSetup.undo(restored,3).state.prizeGains)
        assertEquals(s.prizeClaimsDuringTurn,SessionSetup.undo(restored,3).state.prizeClaimsDuringTurn)
    }
    @Test fun `Virtual Crispin conserves exact copies and does not reveal deck ordering`() {
        val library=DeckLibrary.load{javaClass.getResourceAsStream("/$it")!!.bufferedReader().use{it.readText()}}
        val d=library.decks.first{it.id=="preset-dragapult-dudunsparce-v1"}
        val opening=(0L..500L).map{VirtualSessionSetup.opening(d,it)}.first{o->id("SCR",133) in o.hand && o.zones.deck.mapNotNull{CardCatalog.find(it)?.takeIf{c->c.copyLimit==60}?.energyType}.distinct().size>=2}
        val session=VirtualSessionSetup.create("virtual-crispin",d,d,Difficulty.INTERMEDIATE,PlayerId.BOT,d.entries.first{it.card.basic}.card.id,emptyList(),opening,VirtualSessionSetup.checklist.indices.toSet(),1)
        val initial=engine.advanceVirtual(session.state)
        val s=initial.copy(turn=initial.turn.copy(number=3,drawPending=false))
        var n=act(s,GameAction.PlayTrainer(id("SCR",133),handIndex=s.botPrivateHand.indexOf(id("SCR",133))))
        val reversed=n.copy(virtualBot=n.virtualBot!!.copy(deck=n.virtualBot!!.deck.reversed()))
        assertEquals(engine.legalActions(n,PlayerId.BOT),engine.legalActions(reversed,PlayerId.BOT))
        repeat(4){n=act(n,engine.legalActions(n,n.actingPlayer).first{(it.action as? GameAction.ResolveEffect)?.option!="finish"}.action)}
        VirtualBot.validate(n);assertTrue(n.effects.isEmpty());assertFalse(n.turn.energyAttached)
    }

}
