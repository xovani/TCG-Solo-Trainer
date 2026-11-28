package br.com.solotrainer.domain

val GameState.realRules: Boolean get() = ruleset == CardCatalog.REAL_RULESET
val GameState.actingPlayer: PlayerId get() = if (!realRules) turn.actor else
    listOf(turn.actor, turn.actor.opponent()).firstOrNull { (pendingPrizeClaims[it] ?: 0) > 0 }
        ?: effects.firstOrNull()?.player
        ?: listOf(turn.actor.opponent(), turn.actor).firstOrNull { board(it).active == null && board(it).bench.isNotEmpty() }
        ?: turn.actor
val GameState.prizesDue: Int get() = if (realRules) pendingPrizeClaims[actingPlayer] ?: 0 else pendingPrizes

object RulesSupport {
    fun abilityEnabled(s: GameState, pokemon: PokemonInPlay): Boolean =
        !(s.stadium?.let { s.cardLookup.find(it.cardId)?.effect } == "rocket-watchtower" && s.cardLookup.find(pokemon.cardId)?.type == EnergyType.COLORLESS) &&
        !(s.stadium?.let { s.cardLookup.find(it.cardId)?.effect } == "legendary-pyroduct" && (s.cardLookup.find(pokemon.cardId)?.stage ?: 0) > 0)
    fun canPlayFromHand(s: GameState, player: PlayerId, card: CardDefinition): Boolean = (card.category != CardCategory.TRAINER || (card.trainerKind ?: if (card.supporter) "Supporter" else "Item") != "Item" || s.itemLocks[player] != s.turn.number) && (!card.aceSpec ||
        inPlay(s.otherBoard(player)).none { s.cardLookup.find(it.cardId)?.ability == "ace-nullifier" && it.tool != null && abilityEnabled(s, it) })
    fun attackBlocked(s: GameState, pokemon: PokemonInPlay, attack: AttackDefinition): Boolean {
        if (pokemon.blockedAttackTurn != s.turn.number) return false
        if (pokemon.blockedAttack in setOf("*", attack.id)) return true
        val copied = when {
            attack.id.startsWith("night-joker:") -> "night-joker"
            attack.id.startsWith("mimic:") -> "gemstone-mimicry"
            else -> return false
        }
        return s.cardLookup.find(pokemon.cardId)?.attacks?.any { it.effect == copied && it.id == pokemon.blockedAttack } == true
    }
    fun protectedFromCounters(s: GameState, owner: PlayerId, target: PokemonInPlay, attack: Boolean): Boolean =
        (target != s.board(owner).active && s.stadium?.let { s.cardLookup.find(it.cardId)?.effect } == "battle-cage") ||
            (attack && protectedFromAttackEffects(s, owner, target))
    /** Public rendering remains available from a snapshot even if automatic rules changed. */
    fun definition(state: GameState, id: CardId): CardDefinition? {
        state.effectKnowledge?.let { return it.lookup.find(id) }
        return (state.botDeckEntries + state.humanDeckEntries).firstOrNull { catalogKey(it.card.id) == catalogKey(id) && it.card.automaticRule != null }?.card
            ?: CardCatalog.find(id)
    }
    fun effectiveHp(state: GameState, pokemon: PokemonInPlay): Int = definition(state, pokemon.cardId)!!.hp!! +
        (if (pokemon.tool?.let { definition(state,it)?.effect } == "hero-cape") 100 else 0) -
        if (definition(state, pokemon.cardId)!!.stage == 2 && state.stadium?.let { definition(state, it.cardId)?.effect } == "gravity") 30 else 0
    fun retreatCost(state: GameState, pokemon: PokemonInPlay): Int {
        if(state.stadium?.let{definition(state,it.cardId)?.effect}=="league-n-castle" && definition(state,pokemon.cardId)?.identityName?.startsWith("N's ")==true)return 0
        val player = PlayerId.entries.firstOrNull { pokemon in inPlay(state.board(it)) }
        if (player != null && definition(state,pokemon.cardId)?.basic == true &&
            inPlay(state.board(player)).any { definition(state,it.cardId)?.ability == "skyliner" && abilityEnabled(state,it) }) return 0
        val owner = PlayerId.entries.firstOrNull { pokemon in inPlay(state.board(it)) }
        if (owner != null && pokemon.energies.any { energyType(it, state.cardLookup) == EnergyType.METAL } &&
            inPlay(state.board(owner)).any { definition(state, it.cardId)?.ability == "metal-bridge" }) return 0
        val tool = pokemon.tool?.let { definition(state, it) }?.effect
        if (tool == "rescue" && effectiveHp(state, pokemon) - pokemon.damage <= 30) return 0
        return ((definition(state, pokemon.cardId)?.retreatCost ?: 0) - when (tool) { "balloon" -> 2; "rescue" -> 1; else -> 0 }).coerceAtLeast(0)
    }
    fun energyType(energy: AttachedEnergy, catalog: CardLookup = LiveCardLookup): EnergyType? = catalog.find(energy.cardId)?.energyType
        ?: if (energy.cardId.setCode == "DEMO") EnergyType.COLORLESS else null
    fun rocket(id: CardId, catalog: CardLookup = LiveCardLookup): Boolean = catalog.find(id)?.identityName?.startsWith("Team Rocket's ") == true
    fun rocketEnergy(id: CardId, catalog: CardLookup = LiveCardLookup): Boolean = catalog.find(id)?.effect == "rocket-energy"
    fun energyUnits(energies: List<AttachedEnergy>, catalog: CardLookup = LiveCardLookup): Int = energies.size + energies.count { rocketEnergy(it.cardId, catalog) }
    fun canAttach(id: CardId, target: PokemonInPlay, catalog: CardLookup = LiveCardLookup): Boolean = !rocketEnergy(id, catalog) || rocket(target.cardId, catalog)
    fun protectedFromAttackEffects(s: GameState, owner: PlayerId, target: PokemonInPlay): Boolean =
        (s.cardLookup.find(target.cardId)?.ability == "hide-n-sneak" && abilityEnabled(s, target)) ||
        s.attackShields[target.instanceId] == s.turn.number ||
        (s.cardLookup.find(target.cardId)?.basic == true && rocket(target.cardId, s.cardLookup) &&
            inPlay(s.board(owner)).any { s.cardLookup.find(it.cardId)?.ability == "repelling-veil" && abilityEnabled(s, it) })
    /** A copied attack pays Gemstone Mimicry's cost, retaining the attack's actual instructions. */
    fun attacks(s: GameState, owner: PlayerId, pokemon: PokemonInPlay): List<AttackDefinition> {
        val definition = s.cardLookup.find(pokemon.cardId)!!
        val printed = definition.attacks
        val expanded = printed.flatMap { a -> expandCopiedAttack(s, owner, pokemon, a) } +
            (if (definition.ability == "memory-helix" && abilityEnabled(s,pokemon))
                s.board(owner).bench.flatMap { benched ->
                    s.cardLookup.find(benched.cardId)?.attacks.orEmpty().map {
                        it.copy(id = "mew:${benched.instanceId}:${it.id}",
                            name = "${definition.originalName} → ${it.name}")
                    }
                } else emptyList())
        return expanded + pokemon.tool?.let(s.cardLookup::find)?.attacks.orEmpty()
    }
    fun expandCopiedAttack(s: GameState, owner: PlayerId, pokemon: PokemonInPlay, a: AttackDefinition): List<AttackDefinition> {
        return if (a.effect == "night-joker") s.board(owner).bench.filter { s.cardLookup.find(it.cardId)?.identityName?.startsWith("N's ") == true }.flatMap { benched ->
                s.cardLookup.find(benched.cardId)!!.attacks.filter { it.effect != "night-joker" }.map {
                    it.copy(id = "night-joker:${benched.instanceId}:${it.id}", name = "${a.name} → ${it.name}", cost = a.cost)
                }
            } else if (a.effect != "gemstone-mimicry") listOf(a) else {
                val defender = s.otherBoard(owner).active?.cardId?.let(s.cardLookup::find)
                if (defender?.tera != true) emptyList() else defender.attacks.filter { it.effect != "gemstone-mimicry" }.map {
                    it.copy(id = "mimic:${it.id}", name = "${a.name} → ${it.name}", cost = a.cost)
                }
            }
    }
    fun energyContribution(s:GameState,owner:PlayerId,pokemon:PokemonInPlay,energy:AttachedEnergy):Int = when {
        rocketEnergy(energy.cardId,s.cardLookup)->2
        s.cardLookup.find(energy.cardId)?.effect=="league-ignition" && (definition(s,pokemon.cardId)?.stage ?: 0)>0->3
        s.cardLookup.find(energy.cardId)?.let{it.copyLimit==60 && it.energyType==EnergyType.GRASS}==true &&
            inPlay(s.board(owner)).any{definition(s,it.cardId)?.ability=="league-wild-growth" && abilityEnabled(s,it)}->2
        else->1
    }
    fun effectiveEnergyUnits(s:GameState,owner:PlayerId,pokemon:PokemonInPlay,energies:List<AttachedEnergy> = pokemon.energies)=energies.sumOf{energyContribution(s,owner,pokemon,it)}
    fun pays(s:GameState,owner:PlayerId,pokemon:PokemonInPlay,cost:List<EnergyType>):Boolean = pays(
        pokemon.energies.flatMap{e->List(if(rocketEnergy(e.cardId,s.cardLookup))1 else energyContribution(s,owner,pokemon,e)){e}},cost,s.cardLookup)
    fun grassUnits(s:GameState,owner:PlayerId)=inPlay(s.board(owner)).sumOf{pokemon->pokemon.energies.sumOf{e->
        if(energyType(e,s.cardLookup)==EnergyType.GRASS)energyContribution(s,owner,pokemon,e)
        else if(s.cardLookup.find(e.cardId)?.effect=="legacy-energy")1 else 0}}
    fun pays(energies: List<AttachedEnergy>, cost: List<EnergyType>, catalog: CardLookup = LiveCardLookup): Boolean {
        if (energyUnits(energies, catalog) < cost.size) return false
        val remaining = energies.filterNot { rocketEnergy(it.cardId, catalog) ||
            catalog.find(it.cardId)?.effect == "legacy-energy" }.mapNotNull({ energyType(it, catalog) }).toMutableList()
        var wild = energies.count { catalog.find(it.cardId)?.effect == "legacy-energy" }
        var flexible = energies.count { rocketEnergy(it.cardId, catalog) } * 2
        for (type in cost.filter { it != EnergyType.COLORLESS }) {
            if (!remaining.remove(type)) {
                if (wild > 0) wild--
                else {
                    if (type !in setOf(EnergyType.PSYCHIC, EnergyType.DARKNESS) || flexible == 0) return false
                    flexible--
                }
            }
        }
        return remaining.size + flexible + wild >= cost.count { it == EnergyType.COLORLESS }
    }
    fun damage(attack: AttackDefinition, attacker: CardDefinition, defender: CardDefinition): Int {
        if (attack.damage == 0) return 0
        var damage = attack.damage
        if (defender.weakness == attacker.type) damage *= defender.weaknessMultiplier
        if (defender.resistance == attacker.type) damage -= defender.resistanceAmount
        return damage.coerceAtLeast(0)
    }
    fun attackCost(state: GameState, actor: PlayerId, pokemon: PokemonInPlay, attack: AttackDefinition): List<EnergyType> =
        if (abilityEnabled(state, pokemon) && state.cardLookup.find(pokemon.cardId)?.ability == "seasoned" && attack.effect == "blood-moon")
            attack.cost.drop((6 - state.otherBoard(actor).prizesRemaining).coerceAtLeast(0))
        else if (abilityEnabled(state,pokemon) && state.cardLookup.find(pokemon.cardId)?.ability == "plasma-bane" &&
            attack.effect == "trifrost" && state.otherBoard(actor).discard.any { state.cardLookup.find(it)?.identityName?.contains("Colress",true) == true })
            listOf(EnergyType.COLORLESS)
        else attack.cost

    /** Shared damage modifiers for implemented attacks; chance effects require explicit outcomes. */
    fun attackDamage(state: GameState, actor: PlayerId, attack: AttackDefinition, target: PokemonInPlay, base: Int = attack.damage, ignoreHaban: Boolean = false): Int {
        val attacker = state.cardLookup.find(state.board(actor).active!!.cardId)!!
        if (attack.effect == "cosmic" && state.board(actor).bench.none { state.cardLookup.find(it.cardId)?.identityName == "Lunatone" }) return 0
        val active = state.board(actor).active!!
        val defender = state.cardLookup.find(target.cardId)!!
        var amount = when (attack.effect) {
            "league-hand50" -> 50*(if(actor.opponent()==PlayerId.BOT)state.botPrivateHand.size else state.human.handCount)
            "league-syrup" -> base+30*grassUnits(state,actor)
            "league-wave" -> 20*state.board(actor).bench.size
            "powerful-hand" -> 0 // Counters are an effect, never attack damage.
            "full-moon-rondo" -> base + (state.board(actor).bench.size + state.otherBoard(actor).bench.size) * 20
            "bonus-vs-ex-90" -> base + if (defender.identityName.endsWith(" ex")) 90 else 0
            "vengeful-anchor" -> base + if (state.board(actor).discard.count { state.cardLookup.find(it)?.ability == "hide-n-sneak" } >= 4) 140 else 0
            "myriad-leaf-shower" -> base + 30 * (state.board(actor).active!!.energies.size +
                (state.otherBoard(actor).active?.energies?.size ?: 0))
            "storm-emerald" -> (inPlay(state.board(actor)).sumOf { poke ->
                poke.energies.count { energy ->
                    energyType(energy,state.cardLookup) in setOf(EnergyType.FIRE,EnergyType.LIGHTNING) ||
                        state.cardLookup.find(energy.cardId)?.effect == "legacy-energy"
                }
            } * 50)
            "revenge-ko-120" -> base + if (state.lastKnockoutTurn[actor] == state.turn.number - 1) 120 else 0
            "powerful-rage" -> active.damage * 2
            "irritated-outburst" -> (6 - state.otherBoard(actor).prizesRemaining) * 60
            "energy-snipe" -> energyUnits(active.energies, state.cardLookup) * 20
            "rocket-rush" -> inPlay(state.board(actor)).count { rocket(it.cardId, state.cardLookup) } * 30
            "dark-frost" -> base + if (active.energies.any { rocketEnergy(it.cardId, state.cardLookup) }) 60 else 0
            "tool-drop" -> PlayerId.entries.sumOf { p -> inPlay(state.board(p)).count { it.tool != null } } * 40
            "raging-hammer" -> base + active.damage
            "special-energy-bonus" -> base + if (active.energies.any { state.cardLookup.find(it.cardId)?.copyLimit != 60 }) 70 else 0
            "battle-claw" -> base + if (defender.stage > 0) 30 else 0
            "bench-charge" -> base + if (state.benchToActiveTurn[active.instanceId] == state.turn.number) 90 else 0
            "settle-score" -> base + 60 * (state.prizeGains["${actor.opponent().name}:${state.turn.number - 1}"] ?: 0)
            "mirror-metal" -> base + if (defender.type == EnergyType.METAL && target == state.otherBoard(actor).active) 30 else 0
            else -> base
        }
        val attackReduction=state.attackReductions["${active.instanceId}:${state.turn.number}"] ?: 0
        val ignoresDefender=attack.effect in setOf("shred","league-nebula")
        val benched = target != state.otherBoard(actor).active
        if (!ignoresDefender && state.attackShields[target.instanceId] == state.turn.number) return 0
        if (benched && defender.tera || !ignoresDefender && target.basicProtectionTurn == state.turn.number && attacker.basic) return 0
        if (!benched) {
            if (attacker.ability == "supreme-overlord" && amount > 0) amount += 30 * (6 - state.otherBoard(actor).prizesRemaining)
            if (amount > 0 && attacker.type == EnergyType.FIGHTING) amount += state.powerBonus
            if (amount > 0 && active.tool?.let { state.cardLookup.find(it)?.effect } == "maximum-belt" && defender.identityName.endsWith(" ex")) amount += 50
            if (amount > 0 && "black-belt" in state.usedAbilities && defender.identityName.endsWith(" ex")) amount += 40
            if (amount > 0 && active.tool?.let { state.cardLookup.find(it)?.effect } == "binding-mochi" && SpecialCondition.POISONED in active.conditions) amount += 40
            amount=(amount-attackReduction).coerceAtLeast(0)
            val weakness = if (defender.type == EnergyType.DRAGON && inPlay(state.board(actor)).any { state.cardLookup.find(it.cardId)?.ability == "fairy-zone" && abilityEnabled(state, it) })
                defender.copy(weakness = EnergyType.PSYCHIC, weaknessMultiplier = 2) else defender
            if (attack.effect !in setOf("cosmic","league-nebula")) amount = damage(attack.copy(damage = amount), attacker, if (attack.effect == "ignore-resistance") weakness.copy(resistance = null) else weakness)
        }
        if (benched) amount=(amount-attackReduction).coerceAtLeast(0)
        if (ignoresDefender) return amount.coerceAtLeast(0)
        // Damage reductions also protect the Bench; counters and recoil never call this function.
        amount -= inPlay(state.otherBoard(actor)).count { state.cardLookup.find(it.cardId)?.ability == "protective-bell" } * 10
        if (defender.type == EnergyType.METAL) {
            if (state.stadium?.let { state.cardLookup.find(it.cardId)?.effect } == "metal-lab") amount -= 30
            amount -= state.ironDefense[actor.opponent()].orEmpty().count { it == state.turn.number } * 30
        }
        val tool = target.tool?.let { state.cardLookup.find(it)?.effect }
        if (tool == "thick-scale" && defender.type == EnergyType.DRAGON && attacker.type in setOf(EnergyType.GRASS, EnergyType.FIRE, EnergyType.WATER, EnergyType.LIGHTNING)) amount -= 50
        if (!ignoreHaban && tool == "haban-berry" && attacker.type == EnergyType.DRAGON && amount > 0) amount -= 60
        return amount.coerceAtLeast(0)
    }
    fun checkupCoins(state: GameState): List<String> = PlayerId.entries.flatMap { player ->
        listOf(SpecialCondition.BURNED, SpecialCondition.ASLEEP).filter { it in (state.board(player).active?.conditions ?: emptySet()) }
            .map { "${player.name}:${it.name}" }
    }
    fun inPlay(board: PlayerBoard): List<PokemonInPlay> = listOfNotNull(board.active) + board.bench
    fun benchLimit(s: GameState, side: PlayerId): Int =
        if (s.stadium?.let { s.cardLookup.find(it.cardId)?.effect } == "area-zero" &&
            inPlay(s.board(side)).any { s.cardLookup.find(it.cardId)?.tera == true }) 8 else 5
    fun knownCards(board: PlayerBoard): List<CardId> = board.discard + board.lostZone + inPlay(board).flatMap { p ->
        p.evolutionStack + p.cardId + p.energies.map { it.cardId } + listOfNotNull(p.tool)
    }
    fun remaining(state: GameState, player: PlayerId, id: CardId): Int {
        val entries = if (player == PlayerId.BOT) state.botDeckEntries else state.humanDeckEntries
        // Printed variants are resolved by identity, while total availability follows the exact printing.
        fun same(a: CardId, b: CardId): Boolean = a.setCode.equals(b.setCode, true) &&
            a.number.trimStart('0') == b.number.trimStart('0')
        val quantity = entries.filter { same(it.card.id, id) }.sumOf { it.quantity }
        val known = knownCards(state.board(player)) + (if (player == PlayerId.BOT) state.botPrivateHand else emptyList()) +
            listOfNotNull(state.stadium?.takeIf { it.owner == player }?.cardId, state.stadium?.takeIf { it.owner == player }?.otherHalf) +
            state.effects.filter { it.player == player && it.kind == "peek" }.flatMap { it.chosen }
        return quantity - known.count { same(it, id) }
    }
    fun canEvolve(state: GameState, pokemon: PokemonInPlay, card: CardDefinition): Boolean =
        state.turn.number > 2 && (pokemon.enteredOnTurn < state.turn.number && pokemon.lastEvolvedOnTurn != state.turn.number ||
            state.stadium?.let{definition(state,it.cardId)?.effect}=="league-vitality" && card.type==EnergyType.GRASS && definition(state,pokemon.cardId)?.type==EnergyType.GRASS) &&
            card.evolvesFrom != null && card.evolvesFrom == state.cardLookup.find(pokemon.cardId)?.identityName
    fun conditionName(condition: SpecialCondition): String = when (condition) {
        SpecialCondition.ASLEEP -> "Adormecido"; SpecialCondition.BURNED -> "Queimado"; SpecialCondition.CONFUSED -> "Confuso"
        SpecialCondition.PARALYZED -> "Paralisado"; SpecialCondition.POISONED -> "Envenenado"
    }
}
