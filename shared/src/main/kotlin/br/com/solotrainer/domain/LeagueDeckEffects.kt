package br.com.solotrainer.domain

/** Reviewed continuations for Hydrapple, Greninja and the LAIC list. No downloaded text executes. */
class LeagueDeckEffects(private val core:DeckEffects,private val catalog:CardLookup,private val nextId:()->String) {
    private fun card(id:CardId)=catalog.find(id)!!
    private fun field(s:GameState,p:PlayerId,f:(PokemonInPlay)->PokemonInPlay):GameState {
        val b=s.board(p);return s.withBoard(p,b.copy(active=b.active?.let(f),bench=b.bench.map(f)))
    }
    private fun deck(s:GameState,p:PlayerId)=if(p==PlayerId.BOT && s.virtualBot!=null)s.virtualBot.deck else CardCatalog.cardsFor(s,p).filter{RulesSupport.remaining(s,p,it.id)>0}.map{it.id}
    private fun hand(s:GameState,p:PlayerId)=if(p==PlayerId.BOT)s.botPrivateHand else if(s.human.handCount>0)CardCatalog.cardsFor(s,p).filter{RulesSupport.remaining(s,p,it.id)>0}.map{it.id} else emptyList()
    private fun grass(id:CardId)=card(id).copyLimit==60 && card(id).energyType==EnergyType.GRASS
    private fun removeDeck(s:GameState,p:PlayerId,id:CardId):GameState {
        require(id in deck(s,p));val b=s.board(p)
        val n=s.withBoard(p,b.copy(knownDeckCount=b.knownDeckCount!!-1))
        return if(p==PlayerId.BOT && n.virtualBot!=null)n.copy(virtualBot=n.virtualBot.copy(deck=VirtualBot.remove(n.virtualBot.deck,id))) else n
    }
    private fun shuffle(s:GameState,p:PlayerId)=if(p==PlayerId.BOT && s.virtualBot!=null)s.copy(virtualBot=VirtualBot.shuffled(s.virtualBot,s.virtualBot.deck)) else s
    fun handles(step:EffectStep)=step.kind.startsWith("league-")
    fun trainerAllowed(s:GameState,p:PlayerId,code:String):Boolean?=when(code) {
        "league-colress"->(s.board(p).knownDeckCount?:0)>0
        "league-cyclone"->RulesSupport.inPlay(s.board(p)).isNotEmpty()
        "league-n-castle","league-vitality","league-grand-tree"->!s.turn.stadiumPlayed && s.stadium?.let{card(it.cardId).effect}!=code
        else->null
    }
    fun trainerSteps(s:GameState,code:String):List<EffectStep>?=when(code) {
        "league-colress"->listOf(EffectStep("search",s.turn.actor,filter="Stadium",optional=true),EffectStep("search",s.turn.actor,filter="any-energy",optional=true))
        "league-cyclone"->listOf(EffectStep("league-cyclone",s.turn.actor))
        else->null
    }
    fun abilityAllowed(s:GameState,p:PlayerId,poke:PokemonInPlay):Boolean?=when(card(poke.cardId).ability) {
        "league-ripening"->hand(s,p).any(::grass) && RulesSupport.inPlay(s.board(p)).isNotEmpty()
        "league-cursed-50","league-cursed-130"->RulesSupport.inPlay(s.otherBoard(p)).isNotEmpty()
        "league-wild-growth","league-festival"->false // Continuous abilities, not activated actions.
        else->null
    }
    fun abilitySteps(s:GameState,poke:PokemonInPlay):List<EffectStep>?=when(card(poke.cardId).ability) {
        "league-ripening"->listOf(EffectStep("league-ripen",s.turn.actor,sourceId=poke.instanceId))
        "league-cursed-50","league-cursed-130"->listOf(EffectStep("league-cursed",s.turn.actor,sourceId=poke.instanceId,amount=if(card(poke.cardId).ability=="league-cursed-50")50 else 130))
        else->null
    }
    fun stadiumAllowed(s:GameState)=s.stadium?.let{card(it.cardId).effect}=="league-grand-tree" && "league:grand-tree" !in s.usedAbilities && s.turn.number>2 &&
        RulesSupport.inPlay(s.board(s.turn.actor)).any{card(it.cardId).basic && it.enteredOnTurn<s.turn.number && it.lastEvolvedOnTurn!=s.turn.number}
    fun stadiumSteps(s:GameState)=s.copy(usedAbilities=s.usedAbilities+"league:grand-tree",effects=s.effects+EffectStep("league-grand-source",s.turn.actor,optional=true))
    fun attackOverride(s:GameState,attack:AttackDefinition):GameState?=if(attack.effect=="league-mirage")s.copy(betweenTurns=true,checkupPending=true,
        effects=s.effects+EffectStep("league-mirage-cost",s.turn.actor,2,sourceId=s.board(s.turn.actor).active!!.instanceId)) else null
    fun attackSteps(s:GameState,attack:AttackDefinition):List<EffectStep>? {
        val p=s.turn.actor;val target=s.otherBoard(p).active
        return when(attack.effect) {
            "league-draw-one"->listOf(EffectStep("draw",p))
            "league-search-three"->listOf(EffectStep("search",p,3,"pokemon",optional=true))
            "league-celebi-search"->listOf(EffectStep("search",p,3,"league-grass-or-stadium",optional=true))
            "league-duskull"->listOf(EffectStep("league-duskull",p,3,optional=true))
            "league-jetting"->if(s.otherBoard(p).bench.isNotEmpty())listOf(EffectStep("league-jetting",p)) else emptyList()
            "league-growl","league-sleep"->if(target!=null && !RulesSupport.protectedFromAttackEffects(s,p.opponent(),target))listOf(EffectStep(attack.effect,p,sourceId=target.instanceId)) else emptyList()
            "league-hand50","league-syrup","league-wave","league-nebula"->emptyList()
            else->null
        }
    }
    fun choices(s:GameState):List<LegalAction> {
        val st=s.effects.first();val p=st.player;val b=s.board(p);val result=mutableListOf<LegalAction>()
        fun add(id:CardId?=null,target:String?=null,option:String="pick",text:String) {
            result+=LegalAction("${st.kind}:$id:$target:$option",GameAction.ResolveEffect(id,target,option),text)
        }
        when(st.kind) {
            "league-ripen"->hand(s,p).distinct().filter(::grass).forEach{id->RulesSupport.inPlay(b).forEach{add(id,it.instanceId,text="Ligue ${catalog.label(id)} a ${catalog.label(it.cardId)} e cure 30 de dano.")}}
            "league-cursed"->RulesSupport.inPlay(s.otherBoard(p)).forEach{add(target=it.instanceId,text="Coloque ${st.amount/10} marcadores em ${catalog.label(it.cardId)}; o usuário da habilidade será nocauteado.")}
            "league-cyclone"->RulesSupport.inPlay(b).forEach{add(target=it.instanceId,text="Devolva ${catalog.label(it.cardId)} e todos os seus anexos à mão.")}
            "league-duskull"->if(b.bench.size<RulesSupport.benchLimit(s,p))b.discard.distinct().filter{card(it).identityName=="Duskull"}.forEach{add(it,text="Coloque ${catalog.label(it)} do descarte no Banco.")}
            "league-mirage-cost"->RulesSupport.inPlay(b).firstOrNull{it.instanceId==st.sourceId}?.energies?.forEach{add(target=it.instanceId,option="discard",text="Descarte ${catalog.label(it.cardId)} para o ataque; faltam ${st.count} unidades de Energia.")}
            "league-mirage-target"->RulesSupport.inPlay(s.otherBoard(p)).filter{it.instanceId !in st.targets}.forEach{add(target=it.instanceId,text="Cause 120 de dano a ${catalog.label(it.cardId)}; escolha alvos diferentes.")}
            "league-jetting"->s.otherBoard(p).bench.forEach{add(target=it.instanceId,text="Cause 50 de dano a ${catalog.label(it.cardId)} no Banco.")}
            "league-grand-source"->RulesSupport.inPlay(b).filter{card(it.cardId).basic && it.enteredOnTurn<s.turn.number && it.lastEvolvedOnTurn!=s.turn.number}.forEach{add(target=it.instanceId,text="Árvore Grandiosa: escolha ${catalog.label(it.cardId)} para evoluir.")}
            "league-grand-one","league-grand-two"->{val source=RulesSupport.inPlay(b).firstOrNull{it.instanceId==st.sourceId}
                if(source!=null)deck(s,p).distinct().filter{card(it).evolvesFrom==card(source.cardId).identityName && card(it).stage==if(st.kind=="league-grand-one")1 else 2}.forEach{add(it,source.instanceId,text="Evolua para ${catalog.label(it)} pelo Estádio.")}}
        }
        if(st.optional)add(option="finish",text="Concluir sem escolher mais cartas; embaralhe quando necessário.")
        return result
    }
    fun resolve(s:GameState,a:GameAction.ResolveEffect):GameState {
        require(choices(s).any{it.action==a})
        val st=s.effects.first();val p=st.player;val rest=s.effects.drop(1)
        fun done(n:GameState=s)=n.copy(effects=rest)
        if(a.option=="finish")return done(shuffle(s,p))
        return when(st.kind) {
            "league-ripen"->{val id=a.cardId!!;val n=core.consume(s,p,id)
                done(field(n,p){if(it.instanceId==a.targetId)it.copy(energies=it.energies+AttachedEnergy(nextId(),id),damage=(it.damage-30).coerceAtLeast(0)) else it})}
            "league-cursed"->{val target=RulesSupport.inPlay(s.otherBoard(p)).first{it.instanceId==a.targetId}
                val n=if(RulesSupport.protectedFromCounters(s,p.opponent(),target,false))s else field(s,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+st.amount) else it}
                done(field(n,p){if(it.instanceId==st.sourceId)it.copy(damage=RulesSupport.effectiveHp(n,it)) else it})}
            "league-cyclone"->{val b=s.board(p);val target=RulesSupport.inPlay(b).first{it.instanceId==a.targetId}
                val returned=target.evolutionStack+target.cardId+target.energies.map{it.cardId}+listOfNotNull(target.tool)
                val n=s.withBoard(p,b.copy(active=b.active?.takeUnless{it.instanceId==target.instanceId},bench=b.bench.filterNot{it.instanceId==target.instanceId},handCount=b.handCount+if(p==PlayerId.HUMAN)returned.size else 0))
                done(if(p==PlayerId.BOT)n.copy(botPrivateHand=n.botPrivateHand+returned) else n)}
            "league-duskull"->{val b=s.board(p);val id=a.cardId!!;val at=b.discard.indexOf(id)
                val n=s.withBoard(p,b.copy(discard=b.discard.filterIndexed{i,_->i!=at},bench=b.bench+PokemonInPlay(nextId(),id,s.turn.number)))
                n.copy(effects=if(st.count>1)listOf(st.copy(count=st.count-1))+rest else rest)}
            "league-grand-source"->s.copy(effects=listOf(st.copy(kind="league-grand-one",sourceId=a.targetId))+rest)
            "league-grand-one","league-grand-two"->{val n=core.evolve(removeDeck(s,p,a.cardId!!),p,st.sourceId!!,a.cardId)
                if(st.kind=="league-grand-one")n.copy(effects=listOf(st.copy(kind="league-grand-two"))+rest) else done(shuffle(n,p))}
            "league-mirage-cost"->{val source=RulesSupport.inPlay(s.board(p)).first{it.instanceId==st.sourceId};val energy=source.energies.first{it.instanceId==a.targetId}
                val remaining=st.count-RulesSupport.energyContribution(s,p,source,energy)
                val n=field(s,p){if(it.instanceId==source.instanceId)it.copy(energies=it.energies-energy) else it}
                    .withBoard(p,s.board(p).copy(active=s.board(p).active?.let{if(it.instanceId==source.instanceId)it.copy(energies=it.energies-energy) else it},
                        bench=s.board(p).bench.map{if(it.instanceId==source.instanceId)it.copy(energies=it.energies-energy) else it},discard=s.board(p).discard+energy.cardId))
                n.copy(effects=listOf(if(remaining>0)st.copy(count=remaining) else st.copy(kind="league-mirage-target",count=minOf(2,RulesSupport.inPlay(n.otherBoard(p)).size),targets=emptyList()))+rest)}
            "league-mirage-target","league-jetting"->{val target=RulesSupport.inPlay(s.otherBoard(p)).first{it.instanceId==a.targetId}
                val attack=AttackDefinition("league-bench-damage","Dano do ataque",emptyList(),if(st.kind=="league-jetting")50 else 120)
                val amount=RulesSupport.attackDamage(s,p,attack,target)
                val n=field(s,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+amount) else it}
                    .copy(effects=if(st.kind=="league-mirage-target" && st.count>1)listOf(st.copy(count=st.count-1,targets=st.targets+target.instanceId))+rest else rest)
                core.attackToolTriggers(s,n)}
            else->error("Continuação indisponível")
        }
    }
    fun enforce(s:GameState):GameState {
        var n=s
        PlayerId.entries.forEach{p->n=field(n,p){poke->if(card(poke.cardId).type==EnergyType.WATER && poke.energies.any{card(it.cardId).effect=="league-bubbly"})poke.copy(conditions=emptySet(),paralyzedOnTurn=null) else poke}}
        return n
    }
    fun automatic(s:GameState):GameState? {
        val st=s.effects.firstOrNull()?:return null
        val rest=s.effects.drop(1)
        return when(st.kind) {
            "league-growl"->s.copy(attackReductions=s.attackReductions+("${st.sourceId}:${s.turn.number+1}" to 20),effects=rest)
            "league-sleep"->field(s,st.player.opponent()){if(it.instanceId==st.sourceId)it.copy(conditions=(it.conditions-setOf(SpecialCondition.CONFUSED,SpecialCondition.PARALYZED))+SpecialCondition.ASLEEP) else it}.copy(effects=rest)
            else->null
        }
    }
    fun afterAction(before:GameState,after:GameState,action:GameAction):GameState {
        var n=enforce(after)
        PlayerId.entries.forEach{p->val old=before.board(p).active
            if(old!=null && (n.board(p).active?.instanceId!=old.instanceId || n.board(p).active?.cardId!=old.cardId))n=n.copy(attackReductions=n.attackReductions.filterKeys{!it.startsWith(old.instanceId+":")})}
        n=n.copy(attackReductions=n.attackReductions.filterKeys{(it.substringAfterLast(':').toIntOrNull()?:0)>=n.turn.number})
        if(n.repeatAttackPokemon!=null && n.board(n.turn.actor).active?.instanceId!=n.repeatAttackPokemon)
            n=n.copy(repeatAttackPokemon=null,betweenTurns=true,checkupPending=true)
        return n
    }
    companion object {
        val trainerCapabilities=setOf("league-colress","league-cyclone","league-n-castle","league-vitality","league-grand-tree","league-bubbly","league-ignition")
        val abilityCapabilities=setOf("league-ripening","league-wild-growth","league-festival","league-cursed-50","league-cursed-130")
        val attackCapabilities=setOf("league-growl","league-sleep","league-draw-one","league-search-three","league-celebi-search","league-duskull","league-jetting","league-nebula","league-mirage","league-hand50","league-syrup","league-wave")
        fun endEnergy(s:GameState):GameState {
            val p=s.turn.actor;val b=s.board(p);val removed=RulesSupport.inPlay(b).flatMap{it.energies}.filter{s.cardLookup.find(it.cardId)?.effect=="league-ignition"}
            if(removed.isEmpty())return s
            val ids=removed.map{it.instanceId}.toSet()
            return s.withBoard(p,b.copy(active=b.active?.let{it.copy(energies=it.energies.filterNot{it.instanceId in ids})},bench=b.bench.map{it.copy(energies=it.energies.filterNot{it.instanceId in ids})},discard=b.discard+removed.map{it.cardId}))
        }
    }
}
