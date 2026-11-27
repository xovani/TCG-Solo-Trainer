package br.com.solotrainer.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class TrainingDeckRulesTest {
    private var serial = 0
    private val engine = SelectedRulesEngine({ 1L }, { "training-test-${serial++}" })
    private fun id(set: String, number: Int) = CardId(set, number.toString())
    private fun pokemon(set: String, number: Int, instance: String, energy: EnergyType = EnergyType.PSYCHIC, damage: Int = 0): PokemonInPlay {
        val energyId = when (energy) { EnergyType.DARKNESS -> id("MEE",15); EnergyType.FIGHTING -> id("MEE",14); else -> id("MEE",13) }
        return PokemonInPlay(instance, id(set, number), 0, damage = damage, energies = List(4) { AttachedEnergy("$instance-e$it", energyId) })
    }
    private fun state(human: PokemonInPlay = pokemon("MEG",56,"human"), bot: PokemonInPlay = pokemon("MEG",77,"bot"), actor: PlayerId = PlayerId.HUMAN): GameState {
        val entries = CardCatalog.realCards.map { DeckEntry(it, if (it.copyLimit == 60) 60 else 4) }
        val raw = GameState("training-test", PlayerBoard(human, knownDeckCount = 40, handCount = 6),
            PlayerBoard(bot, knownDeckCount = 40), listOf(id("MEE",15), id("POR",81)), TurnState(3, actor, drawPending = false),
            botDeckEntries = entries, humanDeckEntries = entries, ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true)
        return reconcile(raw)
    }
    private fun reconcile(raw: GameState): GameState = PlayerId.entries.fold(raw) { s,p ->
        val counts = CardAccounting.count(s,p)
        s.withBoard(p, s.board(p).copy(knownDeckCount = 60 - counts.table - counts.hand!!))
    }
    private fun apply(s: GameState, action: GameAction): GameState {
        val result = engine.apply(s, action)
        assertTrue("$action: $result", result is ApplyResult.Applied)
        val next = (result as ApplyResult.Applied).state
        PlayerId.entries.forEach { assertEquals("Conservation $action $it", CardAccounting.count(s,it).total, CardAccounting.count(next,it).total) }
        return next
    }
    private fun play(s: GameState, set: String, number: Int) = apply(s, GameAction.PlayTrainer(id(set,number)))
    private fun attack(s: GameState, effect: String): GameState {
        val legal = engine.legalActions(s, s.actingPlayer).first { (it.action as? GameAction.Attack)?.let { a -> RulesSupport.attacks(s,s.actingPlayer,s.board(s.actingPlayer).active!!).first { it.id == a.attackId }.effect == effect } == true }
        return apply(s, legal.action)
    }
    private fun dragapult() = pokemon("TWM",130,"dragapult").copy(energies = listOf(
        AttachedEnergy("psychic", id("MEE",13)), AttachedEnergy("fire", id("SVE",2))))
    @Test fun `Phantom Dive damages active Mewtwo before six counters when Articuno is absent`() {
        val before = reconcile(state(human = dragapult(), bot = pokemon("DRI",81,"mewtwo")).let {
            it.copy(bot = it.bot.copy(bench = listOf(pokemon("DRI",20,"bench")))) })
        val hit = attack(before, "phantom")
        assertEquals(200, hit.bot.active!!.damage)
        assertEquals(6, hit.effects.single().count)
        assertTrue(hit.events.last().description.contains("Team Rocket's Mewtwo ex"))
        assertTrue(hit.events.last().description.contains("+200 de dano"))
        val finished = DamageCounterAllocation.apply(hit, mapOf("bench" to 6), engine) as ApplyResult.Applied
        assertEquals(200, finished.state.bot.active!!.damage)
        assertEquals(60, finished.state.bot.bench.single().damage)
        PlayerId.entries.forEach { CardAccounting.requireComplete(finished.state, it) }
    }
    @Test fun `Phantom Dive knocks out active Articuno then Mewtwo is promoted without inherited damage`() {
        val before = reconcile(state(human = dragapult(), bot = pokemon("DRI",51,"articuno")).let {
            it.copy(bot = it.bot.copy(bench = listOf(pokemon("DRI",81,"mewtwo")))) })
        val hit = attack(before, "phantom")
        assertEquals(200, hit.bot.active!!.damage)
        assertEquals(0, hit.bot.bench.single().damage)
        val finished = (DamageCounterAllocation.apply(hit, mapOf("mewtwo" to 6), engine) as ApplyResult.Applied).state
        assertNull(finished.bot.active)
        assertTrue(finished.bot.discard.contains(id("DRI",51)))
        assertEquals(0, finished.bot.bench.single().damage)
        assertTrue(finished.events.any { it.description.contains("Proteção em vigor") })
        val prize = apply(finished, GameAction.TakePrize(null))
        val promoted = apply(prize, GameAction.Promote("mewtwo"))
        assertEquals(id("DRI",81), promoted.bot.active!!.cardId)
        assertEquals(0, promoted.bot.active!!.damage)
        PlayerId.entries.forEach { CardAccounting.requireComplete(promoted, it) }
    }
    @Test fun `Articuno on bench blocks attack effects but never the two hundred damage on Mewtwo`() {
        val before = reconcile(state(human = dragapult(), bot = pokemon("DRI",81,"mewtwo")).let {
            it.copy(bot = it.bot.copy(bench = listOf(pokemon("DRI",51,"articuno")))) })
        val hit = attack(before, "phantom")
        assertEquals(200, hit.bot.active!!.damage)
        val finished = (DamageCounterAllocation.apply(hit, mapOf("articuno" to 6), engine) as ApplyResult.Applied).state
        assertEquals(200, finished.bot.active!!.damage)
        assertEquals(0, finished.bot.bench.single().damage)
    }
    @Test fun `Alakazam counters use hand size and ignore weakness resistance and lucky helmet`() {
        val s = state(bot = pokemon("MEG",77,"bot").copy(tool = id("TWM",158)))
        val next = attack(reconcile(s), "powerful-hand")
        assertEquals(120, next.bot.active!!.damage)
        assertTrue(next.effects.isEmpty())
        assertEquals(s.botPrivateHand, next.botPrivateHand)
    }
    @Test fun `Kadabra psychic draw triggers only on evolution and remains optional`() {
        val s = state(human = pokemon("MEG",54,"human"))
        assertTrue(engine.legalActions(s,PlayerId.HUMAN).none { it.action is GameAction.UseAbility })
        val evolved = apply(s, GameAction.Evolve("human",id("MEG",55)))
        assertEquals("training-evolve-draw",evolved.effects.first().kind)
        val drawing = apply(evolved,GameAction.ResolveEffect())
        assertEquals(2,drawing.effects.first().count)
        val next = apply(apply(drawing,GameAction.RecordDraw(null)),GameAction.RecordDraw(null))
        assertEquals(s.human.handCount+1,next.human.handCount)
        assertTrue(engine.legalActions(next,PlayerId.HUMAN).none { it.action is GameAction.UseAbility })
        assertTrue(apply(evolved,GameAction.ResolveEffect(option="finish")).effects.isEmpty())
    }
    @Test fun `Alakazam evolution draws three and Rare Candy retains its trigger`() {
        val s = state(human=pokemon("MEG",54,"human"))
        val candy = play(s,"MEG",125)
        val evolved = apply(candy,GameAction.ResolveEffect(id("MEG",56),"human"))
        assertEquals(3,evolved.effects.first().count)
        assertEquals("training-evolve-draw",evolved.effects.first().kind)
    }
    @Test fun `Dudunsparce draws before returning evolution energies and tool to deck`() {
        val dudu=pokemon("TEF",129,"human").copy(evolutionStack=listOf(id("JTG",120)),tool=id("ASC",181))
        val s=reconcile(state(human=pokemon("MEG",56,"human")).let { it.copy(human=it.human.copy(bench=listOf(dudu.copy(instanceId="dudu")))) })
        var next=apply(s,GameAction.UseAbility("dudu"))
        repeat(3){next=apply(next,GameAction.RecordDraw(null))}
        assertTrue(next.human.bench.isEmpty())
        assertEquals(s.human.handCount+3,next.human.handCount)
        assertEquals(s.human.knownDeckCount!!-3+7,next.human.knownDeckCount)
    }
    @Test fun `Watchtower removes Colorless abilities and restores them when removed`() {
        val s=state(human=pokemon("TEF",129,"human"))
        assertTrue(engine.legalActions(s,PlayerId.HUMAN).any { it.action is GameAction.UseAbility })
        val blocked=s.copy(stadium=StadiumCard(id("DRI",180),PlayerId.BOT))
        assertTrue(engine.legalActions(blocked,PlayerId.HUMAN).none { it.action is GameAction.UseAbility })
        val bear=pokemon("TWM",141,"bear")
        val next=blocked.copy(human=blocked.human.copy(active=bear),bot=blocked.bot.copy(prizesRemaining=2))
        val a=RulesSupport.attacks(next,PlayerId.HUMAN,bear).first()
        assertEquals(5,RulesSupport.attackCost(next,PlayerId.HUMAN,bear,a).size)
    }
    @Test fun `Dawn and Hilda preserve search categories and sequencing`() {
        var s=play(state(),"PFL",87)
        assertEquals("basic-pokemon",s.effects.first().filter)
        assertTrue(engine.apply(s,GameAction.ResolveEffect(id("MEG",56))) is ApplyResult.Rejected)
        s=apply(s,GameAction.ResolveEffect(id("MEG",54)))
        assertEquals("stage-1",s.effects.first().filter)
        s=apply(s,GameAction.ResolveEffect(id("MEG",55)))
        s=apply(s,GameAction.ResolveEffect(id("MEG",56)))
        assertTrue(s.effects.isEmpty())
        var h=play(state(),"WHT",84)
        h=apply(h,GameAction.ResolveEffect(id("TEF",129)))
        h=apply(h,GameAction.ResolveEffect(id("SSP",191)))
        assertTrue(h.effects.isEmpty())
    }
    @Test fun `Poke Pad rejects Rule Box Pokemon and Cyrano rejects ordinary Pokemon`() {
        val pad=play(state(),"POR",81)
        assertTrue(engine.apply(pad,GameAction.ResolveEffect(id("MEG",77))) is ApplyResult.Rejected)
        assertTrue(apply(pad,GameAction.ResolveEffect(id("MEG",56))).effects.isEmpty())
        val cyrano=play(state(),"SSP",170)
        assertTrue(engine.apply(cyrano,GameAction.ResolveEffect(id("MEG",56))) is ApplyResult.Rejected)
        assertTrue(engine.legalActions(cyrano,PlayerId.HUMAN).any { (it.action as? GameAction.ResolveEffect)?.cardId==id("JTG",98) })
    }
    @Test fun `Enriching Energy draws four only from hand and is ACE SPEC`() {
        assertTrue(CardCatalog.find(id("SSP",191))!!.aceSpec)
        val s=apply(state(),GameAction.ReportEnergy("human",id("SSP",191)))
        assertEquals(4,s.effects.first().count)
        assertEquals("draw",s.effects.first().kind)
        assertTrue(s.turn.energyAttached)
    }
    @Test fun `Telepathic Energy only searches Psychic basics to bench`() {
        val s=apply(state(),GameAction.ReportEnergy("human",id("POR",88)))
        assertEquals("basic-type:PSYCHIC",s.effects.first().filter)
        assertEquals("bench",s.effects.first().destination)
        assertTrue(engine.apply(s,GameAction.ResolveEffect(id("JTG",120))) is ApplyResult.Rejected)
        assertEquals(1,apply(s,GameAction.ResolveEffect(id("MEG",54))).human.bench.size)
        val other=state(human=pokemon("JTG",98,"human",EnergyType.DARKNESS))
        assertTrue(apply(other,GameAction.ReportEnergy("human",id("POR",88))).effects.isEmpty())
    }
    @Test fun `Genesect blocks Trainer and Energy ACE SPEC only with tool attached`() {
        val s=state(bot=pokemon("SFA",40,"bot").copy(tool=id("ASC",181))).copy(lastKnockoutTurn=mapOf(PlayerId.HUMAN to 2))
        assertTrue(engine.reportedHumanActions(s).none { (it.action as? GameAction.PlayTrainer)?.cardId==id("TWM",165) })
        assertTrue(engine.reportedHumanActions(s).none { (it.action as? GameAction.ReportEnergy)?.cardId==id("SSP",191) })
        val plain=s.copy(bot=s.bot.copy(active=s.bot.active!!.copy(tool=null)))
        assertTrue(engine.reportedHumanActions(plain).any { (it.action as? GameAction.ReportEnergy)?.cardId==id("SSP",191) })
    }
    @Test fun `Lana Sacred Ash and Stretcher respect different recovery filters`() {
        val s=reconcile(state().let{it.copy(human=it.human.copy(discard=listOf(id("MEG",56),id("MEG",77),id("MEE",13),id("POR",88))))})
        val lana=play(s,"TWM",155)
        assertTrue(engine.apply(lana,GameAction.ResolveEffect(id("MEG",77))) is ApplyResult.Rejected)
        assertTrue(engine.apply(lana,GameAction.ResolveEffect(id("POR",88))) is ApplyResult.Rejected)
        assertTrue(apply(lana,GameAction.ResolveEffect(id("MEE",13))).human.discard.none{it==id("MEE",13)})
        val ash=play(s,"DRI",168)
        assertTrue(engine.apply(ash,GameAction.ResolveEffect(id("MEE",13))) is ApplyResult.Rejected)
        assertEquals(s.human.knownDeckCount!!+1,apply(ash,GameAction.ResolveEffect(id("MEG",77))).human.knownDeckCount)
    }
    @Test fun `Wondrous Patch and N PP Up restrict energy and benched recipient`() {
        val s=reconcile(state().let{it.copy(human=it.human.copy(bench=listOf(pokemon("MEG",54,"abra"),pokemon("JTG",97,"zorua",EnergyType.DARKNESS)),discard=listOf(id("MEE",13),id("MEE",15))))})
        val patch=play(s,"PFL",94)
        assertTrue(engine.apply(patch,GameAction.ResolveEffect(id("MEE",13),"human")) is ApplyResult.Rejected)
        assertTrue(engine.apply(patch,GameAction.ResolveEffect(id("MEE",15),"abra")) is ApplyResult.Rejected)
        apply(patch,GameAction.ResolveEffect(id("MEE",13),"abra"))
        val pp=play(s,"JTG",153)
        assertTrue(engine.apply(pp,GameAction.ResolveEffect(id("MEE",15),"abra")) is ApplyResult.Rejected)
        apply(pp,GameAction.ResolveEffect(id("MEE",15),"zorua"))
    }
    @Test fun `Wally heals Mega and returns energy to hand without discarding tool`() {
        val s=reconcile(state(human=pokemon("MEG",77,"human",EnergyType.FIGHTING,100).copy(tool=id("ASC",181))))
        val next=apply(play(s,"MEG",132),GameAction.ResolveEffect(targetId="human"))
        assertEquals(0,next.human.active!!.damage);assertTrue(next.human.active!!.energies.isEmpty())
        assertEquals(id("ASC",181),next.human.active!!.tool)
        assertEquals(s.human.handCount-1+4,next.human.handCount)
    }
    @Test fun `Trade pays one card and cannot be used twice by same Pokemon`() {
        val s=state(human=pokemon("JTG",98,"human",EnergyType.DARKNESS))
        val used=apply(s,GameAction.UseAbility("human"))
        assertEquals("discard",used.effects.first().kind)
        var next=apply(used,GameAction.ResolveEffect(id("MEE",15)))
        repeat(2){next=apply(next,GameAction.RecordDraw(null))}
        assertEquals(s.human.handCount+1,next.human.handCount)
        assertTrue(engine.legalActions(next,PlayerId.HUMAN).none{it.action==GameAction.UseAbility("human")})
    }
    @Test fun `Night Joker copies only benched N attacks and pays Darkness Darkness`() {
        val s=state(human=pokemon("JTG",98,"human",EnergyType.DARKNESS,50)).let { it.copy(human=it.human.copy(bench=listOf(pokemon("JTG",116,"reshiram"),pokemon("ASC",155,"zekrom"),pokemon("MEG",56,"alakazam")))) }
        val attacks=RulesSupport.attacks(s,PlayerId.HUMAN,s.human.active!!)
        assertEquals(4,attacks.size);assertTrue(attacks.all{it.cost==listOf(EnergyType.DARKNESS,EnergyType.DARKNESS)})
        val rage=attack(reconcile(s),"powerful-rage")
        assertEquals(100,rage.bot.active!!.damage)
        val thunder=attack(reconcile(s),"no-attack")
        assertEquals("*",thunder.human.active!!.blockedAttack)
        assertEquals(5,thunder.human.active!!.blockedAttackTurn)
    }
    @Test fun `Fairy Zone changes Dragon weakness and Full Moon counts both benches`() {
        val s=state(human=pokemon("JTG",56,"human"),bot=pokemon("TWM",130,"bot")).let{it.copy(human=it.human.copy(bench=listOf(pokemon("MEG",54,"a"))),bot=it.bot.copy(bench=listOf(pokemon("MEG",54,"b"))))}
        val attack=RulesSupport.attacks(s,PlayerId.HUMAN,s.human.active!!).single()
        assertEquals(120,RulesSupport.attackDamage(s,PlayerId.HUMAN,attack,s.bot.active!!))
    }
    @Test fun `Battle Cage prevents placed counters on bench without reducing attack damage`() {
        val s=state().let{it.copy(bot=it.bot.copy(bench=listOf(pokemon("MEG",77,"bench"))),stadium=StadiumCard(id("PFL",85),PlayerId.HUMAN),effects=listOf(EffectStep("counters",PlayerId.HUMAN,6)))}
        val next=DamageCounterAllocation.apply(reconcile(s),mapOf("bench" to 6),engine) as ApplyResult.Applied
        assertEquals(0,next.state.bot.bench.single().damage)
        assertFalse(RulesSupport.protectedFromCounters(s,PlayerId.BOT,s.bot.active!!,attack=true))
    }
    @Test fun `Munkidori moves up to three counters only with Darkness and Cage protects bench`() {
        val munki=pokemon("TWM",95,"munki",EnergyType.DARKNESS,40)
        val s=reconcile(state(human=munki).let{it.copy(bot=it.bot.copy(bench=listOf(pokemon("MEG",77,"bench"))),stadium=StadiumCard(id("PFL",85),PlayerId.BOT))})
        var next=apply(s,GameAction.UseAbility("munki"))
        next=apply(next,GameAction.ResolveEffect(targetId="munki"))
        next=apply(next,GameAction.ResolveEffect(targetId="bench",option="3"))
        assertEquals(10,next.human.active!!.damage);assertEquals(0,next.bot.bench.single().damage)
        val noDark=s.copy(human=s.human.copy(active=munki.copy(energies=emptyList())))
        assertTrue(engine.legalActions(noDark,PlayerId.HUMAN).none{it.action is GameAction.UseAbility})
    }
    @Test fun `Pecharunt switches eligible Darkness and poisons once globally`() {
        val s=reconcile(state(human=pokemon("SFA",39,"human",EnergyType.DARKNESS)).let{it.copy(human=it.human.copy(bench=listOf(pokemon("JTG",98,"zoro",EnergyType.DARKNESS),pokemon("SFA",39,"pecha2",EnergyType.DARKNESS))))})
        val used=apply(s,GameAction.UseAbility("human"))
        assertTrue(engine.apply(used,GameAction.ResolveEffect(targetId="pecha2")) is ApplyResult.Rejected)
        val next=apply(used,GameAction.ResolveEffect(targetId="zoro"))
        assertTrue(SpecialCondition.POISONED in next.human.active!!.conditions)
        assertTrue(engine.legalActions(next,PlayerId.HUMAN).none{(it.action as? GameAction.UseAbility)?.pokemonId in setOf("human","pecha2")})
    }
    @Test fun `Janine attaches to two distinct Darkness targets and poisons Active only`() {
        val s=reconcile(state(human=pokemon("JTG",98,"human",EnergyType.DARKNESS)).let{it.copy(human=it.human.copy(bench=listOf(pokemon("JTG",97,"bench",EnergyType.DARKNESS))))})
        var next=play(s,"PRE",112)
        next=apply(next,GameAction.ResolveEffect(id("MEE",15),"human"))
        assertTrue(engine.apply(next,GameAction.ResolveEffect(id("MEE",15),"human")) is ApplyResult.Rejected)
        next=apply(next,GameAction.ResolveEffect(id("MEE",15),"bench"))
        assertTrue(SpecialCondition.POISONED in next.human.active!!.conditions)
        assertFalse(SpecialCondition.POISONED in next.human.bench.single().conditions)
        assertFalse(next.turn.energyAttached)
    }
    @Test fun `Eri reveals whole human hand only during card effect and discards Items exclusively`() {
        val s=reconcile(state(actor=PlayerId.BOT).copy(botPrivateHand=listOf(id("TEF",146)),human=state().human.copy(handCount=2)))
        var next=apply(s,GameAction.PlayTrainer(id("TEF",146),handIndex=0))
        assertEquals("training-reveal-hand",next.effects.first().kind)
        assertTrue(engine.legalActions(next,PlayerId.BOT).isEmpty())
        next=apply(next,GameAction.RecordPeek(id("POR",81)))
        next=apply(next,GameAction.RecordPeek(id("MEE",13)))
        assertEquals("training-eri",next.effects.first().kind)
        assertTrue(engine.apply(next,GameAction.ResolveEffect(id("MEE",13))) is ApplyResult.Rejected)
        next=apply(next,GameAction.ResolveEffect(id("POR",81)))
        assertTrue(next.effects.isEmpty());assertEquals(1,next.human.handCount)
        assertEquals(listOf(id("POR",81)),next.human.discard)
    }
    @Test fun `Thieving Swipe puts one revealed card on bottom and preserves totals`() {
        val s=state(human=pokemon("JTG",96,"human",EnergyType.DARKNESS))
        val used=attack(s,"thieving-swipe")
        val next=apply(used,GameAction.ResolveEffect(id("POR",81)))
        assertEquals(s.botPrivateHand.size-1,next.botPrivateHand.size)
        assertEquals(s.bot.knownDeckCount!!+1,next.bot.knownDeckCount)
    }
    @Test fun `Special Red Card checks prizes and returns only opponent hand`() {
        val s=state()
        assertTrue(engine.apply(s,GameAction.PlayTrainer(id("CRI",82))) is ApplyResult.Rejected)
        val allowed=reconcile(s.copy(bot=s.bot.copy(prizesRemaining=3)))
        val used=play(allowed,"CRI",82)
        assertTrue(used.botPrivateHand.isEmpty())
        assertEquals(PlayerId.BOT,used.effects.first().player);assertEquals(3,used.effects.first().count)
    }
    @Test fun `Meowth trigger is optional only from hand and Tuck Tail returns attachments`() {
        var next=apply(state(),GameAction.ReportPlayBasic(id("POR",62)))
        assertEquals("training-last-ditch",next.effects.first().kind)
        next=apply(next,GameAction.ResolveEffect())
        next=apply(next,GameAction.ResolveEffect(option="finish"))
        next=apply(next,GameAction.ReportPlayBasic(id("POR",62)))
        assertTrue(next.effects.isEmpty())
        val meowth=pokemon("POR",62,"human").copy(tool=id("ASC",181))
        val s=reconcile(state(human=meowth).let{it.copy(human=it.human.copy(bench=listOf(pokemon("MEG",54,"reserve"))))})
        val returned=attack(s,"tuck-tail")
        assertNull(returned.human.active);assertEquals(s.human.handCount+6,returned.human.handCount)
    }
    @Test fun `Lucky Helmet draws after attack damage including knockout and Punk counters attacker`() {
        val s=reconcile(state(human=pokemon("ASC",155,"human"),bot=pokemon("JTG",98,"bot",EnergyType.DARKNESS).copy(tool=id("TWM",158))))
        val a=RulesSupport.attacks(s,PlayerId.HUMAN,s.human.active!!).first()
        val damaged=DeckEffects(engine,{"tool-test"}).attackToolTriggers(s,s.copy(bot=s.bot.copy(active=s.bot.active!!.copy(damage=300))))
        assertEquals(PlayerId.BOT,damaged.effects.first().player);assertEquals(2,damaged.effects.first().count)
        val punk=s.copy(bot=s.bot.copy(active=s.bot.active!!.copy(tool=id("PFL",92))))
        val reflected=DeckEffects(engine,{"tool-test"}).attackToolTriggers(punk,punk.copy(bot=punk.bot.copy(active=punk.bot.active!!.copy(damage=70))))
        assertEquals(40,reflected.human.active!!.damage)
    }
    @Test fun `Black Belt and Binding Mochi boost before weakness while Shred ignores reductions`() {
        val s=state(human=pokemon("JTG",98,"human",EnergyType.DARKNESS).copy(tool=id("PRE",95),conditions=setOf(SpecialCondition.POISONED)),bot=pokemon("MEG",56,"bot"))
        val attack=AttackDefinition("raw","raw",emptyList(),50)
        assertEquals(180,RulesSupport.attackDamage(s,PlayerId.HUMAN,attack,s.bot.active!!))
        val ex=s.copy(bot=s.bot.copy(active=pokemon("JTG",98,"bot",EnergyType.DARKNESS)),usedAbilities=setOf("black-belt"))
        assertEquals(130,RulesSupport.attackDamage(ex,PlayerId.HUMAN,attack,ex.bot.active!!))
        val shred=state(human=pokemon("ASC",155,"human"),bot=pokemon("SFA",40,"bot").copy(basicProtectionTurn=3)).copy(stadium=StadiumCard(id("TEF",148),PlayerId.BOT))
        assertEquals(70,RulesSupport.attackDamage(shred,PlayerId.HUMAN,RulesSupport.attacks(shred,PlayerId.HUMAN,shred.human.active!!).first(),shred.bot.active!!))
    }
    @Test fun `intermediate values conditional attacks counters and copied attacks using known resources`()=runBlocking {
        val s=state(human=pokemon("MEG",77,"human"),bot=pokemon("JTG",98,"bot",EnergyType.DARKNESS,80),actor=PlayerId.BOT).let{it.copy(bot=it.bot.copy(bench=listOf(pokemon("JTG",116,"reshiram"),pokemon("ASC",155,"zekrom"))))}
        val legal=engine.legalActions(s,PlayerId.BOT).filter{it.action is GameAction.Attack}
        val request=BotDecisionRequest(BotViewProjector.project(s),legal,Difficulty.INTERMEDIATE,strategy=BotStrategyConfig(),budget=BotSearchBudget(512,500,4))
        val decision=KotlinStrategicBot(D6(Random(42)),{0L}).decide(request) as BotDecisionResult.Selected
        val chosen=legal.single{it.id==decision.explanation.actionId}.action as GameAction.Attack
        assertEquals("no-attack",RulesSupport.attacks(s,PlayerId.BOT,s.bot.active!!).first{it.id==chosen.attackId}.effect)
    }
    @Test fun `new session fields round trip while legacy sessions retain existing modes`() {
        val deck=Deck("fixture","fixture",emptyList())
        val old=TrainingSession(state(),deck,deck,Difficulty.INTERMEDIATE,1,1)
        val encoded=Json.encodeToString(old)
        assertFalse(encoded.contains("botVirtual"))
        assertFalse(Json.decodeFromString<TrainingSession>(encoded).botVirtual)
        val pending=old.copy(botVirtual=true,botAutopilot=true,botAcknowledgement="Conferir mesa")
        assertEquals(pending,Json.decodeFromString<TrainingSession>(Json.encodeToString(pending)))
        assertEquals(BotConduction.Status.WAITING_ACKNOWLEDGEMENT,BotConduction.status(pending.copy(state=pending.state.copy(virtualBot=VirtualBotZones(emptyList(),emptyList(),1)))))
    }
    @Test fun `grouped counters reject wrong totals and stale targets without partial mutation`() {
        val s=reconcile(state().let { it.copy(bot=it.bot.copy(bench=listOf(pokemon("MEG",77,"a"),pokemon("MEG",77,"b"))),effects=listOf(EffectStep("counters",PlayerId.HUMAN,6))) })
        listOf(mapOf("a" to 5),mapOf("a" to 7),mapOf("a" to 3,"missing" to 3),mapOf("a" to -1,"b" to 7)).forEach {
            assertTrue(DamageCounterAllocation.apply(s,it,engine) is ApplyResult.Rejected)
            assertEquals(0,s.bot.bench.sumOf { p -> p.damage })
        }
        val grouped=DamageCounterAllocation.apply(s,mapOf("a" to 4,"b" to 2),engine) as ApplyResult.Applied
        assertEquals(listOf(40,20),grouped.state.bot.bench.map { it.damage })
        val deck=Deck("test","test",emptyList())
        val original=TrainingSession(s,deck,deck,Difficulty.INTERMEDIATE,1,1)
        val committed=SessionSetup.commit(original,grouped.state,2)
        assertEquals(1,committed.undo.size)
        assertEquals(s.bot,SessionSetup.undo(committed,3).state.bot)
    }
    @Test fun `physical Recon Directive needs one confirmation while Xatu still requires energy and target`() {
        val s=state(human=pokemon("TWM",129,"human"))
        val result=ConfirmedActionExecution.apply(engine,s,GameAction.UseAbility("human")) as ApplyResult.Applied
        assertTrue(result.state.effects.isEmpty())
        assertEquals(s.human.handCount+1,result.state.human.handCount)
        assertEquals(s.human.knownDeckCount!!-1,result.state.human.knownDeckCount)
        PlayerId.entries.forEach{assertEquals(CardAccounting.count(s,it).total,CardAccounting.count(result.state,it).total)}
        val xatu=reconcile(state(human=pokemon("PAR",72,"human")).let{it.copy(human=it.human.copy(bench=listOf(pokemon("MEG",54,"abra"))))})
        val pending=ConfirmedActionExecution.apply(engine,xatu,GameAction.UseAbility("human")) as ApplyResult.Applied
        assertEquals("attach-hand",pending.state.effects.first().kind)
        assertTrue(engine.apply(pending.state,GameAction.ResolveEffect(id("POR",88),"abra")) is ApplyResult.Rejected)
    }
    @Test fun `blocking Night Joker also blocks its copied legal attacks`() {
        val zoro=pokemon("JTG",98,"human",EnergyType.DARKNESS).copy(blockedAttack="training-0",blockedAttackTurn=3)
        val s=state(human=zoro).let{it.copy(human=it.human.copy(bench=listOf(pokemon("ASC",155,"zekrom"))))}
        assertTrue(RulesSupport.attacks(s,PlayerId.HUMAN,zoro).isNotEmpty())
        assertTrue(engine.legalActions(s,PlayerId.HUMAN).none{it.action is GameAction.Attack})
    }
    @Test fun `Lucky Helmet actually resolves its draws before knockout settlement`() {
        val s=reconcile(state(human=pokemon("ASC",155,"human"),bot=pokemon("JTG",98,"bot",EnergyType.DARKNESS,230).copy(tool=id("TWM",158))))
        var next=attack(s,"shred")
        assertEquals("draw",next.effects.first().kind)
        repeat(2){next=apply(next,GameAction.RecordDraw(id("MEE",15)))}
        assertNull(next.bot.active)
        assertEquals(2,next.pendingPrizeClaims[PlayerId.HUMAN])
        assertEquals(s.botPrivateHand.size+2,next.botPrivateHand.size)
    }
}
