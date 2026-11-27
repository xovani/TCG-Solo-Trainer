package br.com.solotrainer.domain

/** Operações nativas revisadas; todas as escolhas passam pela enumeração legal. */
class NovemberEffects(private val core: DeckEffects, private val catalog: CardLookup, private val nextId: () -> String) {
    private fun card(id: CardId) = catalog.find(id)!!
    private fun field(s: GameState, p: PlayerId, f: (PokemonInPlay) -> PokemonInPlay): GameState {
        val b=s.board(p);return s.withBoard(p,b.copy(active=b.active?.let(f),bench=b.bench.map(f)))
    }
    private fun hand(s: GameState,p:PlayerId)=if(p==PlayerId.BOT)s.botPrivateHand else CardCatalog.cardsFor(s,p).filter { RulesSupport.remaining(s,p,it.id)>0 }.map { it.id }.takeIf { s.human.handCount>0 }.orEmpty()
    private fun deck(s:GameState,p:PlayerId)=CardCatalog.cardsFor(s,p).filter { RulesSupport.remaining(s,p,it.id)>0 && (p!=PlayerId.BOT || s.virtualBot==null || s.virtualBot.deck.any { id->catalogKey(id)==catalogKey(it.id) }) }.map { it.id }.distinctBy(::catalogKey).sortedBy(::catalogKey)
    private fun addHand(s:GameState,p:PlayerId,id:CardId)=if(p==PlayerId.BOT)s.copy(botPrivateHand=s.botPrivateHand+id) else s.withBoard(p,s.human.copy(handCount=s.human.handCount+1))
    private fun fromDeck(s:GameState,p:PlayerId,id:CardId):GameState {
        require(deck(s,p).any { catalogKey(it)==catalogKey(id) });val b=s.board(p)
        val n=s.withBoard(p,b.copy(knownDeckCount=b.knownDeckCount!!-1))
        return if(p==PlayerId.BOT && n.virtualBot!=null)n.copy(virtualBot=n.virtualBot.copy(deck=VirtualBot.remove(n.virtualBot.deck,id))) else n
    }
    private fun shuffle(s:GameState,p:PlayerId)=if(p==PlayerId.BOT && s.virtualBot!=null)s.copy(virtualBot=VirtualBot.shuffled(s.virtualBot,s.virtualBot.deck)) else s
    private fun fossil(p:PokemonInPlay)=card(p.cardId).effect=="skull-fossil"
    fun handles(step:EffectStep)=step.kind.startsWith("nov-") || step.kind=="coin" && step.sourceId?.startsWith("nov:")==true
    fun allowed(s:GameState,c:CardDefinition):Boolean? {
        val p=s.turn.actor;val b=s.board(p);val code=c.effect
        val n=b.knownDeckCount?:0
        return when(code){
            "lacey","youngster","emcee","naveen"->n>0
            "crispin","salvatore","bug-set"->n>0
            "tarragon"->b.discard.any { core.matches(card(it),"tarragon") }
            "rosa"->b.prizesRemaining>s.otherBoard(p).prizesRemaining && RulesSupport.inPlay(b).any { card(it.cardId).stage==2 } && b.discard.any { card(it).copyLimit==60 && card(it).energyType!=null }
            "crushing-hammer"->RulesSupport.inPlay(s.otherBoard(p)).any { it.energies.isNotEmpty() }
            "energy-swatter","emma"->core.handSize(s,p.opponent())>0
            "maximum-belt","haban-berry","thick-scale"->RulesSupport.inPlay(b).any { it.tool==null }
            "risky-ruins","lumiose","prism-tower"->!s.turn.stadiumPlayed && s.stadium?.let { card(it.cardId).identityName }!=c.identityName
            "skull-fossil"->b.bench.size<RulesSupport.benchLimit(s,p)
            else->null
        }
    }
    fun trainerSteps(s:GameState,code:String):List<EffectStep>? {
        val p=s.turn.actor
        fun step(k:String,n:Int=1,filter:String="any",optional:Boolean=false)=EffectStep(k,p,n,filter,optional=optional)
        return when(code){
            "lacey"->listOf(step("shuffle-hand"),step("draw",if(s.otherBoard(p).prizesRemaining<=3)8 else 4))
            "youngster"->listOf(step("shuffle-hand"),step("draw",5))
            "emcee"->listOf(step("draw",if(s.otherBoard(p).prizesRemaining<=3)4 else 2))
            "tarragon"->listOf(step("recover",4,"tarragon",true))
            "rosa"->listOf(step("nov-rosa"))
            "crispin"->listOf(step("nov-crispin-search",2,optional=true))
            "salvatore"->listOf(step("nov-salvatore",optional=true))
            "bug-set"->listOf(EffectStep("dialga-top",p,minOf(7,s.board(p).knownDeckCount!!),sourceId="bug-set"))
            "crushing-hammer"->listOf(EffectStep("coin",p,sourceId="nov:hammer"))
            "energy-swatter","emma"->listOf(EffectStep(if(p.opponent()==PlayerId.HUMAN)"training-reveal-hand" else "nov-${if(code=="emma")"emma" else "swatter"}",p,
                sourceId="nov-${if(code=="emma")"emma" else "swatter"}",chosen=if(p.opponent()==PlayerId.BOT)s.botPrivateHand else emptyList()))
            "naveen"->listOf(step("nov-naveen",optional=true))
            "skull-fossil"->listOf(step("nov-fossil-play"))
            else->null
        }
    }
    fun abilityAllowed(s:GameState,p:PlayerId,pokemon:PokemonInPlay):Boolean?=when(card(pokemon.cardId).ability){
        "cynthia-search"->(s.board(p).knownDeckCount?:0)>0
        "evolution-guidance"->pokemon.energies.isNotEmpty() && (s.board(p).knownDeckCount?:0)>0
        else->null
    }
    fun abilitySteps(s:GameState,pokemon:PokemonInPlay):List<EffectStep>?=when(card(pokemon.cardId).ability){
        "cynthia-search"->listOf(EffectStep("search",s.turn.actor,filter="cynthia",optional=true))
        "evolution-guidance"->listOf(EffectStep("search",s.turn.actor,filter="evolution",optional=true))
        else->null
    }
    fun attackSteps(s:GameState,attack:AttackDefinition):List<EffectStep>? {
        val p=s.turn.actor;val a=s.board(p).active!!
        return when(attack.effect){
            "item-lock"->emptyList()
            "dig-shield","crunch-coin","imitate-opponent"->listOf(EffectStep("coin",p,sourceId="nov:${attack.effect}:${a.instanceId}"))
            "stony-kick"->listOf(EffectStep("nov-stony",p))
            "earthquake"->listOf(EffectStep("nov-earthquake",p))
            "abundant-harvest"->listOf(EffectStep("attach-discard",p,filter="fighting",sourceId=a.instanceId))
            "call-family"->listOf(EffectStep("search",p,minOf(2,RulesSupport.benchLimit(s,p)-s.board(p).bench.size),"basic-pokemon","bench",true))
            "push-down"->if(!RulesSupport.protectedFromAttackEffects(s,p.opponent(),s.otherBoard(p).active!!))listOf(EffectStep("switch",p.opponent())) else emptyList()
            "gaia-impact"->listOf(EffectStep("nov-discard-attacker-energy",p,sourceId=a.instanceId))
            "land-collapse"->listOf(EffectStep("dialga-mill",p.opponent(),minOf(if("ancient-supporter" in s.usedAbilities)4 else 1,s.otherBoard(p).knownDeckCount?:0),sourceId="attack"))
            else->null
        }
    }
    fun stadiumAllowed(s:GameState):Boolean {
        val c=s.stadium?.let { card(it.cardId).effect };val b=s.board(s.turn.actor)
        return "nov-stadium" !in s.usedAbilities && when(c){
            "prism-tower"->core.handSize(s,s.turn.actor)>=2 && (b.knownDeckCount?:0)>0
            "lumiose"->b.bench.size<RulesSupport.benchLimit(s,s.turn.actor) && (b.knownDeckCount?:0)>0
            else->false
        }
    }
    fun stadiumSteps(s:GameState):GameState {
        require(stadiumAllowed(s));val p=s.turn.actor
        val steps=if(card(s.stadium!!.cardId).effect=="prism-tower")listOf(EffectStep("discard",p,2),EffectStep("draw",p))
            else listOf(EffectStep("search",p,filter="basic-pokemon",destination="bench",optional=true),EffectStep("nov-end-turn",p))
        return core.normalize(s.copy(usedAbilities=s.usedAbilities+"nov-stadium",effects=steps))
    }
    private fun opponentAttacks(s:GameState):List<AttackDefinition> {
        val p=s.otherBoard(s.effects.first().player).active?:return emptyList()
        return card(p.cardId).attacks+p.tool?.let { card(it).attacks }.orEmpty()
    }
    private fun nested(s:GameState):List<AttackDefinition> {
        val step=s.effects.first();val printed=opponentAttacks(s).first { it.id==step.sourceId }
        return RulesSupport.expandCopiedAttack(s,step.player,s.board(step.player).active!!,printed)
            .filterNot { RulesSupport.attackBlocked(s,s.board(step.player).active!!,it) }
    }
    fun choices(s:GameState):List<LegalAction> {
        val step=s.effects.first();val p=step.player;val b=s.board(p);val out=mutableListOf<LegalAction>()
        fun add(text:String,id:CardId?=null,target:String?=null,option:String="pick") { out+=LegalAction("${step.kind}:$id:$target:$option",GameAction.ResolveEffect(id,target,option),text) }
        when(step.kind){
            "coin"->{add("Informe Cara da moeda física.",option="heads");add("Informe Coroa da moeda física.",option="tails")}
            "nov-rosa"->RulesSupport.inPlay(b).filter { card(it.cardId).stage==2 }.forEach { add("Escolha ${catalog.label(it.cardId)} para receber até duas Energias básicas.",target=it.instanceId) }
            "nov-crispin-search"->deck(s,p).filter { card(it).copyLimit==60 && card(it).energyType!=null && step.chosen.none { chosen->card(chosen).energyType==card(it).energyType } && step.chosen.size<2 }.forEach { add("Procure e revele ${catalog.label(it)}; tipos diferentes.",id=it) }
            "nov-crispin-hand"->step.chosen.forEach { add("Coloque ${catalog.label(it)} na mão; a outra Energia será ligada.",id=it) }
            "nov-crispin-attach"->RulesSupport.inPlay(b).forEach { add("Ligue ${catalog.label(step.chosen.single())} a ${catalog.label(it.cardId)}.",target=it.instanceId) }
            "nov-salvatore"->deck(s,p).filter { card(it).category==CardCategory.POKEMON && card(it).evolvesFrom!=null && card(it).ability==null }.forEach { id->
                RulesSupport.inPlay(b).filter { it.lastEvolvedOnTurn!=s.turn.number && card(id).evolvesFrom==card(it.cardId).identityName }.forEach { add("Procure e evolua ${catalog.label(it.cardId)} para ${catalog.label(id)}; embaralhe ao concluir.",id,it.instanceId) }
            }
            "nov-hammer","nov-crunch"->RulesSupport.inPlay(s.otherBoard(p)).filter { step.kind!="nov-crunch" || it==s.otherBoard(p).active }.forEach { target->
                target.energies.forEach { add("Descarte ${catalog.label(it.cardId)} de ${catalog.label(target.cardId)}.",target=target.instanceId,option=it.instanceId) }
            }
            "nov-stony"->s.otherBoard(p).bench.forEach { add("Cause 20 de dano a ${catalog.label(it.cardId)} no Banco, sem Fraqueza/Resistência.",target=it.instanceId) }
            "nov-swatter"->{val revealed=if(p.opponent()==PlayerId.BOT)s.botPrivateHand else step.chosen
                revealed.distinctBy(::catalogKey).filter { card(it).category==CardCategory.ENERGY }.forEach { add("Coloque ${catalog.label(it)} da mão revelada no fundo do baralho.",id=it) }
            }
            "nov-naveen"->{hand(s,p).distinctBy(::catalogKey).forEach { add("Descarte ${catalog.label(it)} antes de comprar até cinco.",id=it) }
                if(core.handSize(s,p)<5)add("Concluir descartes e comprar até cinco cartas.",option="finish")
            }
            "nov-copy"->{val active=s.otherBoard(p).active
                if(active!=null)opponentAttacks(s).filterNot { RulesSupport.attackBlocked(s,b.active!!,it) }.forEach { attack-> add("Copie ${attack.name} de ${catalog.label(active.cardId)}; o texto e as restrições serão respeitados.",option=attack.id) }
            }
            "nov-copy-nested"->nested(s).forEach { add("Use ${it.name} como o ataque copiado.",option=it.id) }
            "nov-latios"->b.bench.forEach { source->source.energies.forEach { add("Mova ${catalog.label(it.cardId)} de ${catalog.label(source.cardId)} ao Ativo.",target=source.instanceId,option=it.instanceId) } }
        }
        if(step.optional && step.kind!="nov-naveen" || step.kind=="nov-latios")add("Concluir efeito e embaralhar quando indicado.",option="finish")
        return out
    }
    fun resolve(s:GameState,a:GameAction.ResolveEffect):GameState {
        require(choices(s).any { it.action==a }) { "Escolha incompatível com o efeito." }
        val step=s.effects.first();val p=step.player;val rest=s.effects.drop(1)
        fun done(n:GameState=s)=n.copy(effects=rest)
        if(step.kind=="coin") {
            if(a.option=="tails")return done()
            return when(step.sourceId!!.substringAfter("nov:").substringBefore(':')){
                "dig-shield"->done(s.copy(attackShields=s.attackShields+(s.board(p).active!!.instanceId to s.turn.number+1)))
                "hammer"->s.copy(effects=listOf(EffectStep("nov-hammer",p))+rest)
                "crunch-coin"->if(!RulesSupport.protectedFromAttackEffects(s,p.opponent(),s.otherBoard(p).active!!))s.copy(effects=listOf(EffectStep("nov-crunch",p))+rest) else done()
                "imitate-opponent"->s.copy(effects=listOf(EffectStep("nov-copy",p))+rest)
                else->error("Moeda sem tratamento revisado.")
            }
        }
        if(a.option=="finish")return when(step.kind){
            "nov-crispin-search"->when(step.chosen.size){
                0->done(shuffle(s,p))
                1->done(shuffle(addHand(fromDeck(s,p,step.chosen.single()),p,step.chosen.single()),p))
                else->s.copy(effects=listOf(step.copy(kind="nov-crispin-hand",optional=false))+rest)
            }
            "nov-naveen"->s.copy(effects=listOf(EffectStep("draw-to",p,5))+rest)
            else->done(shuffle(s,p))
        }
        return when(step.kind){
            "nov-rosa"->s.copy(effects=listOf(EffectStep("attach-discard",p,2,"energy",optional=true,sourceId=a.targetId))+rest)
            "nov-crispin-search"->{val chosen=step.chosen+a.cardId!!
                s.copy(effects=listOf(step.copy(kind=if(chosen.size==2)"nov-crispin-hand" else step.kind,chosen=chosen,optional=chosen.size<2))+rest)
            }
            "nov-crispin-hand"->{val id=a.cardId!!;val remaining=VirtualBot.remove(step.chosen,id)
                addHand(fromDeck(s,p,id),p,id).copy(effects=listOf(step.copy(kind="nov-crispin-attach",chosen=remaining,optional=false))+rest)
            }
            "nov-crispin-attach"->{val id=step.chosen.single();val n=field(fromDeck(s,p,id),p){if(it.instanceId==a.targetId)it.copy(energies=it.energies+AttachedEnergy(nextId(),id)) else it}
                done(shuffle(n,p))
            }
            "nov-salvatore"->done(shuffle(core.evolve(fromDeck(s,p,a.cardId!!),p,a.targetId!!,a.cardId),p))
            "nov-hammer","nov-crunch"->{val target=RulesSupport.inPlay(s.otherBoard(p)).first { it.instanceId==a.targetId };val energy=target.energies.first { it.instanceId==a.option }
                if(RulesSupport.protectedFromAttackEffects(s,p.opponent(),target) && step.kind=="nov-crunch")done() else {
                    val n=field(s,p.opponent()){if(it.instanceId==target.instanceId)it.copy(energies=it.energies-energy) else it};done(n.withBoard(p.opponent(),n.otherBoard(p).copy(discard=n.otherBoard(p).discard+energy.cardId)))
                }
            }
            "nov-stony"->{val target=s.otherBoard(p).bench.first { it.instanceId==a.targetId }
                val attack=AttackDefinition("stony-bench","Chute Rochoso",emptyList(),20)
                val amount=RulesSupport.attackDamage(s,p,attack,target)
                done(field(s,p.opponent()){if(it.instanceId==a.targetId)it.copy(damage=it.damage+amount) else it})
            }
            "nov-swatter"->{val other=p.opponent();val id=a.cardId!!;val n=core.consume(s,other,id);val b=n.board(other)
                var moved=n.withBoard(other,b.copy(knownDeckCount=b.knownDeckCount!!+1))
                if(other==PlayerId.BOT && moved.virtualBot!=null)moved=moved.copy(virtualBot=moved.virtualBot.copy(deck=moved.virtualBot.deck+id))
                done(moved)
            }
            "nov-naveen"->{val id=a.cardId!!;val n=core.consume(s,p,id);n.withBoard(p,n.board(p).copy(discard=n.board(p).discard+id))}
            "nov-copy"->{val attack=opponentAttacks(s).first { it.id==a.option }
                val base=done();val active=base.board(p).active!!
                // Copies that delegate to another attack use the current owner's eligible attacks.
                val options=RulesSupport.expandCopiedAttack(base,p,active,attack)
                if(options.size==1)core.attack(base,GameAction.Attack(active.instanceId,options.single().id),options.single())
                else if(options.isEmpty())base else base.copy(effects=listOf(EffectStep("nov-copy-nested",p,chosen=emptyList(),sourceId=attack.id))+rest)
            }
            "nov-copy-nested"->{val attack=nested(s).first { it.id==a.option };core.attack(done(),GameAction.Attack(s.board(p).active!!.instanceId,attack.id),attack)}
            "nov-latios"->{val source=s.board(p).bench.first { it.instanceId==a.targetId };val energy=source.energies.first { it.instanceId==a.option };val active=s.board(p).active!!
                field(s,p){when(it.instanceId){source.instanceId->it.copy(energies=it.energies-energy);active.instanceId->it.copy(energies=it.energies+energy);else->it}}.copy(usedAbilities=s.usedAbilities+"${step.sourceId}:lustrous-assist")
            }
            else->error("Efeito não implementado: ${step.kind}")
        }
    }
    fun automatic(s:GameState):GameState? {
        val step=s.effects.firstOrNull()?:return null;val p=step.player;val rest=s.effects.drop(1)
        return when(step.kind){
            "nov-emma"->s.copy(effects=listOf(EffectStep("draw",p,step.chosen.count { card(it).category==CardCategory.POKEMON }))+rest)
            "nov-fossil-play"->{val b=s.board(p);val id=b.discard.last { card(it).effect=="skull-fossil" };val index=b.discard.indexOfLast { catalogKey(it)==catalogKey(id) }
                s.withBoard(p,b.copy(discard=b.discard.filterIndexed { i,_->i!=index },bench=b.bench+PokemonInPlay(nextId(),id,s.turn.number))).copy(effects=rest)
            }
            "nov-earthquake"->{var n=s
                s.board(p).bench.forEach { target->
                    // Dano ao próprio Banco: sem Fraqueza/Resistência; Tera continua protegendo o Banco.
                    val amount=if(card(target.cardId).tera)0 else 10
                    n=field(n,p){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+amount) else it}
                };n.copy(effects=rest)
            }
            "nov-discard-attacker-energy"->{val target=RulesSupport.inPlay(s.board(p)).firstOrNull { it.instanceId==step.sourceId }?:return s.copy(effects=rest)
                val n=field(s,p){if(it.instanceId==target.instanceId)it.copy(energies=emptyList()) else it}
                n.withBoard(p,n.board(p).copy(discard=n.board(p).discard+target.energies.map { it.cardId })).copy(effects=rest)
            }
            "nov-end-turn"->s.copy(effects=rest,betweenTurns=true,checkupPending=true)
            else->null
        }
    }
    fun discardFossil(s:GameState,id:String):GameState {
        val p=s.turn.actor;val b=s.board(p);val target=RulesSupport.inPlay(b).first { it.instanceId==id && fossil(it) }
        return s.withBoard(p,b.copy(active=b.active?.takeUnless { it.instanceId==id },bench=b.bench.filterNot { it.instanceId==id },discard=b.discard+target.cardId+target.evolutionStack+target.energies.map { it.cardId }+listOfNotNull(target.tool)))
    }
    fun afterAction(before:GameState,after:GameState,action:GameAction):GameState {
        var n=after
        for(p in PlayerId.entries){
            val old=before.board(p);val current=n.board(p)
            val gained=old.prizesRemaining-current.prizesRemaining
            if(gained>0 && p==before.turn.actor && (before.prizeClaimsDuringTurn[p]?:0)>0){val key="${p.name}:${before.turn.number}";n=n.copy(prizeGains=n.prizeGains+(key to ((n.prizeGains[key]?:0)+gained)))}
            val active=current.active
            val oldActive=old.active
            if(oldActive!=null && (current.active?.instanceId!=oldActive.instanceId || current.active?.cardId!=oldActive.cardId))n=n.copy(attackShields=n.attackShields-oldActive.instanceId)
            if(active!=null && old.bench.any { it.instanceId==active.instanceId }){
                n=n.copy(benchToActiveTurn=n.benchToActiveTurn+(active.instanceId to before.turn.number))
                if(p==before.turn.actor && card(active.cardId).identityName=="Mega Latias ex"){
                    val triggers=RulesSupport.inPlay(current).filter { card(it.cardId).ability=="lustrous-assist" && "${it.instanceId}:lustrous-assist" !in n.usedAbilities }
                        .map { EffectStep("nov-latios",p,optional=true,sourceId=it.instanceId) }
                    n=n.copy(effects=n.effects+triggers)
                }
            }
            if(before.stadium?.let { card(it.cardId).effect }=="risky-ruins" && p==before.turn.actor){
                val oldIds=RulesSupport.inPlay(old).map { it.instanceId }.toSet()
                n=field(n,p){if(it.instanceId !in oldIds && it in current.bench && (card(it.cardId).basic || fossil(it)) && card(it.cardId).type!=EnergyType.DARKNESS)it.copy(damage=it.damage+20) else it}
            }
        }
        // O histórico continua completo nos eventos; os índices de consulta guardam só turnos relevantes.
        if(n.turn.number!=before.turn.number)n=n.copy(
            itemLocks=n.itemLocks.filterValues { it>=n.turn.number },
            attackShields=n.attackShields.filterValues { it>=n.turn.number },
            benchToActiveTurn=n.benchToActiveTurn.filterValues { it>=n.turn.number },
            prizeGains=n.prizeGains.filterKeys { (it.substringAfterLast(':').toIntOrNull()?:0)>=n.turn.number-1 })
        return n
    }

}
