package br.com.solotrainer.domain

/** Deterministic continuations for the four user decks. Hidden-zone information is kept private. */
class FourDeckEffects(private val core: DeckEffects, private val catalog: CardLookup, private val newId: () -> String,
    private val coinFlip: () -> Boolean = { java.security.SecureRandom().nextBoolean() }) {
    private fun c(id: CardId): CardDefinition = requireNotNull(catalog.find(id))
    private fun eq(a: CardId, b: CardId) = catalogKey(a) == catalogKey(b)
    private fun field(s: GameState, p: PlayerId, change: (PokemonInPlay) -> PokemonInPlay): GameState {
        val b=s.board(p)
        return s.withBoard(p,b.copy(active=b.active?.let(change),bench=b.bench.map(change)))
    }
    private fun hand(s:GameState,p:PlayerId):List<CardId> =
        if(p==PlayerId.BOT)s.botPrivateHand
        else if(s.human.handCount>0)CardCatalog.cardsFor(s,p).filter { RulesSupport.remaining(s,p,it.id)>0 }.map { it.id }
        else emptyList()
    private fun deck(s:GameState,p:PlayerId):List<CardId> =
        if(p==PlayerId.BOT && s.virtualBot!=null)s.virtualBot.deck.distinctBy(::catalogKey)
        else CardCatalog.cardsFor(s,p).filter { RulesSupport.remaining(s,p,it.id)>0 }.map { it.id }
    private fun removeHand(s:GameState,p:PlayerId,id:CardId):GameState =
        if(p==PlayerId.BOT) s.copy(botPrivateHand=VirtualBot.remove(s.botPrivateHand,id))
        else s.copy(human=s.human.copy(handCount=s.human.handCount-1))
    private fun addHand(s:GameState,p:PlayerId,id:CardId):GameState =
        if(p==PlayerId.BOT)s.copy(botPrivateHand=s.botPrivateHand+id)
        else s.copy(human=s.human.copy(handCount=s.human.handCount+1))
    private fun takeDeck(s:GameState,p:PlayerId,id:CardId):GameState {
        val b=s.board(p);require((b.knownDeckCount?:0)>0)
        var n=s.withBoard(p,b.copy(knownDeckCount=b.knownDeckCount!!-1))
        if(p==PlayerId.BOT && n.virtualBot!=null) n=n.copy(virtualBot=n.virtualBot.copy(deck=VirtualBot.remove(n.virtualBot.deck,id)))
        return n
    }
    private fun shuffle(s:GameState,p:PlayerId):GameState =
        if(p==PlayerId.BOT && s.virtualBot!=null)s.copy(virtualBot=VirtualBot.shuffled(s.virtualBot,s.virtualBot.deck)) else s
    private fun addDeck(s:GameState,p:PlayerId,id:CardId,top:Boolean=false,shuffleIt:Boolean=false):GameState {
        val b=s.board(p)
        var n=s.withBoard(p,b.copy(knownDeckCount=b.knownDeckCount!!+1))
        if(p==PlayerId.BOT && n.virtualBot!=null){
            val z=n.virtualBot
            n=n.copy(virtualBot=if(shuffleIt) VirtualBot.shuffled(z,z.deck+id)
                else z.copy(deck=if(top)listOf(id)+z.deck else z.deck+id))
        }
        return n
    }
    private fun discardFromHand(s:GameState,p:PlayerId,id:CardId):GameState {
        val n=removeHand(s,p,id);val b=n.board(p)
        return n.withBoard(p,b.copy(discard=b.discard+id))
    }
    private fun discardedEnergy(s:GameState,p:PlayerId,instance:String):GameState {
        val target=RulesSupport.inPlay(s.board(p)).first { it.energies.any { e->e.instanceId==instance } }
        val energy=target.energies.first { it.instanceId==instance }
        val n=field(s,p){if(it.instanceId==target.instanceId)it.copy(energies=it.energies-energy) else it}
        return n.withBoard(p,n.board(p).copy(discard=n.board(p).discard+energy.cardId))
    }
    private fun energyToDeck(s:GameState,p:PlayerId,instance:String):GameState {
        val poke=RulesSupport.inPlay(s.board(p)).first { it.energies.any { e->e.instanceId==instance } }
        val energy=poke.energies.first { it.instanceId==instance }
        val n=field(s,p){if(it.instanceId==poke.instanceId)it.copy(energies=it.energies-energy) else it}
        return addDeck(n,p,energy.cardId,shuffleIt=true)
    }
    private fun removedTop(s:GameState,p:PlayerId,id:CardId):GameState {
        require(p!=PlayerId.BOT || s.virtualBot?.deck?.firstOrNull()?.let { eq(it,id) } == true)
        val n=takeDeck(s,p,id);val b=n.board(p)
        return n.withBoard(p,b.copy(discard=b.discard+id))
    }
    private fun complete(s:GameState)=s.copy(effects=s.effects.drop(1))
    private fun replace(s:GameState,step:EffectStep)=s.copy(effects=listOf(step)+s.effects.drop(1))
    private fun replaceBy(s:GameState,steps:List<EffectStep>)=s.copy(effects=steps+s.effects.drop(1))
    private fun basicEnergy(id:CardId,type:EnergyType?=null)=c(id).category==CardCategory.ENERGY && c(id).copyLimit==60 && (type==null||c(id).energyType==type)
    private fun pokemonFilter(id:CardId)=c(id).category==CardCategory.POKEMON
    fun handles(step:EffectStep)=step.kind.startsWith("four-") || step.kind=="coin" && step.sourceId?.startsWith("four:")==true

    fun trainerAllowed(s:GameState,c:CardDefinition):Boolean? {
        val p=s.turn.actor
        return when(c.effect){
            "legendary-pyroduct" -> {
                if(s.turn.stadiumPlayed || s.stadium?.let { this.c(it.cardId).identityName }==c.identityName)return false
                val mate=CardId("DLR",if(c.id.number.trimStart('0')=="94")"95" else "94")
                if(p==PlayerId.BOT)hand(s,p).any { eq(it,mate) }
                else s.human.handCount>=2 && RulesSupport.remaining(s,p,mate)>0
            }
            "area-zero","academy-night" -> !s.turn.stadiumPlayed && s.stadium?.let { this.c(it.cardId).identityName } != c.identityName
            "ciphermaniac" -> (s.board(p).knownDeckCount?:0)>=2
            "explorers-guidance" -> (s.board(p).knownDeckCount?:0)>0
            else -> null
        }
    }
    fun trainerSteps(s:GameState,code:String):List<EffectStep>? {
        val p=s.turn.actor
        return when(code) {
            "ciphermaniac" -> listOf(EffectStep("four-cipher-find",p,2))
            "explorers-guidance" -> listOf(EffectStep("four-explorers-look",p,minOf(6,s.board(p).knownDeckCount?:0)))
            else -> null
        }
    }
    fun playPairedStadium(s:GameState,a:GameAction.PlayTrainer):GameState {
        val p=s.turn.actor
        val mate=CardId("DLR",if(a.cardId.number.trimStart('0')=="94")"95" else "94")
        require(trainerAllowed(s,c(a.cardId))==true)
        var n=removeHand(removeHand(s,p,a.cardId),p,mate)
        s.stadium?.let {
            val b=n.board(it.owner)
            n=n.withBoard(it.owner,b.copy(discard=b.discard+listOfNotNull(it.cardId,it.otherHalf)))
        }
        return n.copy(stadium=StadiumCard(a.cardId,p,mate),turn=n.turn.copy(stadiumPlayed=true))
    }
    /** From-hand activation of Talonflame ex (Mergulho Animado), independent of ordinary Basic placement. */
    fun handAbilityActions(s:GameState,p:PlayerId):List<LegalAction> {
        val board=s.board(p)
        if(board.bench.size>=RulesSupport.benchLimit(s,p) ||
            RulesSupport.inPlay(board).none {
                val def=c(it.cardId)
                def.type==EnergyType.COLORLESS && def.identityName.startsWith("Mega ") &&
                    def.identityName.endsWith(" ex")
            }) return emptyList()
        val possible: List<Pair<Int?, CardId>> = if (p == PlayerId.BOT)
            s.botPrivateHand.mapIndexed { index,id -> (index as Int?) to id }
        else hand(s,p).distinctBy(::catalogKey).map { null to it }
        return possible.filter { (_,id)->c(id).ability=="excited-dive" }.map { (index,id) ->
            val label="four-excited:"+(index?.toString()?:"human")+":"+catalogKey(id)
            LegalAction(label,GameAction.UseAbility(label),
                "Ative Mergulho Animado de "+catalog.label(id)+" na mão e coloque-o no Banco.")
        }
    }

    fun useExcitedDive(s:GameState,action:GameAction.UseAbility):GameState {
        val pieces=action.pokemonId.split(':')
        require(pieces.size==4 && pieces[0]=="four-excited") { "Habilidade da mão inválida." }
        val p=s.turn.actor
        val id=CardId(pieces[2],pieces[3])
        require(handAbilityActions(s,p).any { it.action==action }) { "Mergulho Animado não está disponível." }
        if(p==PlayerId.BOT) {
            val index=pieces[1].toIntOrNull()?:error("Índice da mão ausente.")
            require(s.botPrivateHand.getOrNull(index)?.let { eq(it,id) } == true) { "A carta mudou de posição na mão." }
        } else require(pieces[1]=="human") { "A mão física não possui índices públicos." }
        val paid=core.consume(s,p,id)
        val board=paid.board(p)
        return paid.withBoard(p,board.copy(bench=board.bench+
            PokemonInPlay(newId(),id,s.turn.number)))
    }

    fun abilityAllowed(s:GameState,p:PlayerId,poke:PokemonInPlay):Boolean? = when(c(poke.cardId).ability) {
        "run-errand" -> poke==s.board(p).active && "four:run-errand" !in s.usedAbilities && (s.board(p).knownDeckCount?:0)>0
        "teal-dance" -> hand(s,p).any { basicEnergy(it,EnergyType.GRASS) } && (s.board(p).knownDeckCount?:0)>0
        "golden-flame" -> s.board(p).bench.any { c(it.cardId).identityName.startsWith("Ethan's ") } && hand(s,p).any { basicEnergy(it,EnergyType.FIRE) }
        else -> null
    }
    fun abilitySteps(s:GameState,poke:PokemonInPlay):List<EffectStep>? {
        val p=s.turn.actor
        return when(c(poke.cardId).ability){
            "run-errand" -> listOf(EffectStep("draw",p,2))
            "teal-dance" -> listOf(EffectStep("four-teal",p,sourceId=poke.instanceId))
            "golden-flame" -> listOf(EffectStep("four-golden",p,count=2,optional=true,sourceId=poke.instanceId))
            else -> null
        }
    }
    fun useAbilityMark(s:GameState,poke:PokemonInPlay):GameState =
        if(c(poke.cardId).ability=="run-errand")s.copy(usedAbilities=s.usedAbilities+"four:run-errand") else s
    fun playedBasic(s:GameState,id:CardId):GameState {
        val p=s.turn.actor
        val poke=s.board(p).bench.lastOrNull { eq(it.cardId,id) }?:return s
        val step=when(c(id).ability) {
            "rulers-roar" -> EffectStep("four-ruler",p,minOf(4,s.board(p).knownDeckCount?:0),sourceId=poke.instanceId,optional=true)
            "snow-sink" -> if(s.stadium!=null)EffectStep("four-snow",p,sourceId=poke.instanceId,optional=true) else null
            "rapid-vernier" -> if(s.board(p).active!=null)EffectStep("four-vernier-switch",p,sourceId=poke.instanceId,optional=true) else null
            else -> null
        }
        return if(step==null)s else s.copy(effects=s.effects+step)
    }
    fun stadiumAllowed(s:GameState):Boolean {
        val p=s.turn.actor;val current=s.stadium?.let { c(it.cardId).effect }
        return current=="academy-night" && "four:academy-night" !in s.usedAbilities &&
            hand(s,p).isNotEmpty()
    }
    fun stadiumSteps(s:GameState):GameState {
        require(stadiumAllowed(s))
        return s.copy(usedAbilities=s.usedAbilities+"four:academy-night",
            effects=s.effects+EffectStep("four-academy",s.turn.actor))
    }
    fun attackSteps(s:GameState,attack:AttackDefinition):List<EffectStep>? {
        val p=s.turn.actor;val active=s.board(p).active!!
        return when(attack.effect){
            "rapid-fire-combo" -> listOf(EffectStep("coin",p,sourceId="four:kang:"+attack.id))
            "talon-hunt","find-any-card" -> listOf(EffectStep("search",p,if(attack.effect=="talon-hunt")2 else 1,filter="any",optional=true))
            "healing-feathers" -> emptyList()
            "icicle-loop" -> listOf(EffectStep("four-return-energy",p,sourceId=active.instanceId))
            "return-3-and-snipe" -> if(active.energies.size>=3 && s.otherBoard(p).bench.isNotEmpty())
                listOf(EffectStep("four-return-three",p,count=3,sourceId=active.instanceId,optional=true)) else emptyList()
            "forced-switch" -> if(s.otherBoard(p).bench.isNotEmpty() &&
                !RulesSupport.protectedFromAttackEffects(s,p.opponent(),s.otherBoard(p).active!!))
                listOf(EffectStep("four-force-switch",p.opponent())) else emptyList()
            "discard-3-metal-plus-150" -> if(active.energies.count { RulesSupport.energyType(it,catalog)==EnergyType.METAL }>=3)
                listOf(EffectStep("four-metal-bonus",p,count=3,sourceId=active.instanceId,destination=attack.id,optional=true)) else emptyList()
            "snipe-ex-210" -> emptyList()
            "place-one-counter","hide-counter-sweep","vengeful-anchor","storm-emerald","myriad-leaf-shower","recover-pokemon-attack" ->
                if(attack.effect=="recover-pokemon-attack")listOf(EffectStep("recover",p,filter="pokemon")) else emptyList()
            "slowking-seek" -> listOf(EffectStep("four-slowking-top",p,sourceId=active.instanceId))
            "trifrost" -> listOf(EffectStep("four-trifrost",p,count=minOf(3,RulesSupport.inPlay(s.otherBoard(p)).size),sourceId=active.instanceId))
            else -> null
        }
    }
    /** Returns null for ordinary attacks; specialized attacks still go through validated continuations. */
    fun attackOverride(s:GameState,a:GameAction.Attack,attack:AttackDefinition):GameState? {
        val p=s.turn.actor;val active=s.board(p).active!!
        if(attack.effect=="healing-feathers") {
            val target=s.otherBoard(p).active!!
            val damage=RulesSupport.attackDamage(s,p,attack,target)
            var n=field(s,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+damage) else it}
            n=field(n,p){it.copy(damage=(it.damage-50).coerceAtLeast(0))}
            return n.copy(betweenTurns=true,checkupPending=true)
        }
        if(attack.effect=="trifrost") {
            val n=discardAllEnergy(s,p,active.instanceId)
            return n.copy(betweenTurns=true,checkupPending=true,
                effects=n.effects+EffectStep("four-trifrost",p,
                    count=minOf(3,RulesSupport.inPlay(n.otherBoard(p)).size),sourceId=active.instanceId))
        }
        if(attack.effect=="snipe-ex-210") {
            val target=s.otherBoard(p).bench.firstOrNull { it.instanceId==a.targetId && c(it.cardId).identityName.endsWith(" ex") }
                ?:throw IllegalArgumentException("Escolha um Pokémon ex no Banco adversário.")
            val amount=RulesSupport.attackDamage(s,p,attack,target,210)
            var n=field(s,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+amount) else it}
            n=discardAllEnergy(n,p,active.instanceId)
            return n.copy(betweenTurns=true,checkupPending=true)
        }
        if(attack.effect=="place-one-counter") {
            val target=s.otherBoard(p).active!!
            val protected=RulesSupport.protectedFromCounters(s,p.opponent(),target,true)
            val n=if(protected)s else field(s,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+10) else it}
            return n.copy(betweenTurns=true,checkupPending=true)
        }
        if(attack.effect=="hide-counter-sweep") {
            val count=s.board(p).discard.count { c(it).ability=="hide-n-sneak" }
            var n=s
            if(count>=6)RulesSupport.inPlay(s.otherBoard(p)).forEach { target ->
                if(!RulesSupport.protectedFromCounters(s,p.opponent(),target,true))
                    n=field(n,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+40) else it}
            }
            return n.copy(betweenTurns=true,checkupPending=true)
        }
        return null
    }
    private fun discardAllEnergy(s:GameState,p:PlayerId,id:String):GameState {
        val target=RulesSupport.inPlay(s.board(p)).first { it.instanceId==id }
        var n=field(s,p){if(it.instanceId==id)it.copy(energies=emptyList()) else it}
        n=n.withBoard(p,n.board(p).copy(discard=n.board(p).discard+target.energies.map { it.cardId }))
        return returnBoomerang(n,p,id,target.energies)
    }
    private fun returnBoomerang(s:GameState,p:PlayerId,id:String,energies:List<AttachedEnergy>):GameState {
        val returned=energies.filter { c(it.cardId).effect=="boomerang-energy" }
        if(returned.isEmpty())return s
        val n=field(s,p){if(it.instanceId==id)it.copy(energies=it.energies+returned) else it}
        val b=n.board(p);var discard=b.discard
        returned.forEach { discard=VirtualBot.remove(discard,it.cardId) }
        return n.withBoard(p,b.copy(discard=discard))
    }
    fun automatic(s:GameState):GameState? {
        val step=s.effects.firstOrNull()?:return null
        if(step.kind=="four-slowking-top" && step.player==PlayerId.BOT && s.virtualBot!=null){
            val id=s.virtualBot.deck.firstOrNull()?:return complete(s)
            return recordPeek(s,id)
        }
        if(step.kind=="four-explorers-look" && step.player==PlayerId.BOT && s.virtualBot!=null) {
            val top=s.virtualBot.deck.take(step.count)
            return replace(s,step.copy(kind="four-explorers-choose",count=minOf(2,top.size),chosen=top,ordered=top))
        }
        if(step.kind=="four-ruler" && step.count==0)return complete(s)
        if(step.kind=="four-trifrost" && step.count==0)return complete(s)
        return null
    }
    fun choices(s:GameState):List<LegalAction> {
        val step=s.effects.first();val p=step.player;val b=s.board(p);val list=mutableListOf<LegalAction>()
        fun add(label:String,card:CardId?=null,target:String?=null,option:String="pick"){
            list+=LegalAction("four:${step.kind}:${card?.let(::catalogKey)}:${target}:${option}",GameAction.ResolveEffect(card,target,option),label)
        }
        val cards=hand(s,p)
        val energy=RulesSupport.inPlay(b).flatMap { poke -> poke.energies.map { poke to it } }
        when(step.kind) {
            "coin" -> add("Jogar moeda virtual: o aplicativo sorteia Cara ou Coroa.",option="flip")
            "four-ruler" -> {
                val available=if(p==PlayerId.BOT && s.virtualBot!=null)
                    s.virtualBot.deck.take(step.count).filter(::basicEnergy).distinctBy(::catalogKey)
                    else deck(s,p).filter(::basicEnergy)
                available.forEach {add("Ligue Energia Básica ${catalog.label(it)} ao Mega Rayquaza ex.",card=it)}
            }
            "four-snow" -> add("Descartar o Estádio em jogo.",option="discard")
            "four-vernier-switch" -> add("Trocar para Folhas Férreas ex e mover Energias.",option="switch")
            "four-vernier-transfer" -> RulesSupport.inPlay(b).filter { it.instanceId!=step.sourceId }.forEach { src ->
                src.energies.forEach { add("Mover ${catalog.label(it.cardId)} de ${catalog.label(src.cardId)}.",target=src.instanceId,option=it.instanceId) }
            }
            "four-teal" -> cards.filter { basicEnergy(it,EnergyType.GRASS) }.distinctBy(::catalogKey)
                .forEach {add("Ligar ${catalog.label(it)} a Ogerpon, depois comprar 1.",card=it)}
            "four-golden" -> {
                val destination=if(step.targets.isEmpty())b.bench.filter { c(it.cardId).identityName.startsWith("Ethan's ") }
                    else b.bench.filter { it.instanceId==step.targets.first() }
                cards.filter { basicEnergy(it,EnergyType.FIRE) }.distinctBy(::catalogKey).forEach { id ->
                    destination.forEach {add("Ligar ${catalog.label(id)} a ${catalog.label(it.cardId)}.",id,it.instanceId)}
                }
            }
            "four-return-energy","four-return-three","four-metal-bonus" -> {
                val attached=RulesSupport.inPlay(b).first { it.instanceId==step.sourceId }.energies
                attached.filter { step.kind!="four-metal-bonus" || RulesSupport.energyType(it,catalog)==EnergyType.METAL }
                    .forEach {add(if(step.kind=="four-metal-bonus")"Descartar Energia Metálica para bônus de 150."
                        else if(step.kind=="four-return-three")"Embaralhar Energia do atacante no deck."
                        else "Devolver Energia ligada ao atacante à mão.",option=it.instanceId)}
            }
            "four-snipe-bench" -> s.otherBoard(p).bench.forEach {add("Causar 120 ao ${catalog.label(it.cardId)} no Banco adversário.",target=it.instanceId)}
            "four-force-switch" -> b.bench.forEach {add("Escolha seu novo Ativo: ${catalog.label(it.cardId)}.",target=it.instanceId)}
            "four-trifrost" -> RulesSupport.inPlay(s.otherBoard(p)).filter { it.instanceId !in step.targets }
                .forEach {add("Causar 110 ao ${catalog.label(it.cardId)}.",target=it.instanceId)}
            "four-cipher-find" -> deck(s,p).distinctBy(::catalogKey).filter { id ->
                val chosen=step.chosen.count { eq(it,id) }
                val remaining=if(p==PlayerId.BOT) s.virtualBot?.deck?.count { eq(it,id) }?:0
                    else RulesSupport.remaining(s,p,id)
                remaining>chosen
            }.forEach {
                add("Procure ${catalog.label(it)} no deck para colocar no topo.",card=it)
            }
            "four-cipher-order" -> step.chosen.distinctBy(::catalogKey).forEach {
                add("Colocar ${catalog.label(it)} no topo; a outra ficará logo abaixo.",card=it)
            }
            "four-academy" -> cards.distinctBy(::catalogKey).forEach {
                add("Colocar ${catalog.label(it)} da mão no topo do deck.",card=it)
            }
            "four-explorers-choose" -> step.chosen.distinctBy(::catalogKey).forEach {
                add("Pegar ${catalog.label(it)} das cartas reveladas.",card=it)
            }
            "four-slowking-copy" -> {
                val id=step.chosen.single()
                c(id).attacks.forEach { add("Copiar o ataque ${it.name} de ${catalog.label(id)}.",option=it.id) }
            }
            "four-bench-trim" -> b.bench.forEach {
                add("Descartar ${catalog.label(it.cardId)} e todos seus anexos do Banco.",target=it.instanceId)
            }
        }
        if(step.optional || step.kind in setOf("four-ruler","four-vernier-transfer","four-golden"))add("Concluir sem mais escolhas.",option="finish")
        return list
    }
    fun recordPeek(s:GameState,id:CardId):GameState {
        val step=s.effects.first();val p=step.player
        require(step.kind in setOf("four-slowking-top","four-explorers-look"))
        require(deck(s,p).any { eq(it,id) } &&
            RulesSupport.remaining(s,p,id)>step.chosen.count { eq(it,id) } && (p!=PlayerId.BOT || s.virtualBot!!.deck.getOrNull(step.chosen.size)?.let { eq(it,id) }==true))
        return if(step.kind=="four-slowking-top") {
            val n=removedTop(s,p,id)
            if(c(id).category==CardCategory.POKEMON && c(id).prizeValue==1 && c(id).attacks.isNotEmpty())
                replace(n,step.copy(kind="four-slowking-copy",chosen=listOf(id),count=1))
            else complete(n)
        } else {
            val updated=step.chosen+id
            if(updated.size==step.count)replace(s,step.copy(kind="four-explorers-choose",count=minOf(2,updated.size),
                chosen=updated,ordered=updated))
            else replace(s,step.copy(chosen=updated))
        }
    }
    fun resolve(s:GameState,a:GameAction.ResolveEffect):GameState {
        require(choices(s).any { it.action==a }){"Escolha não permitida neste efeito."}
        val step=s.effects.first();val p=step.player;val b=s.board(p)
        if(step.kind=="coin") {
            require(a.option=="flip") { "A moeda é sorteada no aplicativo." }
            if(step.sourceId?.startsWith("four:kang:")==true){
                val heads=coinFlip()
                val event=GameEvent(newId(),s.turn.number,System.currentTimeMillis(),
                    InformationOrigin.ENGINE_VERIFIED,
                    "Moeda virtual de Combo de Disparo Rápido: "+
                    (if(heads)"CARA (mais 50 de dano)." else "COROA (fim dos lançamentos)."))
                val audited=s.copy(events=s.events+event)
                if(heads)return replace(audited,step.copy(amount=step.amount+1))
                val target=s.otherBoard(p).active?:return complete(audited)
                val attack=RulesSupport.attacks(s,p,s.board(p).active!!).first { it.id==step.sourceId.substringAfter("four:kang:") }
                val before=RulesSupport.attackDamage(s,p,attack,target,200)
                val after=RulesSupport.attackDamage(s,p,attack,target,200+step.amount*50)
                val delta=(after-before).coerceAtLeast(0)
                return complete(field(audited,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+delta) else it})
            }
            error("Moeda sem fonte válida.")
        }
        if(a.option=="finish"){
            return when(step.kind){
                "four-ruler" -> rulerBottom(s,step,null)
                "four-vernier-transfer","four-golden","four-snow","four-vernier-switch" -> complete(s)
                "four-return-three","four-metal-bonus" -> if(step.targets.isEmpty())complete(s)
                    else error("Depois de começar o custo, é obrigatório concluir as três Energias.")
                else -> complete(s)
            }
        }
        return when(step.kind) {
            "four-ruler" -> rulerBottom(s,step,a.cardId!!)
            "four-snow" -> {
                val old=s.stadium!!
                complete(s.withBoard(old.owner,s.board(old.owner).copy(discard=s.board(old.owner).discard+listOfNotNull(old.cardId,old.otherHalf))).copy(stadium=null))
            }
            "four-vernier-switch" -> {
                val n=core.switch(s,p,step.sourceId!!)
                replace(n,step.copy(kind="four-vernier-transfer"))
            }
            "four-vernier-transfer" -> {
                val target=b.active!!;val src=RulesSupport.inPlay(b).first { it.instanceId==a.targetId }
                val energy=src.energies.first { it.instanceId==a.option }
                field(s,p){when(it.instanceId){
                    src.instanceId -> it.copy(energies=it.energies-energy)
                    target.instanceId -> it.copy(energies=it.energies+energy)
                    else -> it
                }}
            }
            "four-teal" -> {
                val id=a.cardId!!
                val n=field(removeHand(s,p,id),p){if(it.instanceId==step.sourceId)
                    it.copy(energies=it.energies+AttachedEnergy(newId(),id)) else it}
                replaceBy(n,listOf(EffectStep("draw",p)))
            }
            "four-golden" -> {
                val id=a.cardId!!;val n=field(removeHand(s,p,id),p){if(it.instanceId==a.targetId)
                    it.copy(energies=it.energies+AttachedEnergy(newId(),id)) else it}
                if(step.count==1)complete(n)
                else replace(n,step.copy(count=step.count-1,targets=listOf(a.targetId!!)))
            }
            "four-return-energy" -> {
                val id=step.sourceId!!
                val target=RulesSupport.inPlay(b).first { it.instanceId==id }
                val energy=target.energies.first { it.instanceId==a.option }
                val n=field(s,p){if(it.instanceId==id)it.copy(energies=it.energies-energy) else it}
                complete(addHand(n,p,energy.cardId))
            }
            "four-return-three" -> {
                val instance=a.option
                val n=energyToDeck(s,p,instance)
                val old=RulesSupport.inPlay(b).first { it.energies.any { e->e.instanceId==instance } }
                val updated=step.copy(count=step.count-1,targets=step.targets+instance)
                if(updated.count==0)replace(n,EffectStep("four-snipe-bench",p,sourceId=old.instanceId))
                else replace(n,updated.copy(optional=false))
            }
            "four-snipe-bench" -> {
                val target=s.otherBoard(p).bench.first { it.instanceId==a.targetId }
                val attack=AttackDefinition("four-snipe","Jato Torrencial",emptyList(),120)
                val damage=RulesSupport.attackDamage(s,p,attack,target)
                complete(field(s,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+damage) else it})
            }
            "four-metal-bonus" -> {
                val n=discardedEnergy(s,p,a.option)
                if(step.count>1)replace(n,step.copy(count=step.count-1,optional=false,targets=step.targets+a.option))
                else {
                    val target=n.otherBoard(p).active!!
                    val attack=RulesSupport.attacks(s,p,s.board(p).active!!).first { it.id==step.destination }
                    val before=RulesSupport.attackDamage(s,p,attack,target,150)
                    val after=RulesSupport.attackDamage(s,p,attack,target,300)
                    complete(field(n,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+(after-before).coerceAtLeast(0)) else it})
                }
            }
            "four-force-switch" -> if(s.board(p).active?.let{RulesSupport.protectedFromAttackEffects(s,p,it)}==true)complete(s)
                else complete(core.switch(s,p,a.targetId!!))
            "four-trifrost" -> {
                val target=RulesSupport.inPlay(s.otherBoard(p)).first { it.instanceId==a.targetId }
                val attack=AttackDefinition("four-trifrost","Geada Tripla",emptyList(),110)
                val damage=RulesSupport.attackDamage(s,p,attack,target)
                val n=field(s,p.opponent()){if(it.instanceId==target.instanceId)it.copy(damage=it.damage+damage) else it}
                if(step.count>1)replace(n,step.copy(count=step.count-1,targets=step.targets+a.targetId!!))
                else complete(n)
            }
            "four-cipher-find" -> {
                val id=a.cardId!!;val updated=step.chosen+id
                if(updated.size==2)replace(s,step.copy(kind="four-cipher-order",chosen=updated))
                else replace(s,step.copy(chosen=updated,count=step.count-1))
            }
            "four-cipher-order" -> {
                val chosen=step.chosen;val top=a.cardId!!
                var n=s
                for(id in chosen)n=takeDeck(n,p,id)
                n=shuffle(n,p)
                val bottomFirst=VirtualBot.remove(chosen,top).single()
                n=addDeck(addDeck(n,p,bottomFirst,top=true),p,top,top=true)
                complete(n)
            }
            "four-academy" -> complete(addDeck(removeHand(s,p,a.cardId!!),p,a.cardId,top=true))
            "four-explorers-choose" -> {
                val id=a.cardId!!
                val selected=step.targets+catalogKey(id)
                val rest=step.ordered.toMutableList()
                selected.forEach { key -> val at=rest.indexOfFirst { catalogKey(it)==key };if(at>=0)rest.removeAt(at) }
                if(selected.size<step.count)return replace(s,step.copy(targets=selected,chosen=VirtualBot.remove(step.chosen,id),count=step.count-1))
                var n=s
                for(e in step.ordered)n=takeDeck(n,p,e)
                for(key in selected){
                    val selectedId=step.ordered.first { catalogKey(it)==key }
                    n=addHand(n,p,selectedId)
                }
                val board=n.board(p)
                complete(n.withBoard(p,board.copy(discard=board.discard+rest)))
            }
            "four-slowking-copy" -> {
                val attack=c(step.chosen.single()).attacks.first { it.id==a.option }
                val n=complete(s)
                core.attack(n,GameAction.Attack(n.board(p).active!!.instanceId,attack.id),attack)
            }
            "four-bench-trim" -> {
                val target=b.bench.first { it.instanceId==a.targetId }
                val n=s.withBoard(p,b.copy(bench=b.bench-target,
                    discard=b.discard+target.evolutionStack+target.cardId+target.energies.map { it.cardId }+listOfNotNull(target.tool)))
                if(n.board(p).bench.size>RulesSupport.benchLimit(n,p))replace(n,step)
                else complete(n)
            }
            else -> error("Efeito não implementado: ${step.kind}")
        }
    }
    private fun rulerBottom(s:GameState,step:EffectStep,chosen:CardId?):GameState {
        val p=step.player
        val z=s.virtualBot
        var n=s
        if(chosen!=null){
            n=takeDeck(n,p,chosen)
            n=field(n,p){if(it.instanceId==step.sourceId)
                it.copy(energies=it.energies+AttachedEnergy(newId(),chosen)) else it}
        }
        if(p==PlayerId.BOT && z!=null) {
            val first=z.deck.take(step.count)
            val other=if(chosen!=null)VirtualBot.remove(first,chosen) else first
            val tmp=n.virtualBot!!
            val shuffled=VirtualBot.shuffled(tmp,other)
            n=n.copy(virtualBot=shuffled.copy(deck=tmp.deck.drop(other.size)+shuffled.deck))
        }
        return complete(n)
    }
    /** Called by the engine after actions and KO settlement to reconcile bench limits. */
    fun afterAction(before:GameState,after:GameState,action:GameAction):GameState {
        var n=after
        // Boomerang Energy returns after its owner's attack discards it, even if
        // the attack switched that Pokémon to the Bench. Other players' attacks,
        // trainer effects and shuffling into the deck do not trigger this return.
        if ((action is GameAction.Attack || before.betweenTurns && before.effects.isNotEmpty()) &&
            before.turn.actor == after.turn.actor) {
            val side = before.turn.actor
            val source = before.board(side).active
            val surviving = source?.let { old ->
                RulesSupport.inPlay(n.board(side)).firstOrNull { it.instanceId == old.instanceId }
            }
            if (source != null && surviving != null) {
                val lost = source.energies.filter { energy ->
                    c(energy.cardId).effect == "boomerang-energy" &&
                        surviving.energies.none { it.instanceId == energy.instanceId }
                }
                if (lost.isNotEmpty()) {
                    val discard = n.board(side).discard.toMutableList()
                    val returned = lost.filter { energy ->
                        val i = discard.indexOfFirst { eq(it,energy.cardId) }
                        if (i >= 0) { discard.removeAt(i); true } else false
                    }
                    if (returned.isNotEmpty()) {
                        n = field(n,side) {
                            if (it.instanceId == source.instanceId) it.copy(energies = it.energies + returned) else it
                        }
                        n = n.withBoard(side,n.board(side).copy(discard=discard))
                    }
                }
            }
        }
        val areaBefore=before.stadium?.let { c(it.cardId).effect=="area-zero" }==true
        val areaNow=n.stadium?.let { c(it.cardId).effect=="area-zero" }==true
        if(areaBefore || areaNow){
            val order=if(areaBefore&&!areaNow)listOf(before.stadium!!.owner,before.stadium.owner.opponent())
                else PlayerId.entries.toList()
            val tasks=order.filter { n.board(it).bench.size>RulesSupport.benchLimit(n,it) }
                .map { EffectStep("four-bench-trim",it) }
            if(tasks.isNotEmpty() && n.effects.none { it.kind=="four-bench-trim" })n=n.copy(effects=n.effects+tasks)
        }
        return n
    }
}
