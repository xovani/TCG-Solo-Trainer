package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class FourDeckEffectsTest {
    private var serial=0
    private val engine=SelectedRulesEngine({42L},{"four-"+(++serial)})
    private val core=DeckEffects(engine,{"effect-"+(++serial)})
    private fun id(s:String,n:Int)=CardId(s,n.toString())
    private fun mon(s:String,n:Int,tag:String,energy:List<CardId> = emptyList(),dmg:Int=0,stage:List<CardId> = emptyList()) =
        PokemonInPlay(tag,id(s,n),0,damage=dmg,energies=energy.mapIndexed { i,e->AttachedEnergy(tag+"-e"+i,e) }, evolutionStack=stage)
    private fun state(a:PokemonInPlay=mon("MEG",104,"h"),b:PokemonInPlay=mon("MEG",104,"b")):GameState {
        val catalog=CardCatalog.realCards.map { DeckEntry(it,if(it.copyLimit==60)60 else 4) }
        return GameState("four-test",PlayerBoard(a,knownDeckCount=40,handCount=6),
            PlayerBoard(b,knownDeckCount=40,handCount=6),emptyList(),TurnState(4,PlayerId.HUMAN,drawPending=false),
            humanDeckEntries=catalog,botDeckEntries=catalog,ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true)
    }
    private fun apply(s:GameState,action:GameAction):GameState {
        val result=engine.apply(s,action)
        assertTrue(action.toString()+" -> "+result,result is ApplyResult.Applied)
        return (result as ApplyResult.Applied).state
    }
    @Test fun talonflameHandAbilityCanBeUsedByHumanAndIsRejectedWithoutColorlessMega() {
        val initial=state()
        val available=engine.reportedHumanActions(initial).filter {
            (it.action as? GameAction.UseAbility)?.pokemonId?.startsWith("four-excited:human:") == true
        }
        assertEquals(1,available.count { it.instruction.contains("Talonflame") })
        val applied=apply(initial,available.single().action)
        assertEquals(initial.human.handCount-1,applied.human.handCount)
        assertEquals(id("DLR",88),applied.human.bench.single().cardId)
        assertEquals(initial.turn.energyAttached,applied.turn.energyAttached)
        val noMega=state(a=mon("PBL",39,"non-mega"))
        assertTrue(engine.reportedHumanActions(noMega).none {
            (it.action as? GameAction.UseAbility)?.pokemonId?.startsWith("four-excited:") == true
        })
    }
    @Test fun talonflameHandAbilityUsesActualBotPrivateCardAndConsumesOnlyOneCopy() {
        val initial=state().copy(turn=TurnState(4,PlayerId.BOT,drawPending=false),
            botPrivateHand=listOf(id("DLR",88),id("DLR",88),id("MEE",4)))
        val options=engine.legalActions(initial,PlayerId.BOT).filter {
            (it.action as? GameAction.UseAbility)?.pokemonId?.startsWith("four-excited:") == true
        }
        assertEquals(2,options.size)
        val next=apply(initial,options.first().action)
        assertEquals(2,next.botPrivateHand.size)
        assertEquals(1,next.botPrivateHand.count { it==id("DLR",88) })
        assertEquals(id("DLR",88),next.bot.bench.single().cardId)
    }
    @Test fun dhelmiseRequiresFourHidePokemonInDiscard() {
        val attacker=mon("PBL",39,"anchor",listOf(id("MEE",13)))
        val s=state(attacker).copy(human=state(attacker).human.copy(discard=List(4){id("PBL",33)}))
        val a=CardCatalog.find(id("PBL",39))!!.attacks.single()
        assertEquals(170,RulesSupport.attackDamage(s,PlayerId.HUMAN,a,s.bot.active!!))
        val less=s.copy(human=s.human.copy(discard=s.human.discard.dropLast(1)))
        assertEquals(30,RulesSupport.attackDamage(less,PlayerId.HUMAN,a,less.bot.active!!))
    }
    @Test fun hidePreventsEffectsButNotDamage() {
        val target=mon("PBL",33,"hide")
        val s=state(b=target)
        assertTrue(RulesSupport.protectedFromAttackEffects(s,PlayerId.BOT,target))
        assertTrue(RulesSupport.protectedFromCounters(s,PlayerId.BOT,target,true))
        assertEquals(80,RulesSupport.attackDamage(s,PlayerId.HUMAN,AttackDefinition("ordinary","Ataque",emptyList(),80),target))
    }
    @Test fun sinistchaPlacesFourCountersOnEachOpponent() {
        val attacker=mon("PBL",6,"tea",listOf(id("MEE",13)))
        val enemy=mon("MEG",104,"enemy")
        val s=state(attacker,enemy).copy(human=state(attacker).human.copy(discard=List(6){id("PBL",5)}),
            bot=state(b=enemy).bot.copy(bench=listOf(mon("MEG",104,"bench"))))
        val attack=CardCatalog.find(id("PBL",6))!!.attacks.single()
        val n=core.four.attackOverride(s,GameAction.Attack("tea",attack.id),attack)!!
        assertEquals(40,n.bot.active!!.damage)
        assertEquals(40,n.bot.bench.single().damage)
        val less=s.copy(human=s.human.copy(discard=s.human.discard.dropLast(1)))
        assertEquals(0,core.four.attackOverride(less,GameAction.Attack("tea",attack.id),attack)!!.bot.active!!.damage)
    }
    @Test fun megaRayquazaCountsOnlyFireAndLightningOfOwnPokemon() {
        val ray=mon("DLR",84,"ray",listOf(id("MEE",2),id("MEE",4)))
        val ally=mon("MEG",104,"ally",listOf(id("MEE",4),id("MEE",13)))
        val s=state(ray).copy(human=state(ray).human.copy(bench=listOf(ally)))
        val attack=CardCatalog.find(id("DLR",84))!!.attacks.single()
        assertEquals(150,RulesSupport.attackDamage(s,PlayerId.HUMAN,attack,s.bot.active!!))
    }
    @Test fun rayquazaCountsOneFlexibleLegacyEnergyAsOnlyOneEnergy() {
        val ray=mon("DLR",84,"ray",listOf(id("TWM",167),id("MEE",2)))
        val current=state(ray)
        val attack=CardCatalog.find(id("DLR",84))!!.attacks.single()
        assertEquals(100,RulesSupport.attackDamage(current,PlayerId.HUMAN,attack,current.bot.active!!))
    }
    @Test fun kangaskhanTossHeadsThenTailsApplies250() {
        val kang=mon("MEG",104,"kang",List(3){id("MEE",13)})
        val s=state(kang,mon("MEG",104,"enemy"))
        val attack=CardCatalog.find(id("MEG",104))!!.attacks.single()
        val move=apply(s,GameAction.Attack("kang",attack.id))
        assertEquals(200,move.bot.active!!.damage)
        assertTrue(move.effects.first().sourceId!!.startsWith("four:kang:"))
        var count=0
        val fair=FourDeckEffects(core,LiveCardLookup,{"coin-test-"+(++serial)}) { ++count==1 }
        val options=fair.choices(move)
        assertEquals(1,options.size)
        assertEquals("flip",(options.single().action as GameAction.ResolveEffect).option)
        val head=fair.resolve(move,GameAction.ResolveEffect(option="flip"))
        assertEquals(1,head.effects.first().amount)
        val tail=fair.resolve(head,GameAction.ResolveEffect(option="flip"))
        assertEquals(250,tail.bot.active!!.damage)
        assertTrue(tail.effects.isEmpty())
        assertEquals(2,count)
        assertTrue(tail.events.any { it.description.contains("CARA") })
        assertTrue(tail.events.any { it.description.contains("COROA") })
    }
    @Test fun mewCopiedKangaskhanResolvesFairCoinAgainstCopiedAttackId() {
        val mew=mon("30C",66,"mew",List(3){id("MEE",13)})
        val initial=state(mew).copy(human=state(mew).human.copy(bench=listOf(mon("MEG",104,"kang-bench"))))
        val copied=RulesSupport.attacks(initial,PlayerId.HUMAN,mew).single { it.effect=="rapid-fire-combo" }
        val attacked=apply(initial,GameAction.Attack("mew",copied.id))
        assertEquals(200,attacked.bot.active!!.damage)
        val singleTail=FourDeckEffects(core,LiveCardLookup,{"mew-coin-"+(++serial)}) { false }
        val completed=singleTail.resolve(attacked,GameAction.ResolveEffect(option="flip"))
        assertEquals(200,completed.bot.active!!.damage)
        assertTrue(completed.effects.isEmpty())
        assertTrue(completed.events.any { it.description.contains("COROA") })
    }
    @Test fun mewCopiedMetagrossCanPayThreeMetalCardsAndGainDamage() {
        val metal=CardDefinition(CardId("TEST","1"),"Metal para teste",CardCategory.ENERGY,
            copyLimit=60,validated=true,energyType=EnergyType.METAL)
        val four=FourDeckEffects(core,FixedCardLookup(CardCatalog.realCards+metal),{"copy-test-"+(++serial)})
        val mew=mon("30C",66,"mew",List(4){metal.id})
        val initial=state(mew).copy(human=state(mew).human.copy(bench=listOf(mon("CRI",61,"metal-bench"))),
            effects=listOf(EffectStep("four-metal-bonus",PlayerId.HUMAN,3,sourceId="mew",
                destination="mew:metal-bench:remaining-cri-61-1",optional=true)),
            betweenTurns=true,checkupPending=true)
        var current=initial
        repeat(3) {
            val choice=four.choices(current).first {
                (it.action as GameAction.ResolveEffect).option!="finish"
            }
            current=four.resolve(current,choice.action as GameAction.ResolveEffect)
        }
        assertEquals(150,current.bot.active!!.damage)
        assertTrue(current.effects.isEmpty())
        assertEquals(3,current.human.discard.size)
        assertEquals(1,current.human.active!!.energies.size)
    }
    @Test fun dualStadiumDisablesEvolutionAbilityAndCountsBothHalves() {
        val stage1=mon("PBL",34,"evolved",stage=listOf(id("PBL",33)))
        val s=state().copy(stadium=StadiumCard(id("DLR",94),PlayerId.HUMAN,id("DLR",95)))
        assertFalse(RulesSupport.abilityEnabled(s,stage1))
        assertEquals(2,CardAccounting.count(s,PlayerId.HUMAN).stadium)
    }
    @Test fun areaZeroGrantsEightSpacesAndRequiresTrimAfterRemoval() {
        val tera=mon("TWM",25,"tera")
        val bench=listOf(tera)+(0..6).map { mon("MEG",104,"b"+it) }
        val s=state().copy(human=state().human.copy(bench=bench),stadium=StadiumCard(id("SCR",131),PlayerId.HUMAN))
        assertEquals(8,RulesSupport.benchLimit(s,PlayerId.HUMAN))
        val n=core.four.afterAction(s,s.copy(stadium=null),GameAction.PlayTrainer(id("MEG",114)))
        assertEquals("four-bench-trim",n.effects.first().kind)
        assertEquals(8,core.four.choices(n).size)
    }
    @Test fun legacyEnergyOnlyProtectsOnePrizeForOwnerOnce() {
        val initial=state(b=mon("MEG",104,"opp",listOf(id("TWM",167)),dmg=300))
        assertTrue(RulesSupport.pays(listOf(AttachedEnergy("one",id("TWM",167))),listOf(EnergyType.PSYCHIC)))
        val first=engine.knockouts(initial)
        assertEquals(2,first.pendingPrizeClaims[PlayerId.HUMAN])
        assertTrue(PlayerId.BOT in first.legacyPrizeUsed)
        val again=first.copy(bot=first.bot.copy(active=mon("MEG",104,"second",listOf(id("TWM",167)),dmg=300)),pendingPrizeClaims=emptyMap())
        assertEquals(3,engine.knockouts(again).pendingPrizeClaims[PlayerId.HUMAN])
    }
    @Test fun academyPlacesCardOnDeckTopWithNoCardLoss() {
        val s=state().copy(stadium=StadiumCard(id("SFA",54),PlayerId.HUMAN))
        val ready=core.four.stadiumSteps(s)
        val n=core.four.resolve(ready,GameAction.ResolveEffect(id("MEE",13)))
        assertEquals(s.human.handCount-1,n.human.handCount)
        assertEquals(s.human.knownDeckCount!!+1,n.human.knownDeckCount)
        assertTrue(n.effects.isEmpty())
    }
    @Test fun metalBonusDiscardsThreeBeforeAdding150Damage() {
        val metal=CardDefinition(CardId("TEST","1"),"Metal para teste",CardCategory.ENERGY,
            copyLimit=60,validated=true,energyType=EnergyType.METAL)
        val four=FourDeckEffects(core,FixedCardLookup(CardCatalog.realCards + metal),{"test-"+(++serial)})
        val s=state(mon("CRI",61,"metal",List(4){metal.id}))
            .copy(effects=listOf(EffectStep("four-metal-bonus",PlayerId.HUMAN,3,sourceId="metal",destination="remaining-cri-61-1",optional=true)),betweenTurns=true,checkupPending=true)
        var current=s
        repeat(3) { val candidate=four.choices(current).first { (it.action as GameAction.ResolveEffect).option!="finish" }
            current=four.resolve(current,candidate.action as GameAction.ResolveEffect) }
        assertTrue(current.effects.isEmpty())
        assertEquals(3,current.human.discard.size)
        assertEquals(150,current.bot.active!!.damage)
    }
    @Test fun slowkingDiscardsTopBeforeOfferingCopiedAttack() {
        val slow=mon("SCR",58,"slow",listOf(id("MEE",13),id("MEE",13)))
        val s=state(slow).copy(effects=listOf(EffectStep("four-slowking-top",PlayerId.HUMAN,sourceId="slow")),betweenTurns=true,checkupPending=true)
        val n=core.four.recordPeek(s,id("PBL",39))
        assertEquals("four-slowking-copy",n.effects.first().kind)
        assertTrue(id("PBL",39) in n.human.discard)
        assertTrue(core.four.choices(n).isNotEmpty())
    }
    @Test fun mewCanCopyBenchedAttacksButMustPayPrintedCost() {
        val mew=mon("30C",66,"mew",listOf(id("MEE",13)))
        val s=state(mew).copy(human=state(mew).human.copy(bench=listOf(mon("PBL",39,"ally"))))
        assertTrue(RulesSupport.attacks(s,PlayerId.HUMAN,mew).any { it.id.startsWith("mew:ally:") && it.cost==listOf(EnergyType.PSYCHIC) })
    }
    @Test fun legendaryPyroductConsumesBothCardsAsOneStadium() {
        val s=state().copy(turn=TurnState(4,PlayerId.BOT,drawPending=false),
            botPrivateHand=listOf(id("DLR",94),id("DLR",95)))
        assertTrue(core.four.trainerAllowed(s,CardCatalog.find(id("DLR",94))!!)!!)
        val played=core.four.playPairedStadium(s,GameAction.PlayTrainer(id("DLR",94)))
        assertEquals(0,played.botPrivateHand.size)
        assertEquals(id("DLR",95),played.stadium!!.otherHalf)
        assertTrue(played.turn.stadiumPlayed)
        assertEquals(2,CardAccounting.count(played,PlayerId.BOT).stadium)
    }
    @Test fun megaRayquazaRulersRoarTakesOnlyTopFourAndReturnsOthersBottom() {
        val ray=mon("DLR",84,"ray")
        val cards=listOf(id("MEE",2),id("DLR",90),id("MEE",4),id("MEG",104),id("PFL",14))
        val s=state().copy(turn=TurnState(4,PlayerId.BOT,drawPending=false),
            bot=state().bot.copy(bench=listOf(ray),knownDeckCount=5),
            virtualBot=VirtualBotZones(cards,emptyList(),42),
            effects=listOf(EffectStep("four-ruler",PlayerId.BOT,4,sourceId="ray")))
        val chosen=core.four.choices(s).first { (it.action as GameAction.ResolveEffect).cardId==id("MEE",2) }
        val done=core.four.resolve(s,chosen.action as GameAction.ResolveEffect)
        assertEquals(4,done.bot.knownDeckCount)
        assertEquals(4,done.virtualBot!!.deck.size)
        assertTrue(done.bot.bench.single().energies.any { it.cardId==id("MEE",2) })
        assertEquals(id("PFL",14),done.virtualBot!!.deck.first())
        assertFalse(done.virtualBot!!.deck.contains(id("MEE",2)))
    }
    @Test fun ciphermaniacSearchesTwoAndReordersVirtualDeckTop() {
        val start=listOf(id("MEE",2),id("MEE",4),id("DLR",90),id("PFL",14))
        val s=state().copy(turn=TurnState(4,PlayerId.BOT,drawPending=false),
            bot=state().bot.copy(knownDeckCount=4),
            virtualBot=VirtualBotZones(start,emptyList(),42),
            effects=listOf(EffectStep("four-cipher-find",PlayerId.BOT,2)))
        val first=core.four.resolve(s,GameAction.ResolveEffect(id("MEE",2)))
        assertEquals("four-cipher-find",first.effects.first().kind)
        val second=core.four.resolve(first,GameAction.ResolveEffect(id("MEE",4)))
        assertEquals("four-cipher-order",second.effects.first().kind)
        val completed=core.four.resolve(second,GameAction.ResolveEffect(id("MEE",4)))
        assertEquals(listOf(id("MEE",4),id("MEE",2)),completed.virtualBot!!.deck.take(2))
        assertEquals(4,completed.bot.knownDeckCount)
    }
    @Test fun explorersGuidanceChoosesTwoFromSixAndDiscardsTheOtherFour() {
        val top=listOf(id("MEE",2),id("MEE",4),id("DLR",90),id("PFL",14),id("MEG",104),id("MEE",11))
        val s=state().copy(turn=TurnState(4,PlayerId.BOT,drawPending=false),
            bot=state().bot.copy(knownDeckCount=6),
            virtualBot=VirtualBotZones(top,emptyList(),42),
            effects=listOf(EffectStep("four-explorers-look",PlayerId.BOT,6)))
        val looked=core.four.automatic(s)!!
        assertEquals("four-explorers-choose",looked.effects.first().kind)
        val first=core.four.resolve(looked,GameAction.ResolveEffect(id("MEE",2)))
        val second=core.four.resolve(first,GameAction.ResolveEffect(id("MEE",4)))
        assertEquals(0,second.bot.knownDeckCount)
        assertTrue(second.virtualBot!!.deck.isEmpty())
        assertEquals(2,second.botPrivateHand.size)
        assertEquals(4,second.bot.discard.size)
    }
    @Test fun boomerangReturnsFromOwnAttackDiscardButNotFromOpponentsAttack() {
        val attached=mon("SCR",58,"slow",listOf(id("TWM",166)))
        val s=state(attached).copy(betweenTurns=true,
            effects=listOf(EffectStep("four-return-energy",PlayerId.HUMAN,sourceId="slow")))
        val after=s.copy(human=s.human.copy(active=attached.copy(energies=emptyList()),
            discard=listOf(id("TWM",166))))
        val result=core.four.afterAction(s,after,GameAction.ResolveEffect(option="pick"))
        assertTrue(result.human.discard.isEmpty())
        assertEquals(1,result.human.active!!.energies.size)
        val opponent=core.four.afterAction(s.copy(turn=s.turn.copy(actor=PlayerId.BOT)),after,GameAction.ResolveEffect(option="pick"))
        assertEquals(0,opponent.human.active!!.energies.size)
    }
    @Test fun zeraoraSnipeBenchedExOnlyAndDiscardAllAttachedEnergy() {
        val z=mon("DRI",78,"zer",List(3){id("MEE",4)})
        val attack=CardCatalog.find(id("DRI",78))!!.attacks[1]
        val s=state(z).copy(bot=state().bot.copy(bench=listOf(mon("MEG",104,"ex"))))
        val n=core.four.attackOverride(s,GameAction.Attack("zer",attack.id,targetId="ex"),attack)!!
        assertEquals(210,n.bot.bench.single().damage)
        assertEquals(0,n.human.active!!.energies.size)
        assertEquals(3,n.human.discard.size)
    }
}
