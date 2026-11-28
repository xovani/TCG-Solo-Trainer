package br.com.solotrainer.domain

/** Explicit continuations for the two user decks; no interpretation of downloaded prose. */
class DeckEffects(private val engine: SelectedRulesEngine, private val nextId: () -> String, private val catalog: CardLookup = LiveCardLookup) {
    constructor(engine: SelectedRulesEngine, nextId: () -> String) : this(engine, nextId, LiveCardLookup)
    val league = LeagueDeckEffects(this,catalog,nextId)
    val november = NovemberEffects(this, catalog, nextId)
    val four = FourDeckEffects(this, catalog, nextId)
    private val training = TrainingDeckEffects(catalog)
    private val rocket = RocketEffects(catalog)
    private val dialga = DialgaEffects(catalog)
    fun handSize(s: GameState, p: PlayerId) = if (p == PlayerId.BOT) s.botPrivateHand.size else s.human.handCount
    private fun cards(s: GameState, p: PlayerId) = CardCatalog.cardsFor(s, p)
    private fun hand(s: GameState, p: PlayerId) = if (p == PlayerId.BOT) s.botPrivateHand.distinct() else
        cards(s, p).filter { RulesSupport.remaining(s, p, it.id) > 0 }.map { it.id }
    private fun same(a: CardId, b: CardId) = catalogKey(a) == catalogKey(b)
    private fun card(id: CardId) = catalog.find(id)!!
    fun kind(c: CardDefinition) = c.trainerKind ?: if (c.supporter) "Supporter" else if (c.category == CardCategory.TRAINER) "Item" else ""
    fun matches(c: CardDefinition, filter: String): Boolean = when (filter) {
        "cynthia" -> c.category == CardCategory.POKEMON && c.identityName.startsWith("Cynthia's ")
        "tarragon" -> c.category == CardCategory.POKEMON && c.type == EnergyType.FIGHTING || c.category == CardCategory.ENERGY && c.copyLimit == 60 && c.energyType == EnergyType.FIGHTING
        "stage-1" -> c.category == CardCategory.POKEMON && c.stage == 1
        "stage-2" -> c.category == CardCategory.POKEMON && c.stage == 2
        "league-grass-or-stadium" -> c.type == EnergyType.GRASS && c.category == CardCategory.POKEMON || c.trainerKind == "Stadium"
        "any-energy" -> c.category == CardCategory.ENERGY
        "pokemon-ex" -> c.category == CardCategory.POKEMON && c.identityName.endsWith(" ex")
        "lana-recover" -> c.category == CardCategory.POKEMON && c.prizeValue == 1 || c.copyLimit == 60 && c.energyType != null
        "n-basic-energy" -> c.copyLimit == 60 && c.energyType != null
        "pokemon" -> c.category == CardCategory.POKEMON
        "evolution" -> c.category == CardCategory.POKEMON && !c.basic
        "trainer" -> c.category == CardCategory.TRAINER
        "non-rule-pokemon" -> c.category == CardCategory.POKEMON && c.prizeValue == 1 && !c.tera
        "energy" -> c.category == CardCategory.ENERGY && c.copyLimit == 60 && c.energyType != null
        "fighting" -> c.energyType == EnergyType.FIGHTING
        "psychic" -> c.energyType == EnergyType.PSYCHIC
        "fire" -> c.energyType == EnergyType.FIRE
        "gong" -> c.energyType == EnergyType.FIGHTING || c.basic && c.type == EnergyType.FIGHTING
        "poffin" -> c.basic && c.hp!! <= 70
        "basic-pokemon" -> c.basic
        "recover" -> c.category == CardCategory.POKEMON || c.energyType != null && c.copyLimit == 60
        "rocket-basic" -> c.basic && RulesSupport.rocket(c.id, catalog)
        "rocket-supporter" -> c.supporter && RulesSupport.rocket(c.id, catalog)
        "Item", "Tool", "Supporter", "Stadium" -> kind(c) == filter
        "any" -> true
        else -> when {
            filter.startsWith("energy-type:") -> c.category == CardCategory.ENERGY && c.copyLimit == 60 && c.energyType?.name == filter.substringAfter(':')
            filter.startsWith("basic-type:") -> c.basic && c.type?.name == filter.substringAfter(':')
            filter.startsWith("basic-hp:") -> c.basic && c.hp != null && c.hp <= (filter.substringAfter(':').toIntOrNull() ?: -1)
            else -> false
        }
    }
    fun hp(s: GameState, p: PokemonInPlay) = RulesSupport.effectiveHp(s, p)
    fun retreat(s: GameState, p: PokemonInPlay) = RulesSupport.retreatCost(s, p)
    fun attacks(s: GameState, p: PokemonInPlay) = RulesSupport.attacks(s, s.turn.actor, p)
    private fun cost(s: GameState, p: PokemonInPlay, attack: AttackDefinition): List<EnergyType> =
        RulesSupport.attackCost(s, s.turn.actor, p, attack)
    private fun recentKo(s: GameState, p: PlayerId) = s.lastKnockoutTurn[p] == s.turn.number - 1
    private fun hasHand(s: GameState, p: PlayerId, filter: String) = handSize(s, p) > 0 && hand(s, p).any { matches(card(it), filter) }
    private fun hasDiscard(s: GameState, p: PlayerId, filter: String) = s.board(p).discard.any { matches(card(it), filter) }
    private fun canCandy(s: GameState, p: PlayerId) = candyPairs(s, p).isNotEmpty()
    private fun candyPairs(s: GameState, p: PlayerId): List<Pair<CardId, PokemonInPlay>> = hand(s, p).flatMap { id ->
        val c = card(id)
        if (c.stage != 2 || s.turn.number <= 2) emptyList() else RulesSupport.inPlay(s.board(p)).filter { target ->
            card(target.cardId).basic && target.enteredOnTurn < s.turn.number && target.lastEvolvedOnTurn != s.turn.number &&
                catalog.hasEvolutionBridge(c.evolvesFrom, card(target.cardId).identityName)
        }.map { id to it }
    }

    fun trainers(s: GameState, c: CardDefinition, id: CardId, index: Int?): List<LegalAction> {
        val p = s.turn.actor; val b = s.board(p); val code = c.effect ?: return emptyList()
        if (!RulesSupport.canPlayFromHand(s, p, c)) return emptyList()
        if (c.supporter && (s.turn.number == 1 && code != "rocket-proton" || s.turn.supporterPlayed)) return emptyList()
        val hand = handSize(s, p)
        val deck = b.knownDeckCount ?: return emptyList()
        val allowed = when (code) {
            "dawn", "hilda", "poke-pad", "cyrano" -> deck > 0
            "eri" -> handSize(s, p.opponent()) > 0
            "lana-aid" -> hasDiscard(s, p, "lana-recover")
            "sacred-ash" -> hasDiscard(s, p, "pokemon")
            "wondrous-patch" -> hasDiscard(s, p, "energy-type:PSYCHIC") && b.bench.any { card(it.cardId).type == EnergyType.PSYCHIC }
            "n-pp-up" -> hasDiscard(s, p, "energy") && b.bench.any { card(it.cardId).identityName.startsWith("N's ") }
            "janine" -> deck > 0 && RulesSupport.inPlay(b).any { card(it.cardId).type == EnergyType.DARKNESS }
            "black-belt" -> true
            "wally-compassion" -> RulesSupport.inPlay(b).any { it.damage > 0 && card(it.cardId).identityName.startsWith("Mega ") }
            "special-red-card" -> s.otherBoard(p).prizesRemaining <= 3 && handSize(s, p.opponent()) > 0
            "battle-cage", "rocket-watchtower" -> !s.turn.stadiumPlayed && s.stadium?.let { card(it.cardId).identityName } != c.identityName
            "lucky-helmet", "binding-mochi", "punk-helmet" -> RulesSupport.inPlay(b).any { it.tool == null }
            "auto-program" -> c.automaticRule?.program?.let { EffectProgramRuntime.allowed(it, s, p, consumesCard = true) } == true
            "balloon", "rescue", "tm-evolution", "tm-devolution" -> RulesSupport.inPlay(b).any { it.tool == null }
            "gravity" -> !s.turn.stadiumPlayed && s.stadium?.let { card(it.cardId).identityName } != c.identityName
            "metal-lab" -> !s.turn.stadiumPlayed && s.stadium?.let { card(it.cardId).identityName } != c.identityName
            "rocket-factory" -> !s.turn.stadiumPlayed && s.stadium?.let { card(it.cardId).identityName } != c.identityName
            "rocket-proton", "rocket-petrel", "rocket-transceiver" -> deck > 0
            "rocket-ariana" -> deck > 0 && hand - 1 < if (RulesSupport.inPlay(b).all { RulesSupport.rocket(it.cardId, catalog) }) 8 else 5
            "rocket-archer" -> s.lastRocketKnockoutTurn[p] == s.turn.number - 1 && (hand > 1 || handSize(s, p.opponent()) > 0 || deck > 0 || (s.otherBoard(p).knownDeckCount ?: 0) > 0)
            "rocket-giovanni" -> b.active?.let { RulesSupport.rocket(it.cardId, catalog) } == true && b.bench.any { RulesSupport.rocket(it.cardId, catalog) }
            "energy-switch" -> rocket.energyMoves(s, p).isNotEmpty()
            "scramble-switch" -> b.bench.isNotEmpty()
             "waitress", "drayton", "deduction", "brock", "energy-search", "adventure-lantern" -> deck > 0
            "judge" -> hand - 1 + handSize(s, p.opponent()) > 0 || deck > 0 || (s.otherBoard(p).knownDeckCount ?: 0) > 0
            "az" -> b.bench.isNotEmpty()
            "gwynn" -> hand > 1 && hand(s, p).any { matches(card(it), "non-rule-pokemon") }
            "iron-defender" -> true
            "ultra" -> hand >= 3 && deck > 0
            "vessel" -> hand >= 2 && deck > 0
            "box" -> hand >= 4 && deck > 0
            "iris" -> hand in 2..7 && deck > 0
            "gust" -> s.otherBoard(p).bench.isNotEmpty()
            "catcher" -> b.prizesRemaining > s.otherBoard(p).prizesRemaining && s.otherBoard(p).bench.isNotEmpty()
            "switch", "surfer" -> b.bench.isNotEmpty()
            "stretcher", "rod" -> hasDiscard(s, p, "recover")
            "mela" -> recentKo(s, p) && hasDiscard(s, p, "fire")
            "stamp" -> recentKo(s, p)
            "iono" -> hand - 1 + handSize(s, p.opponent()) > 0
            "candy" -> canCandy(s, p)
            "poffin" -> b.bench.size < RulesSupport.benchLimit(s,p) && deck > 0
            "gong", "arven", "lillie" -> deck > 0 || code == "lillie" && hand > 1
            "power" -> true
            "turo" -> RulesSupport.inPlay(b).isNotEmpty()
            else -> league.trainerAllowed(s,p,code) ?: four.trainerAllowed(s, c) ?: november.allowed(s, c) ?: false
        }
        if (!allowed) return emptyList()
        val targets = if (kind(c) == "Tool") RulesSupport.inPlay(b).filter { it.tool == null }.map { it.instanceId } else listOf(null)
        return targets.map { target -> LegalAction("trainer:$index:$id:$target", GameAction.PlayTrainer(id, target, index),
            "${if (index == null) "Declaro possuir e jogar" else "Jogue"} ${c.originalName}${target?.let { " em ${catalog.label(RulesSupport.inPlay(b).first { q -> q.instanceId == it }.cardId)}" }.orEmpty()}. ${EffectDescriptions.trainer(code)}") }
    }
    fun abilities(s: GameState, p: PlayerId): List<LegalAction> = RulesSupport.inPlay(s.board(p)).mapNotNull { pokemon ->
        val ability = card(pokemon.cardId).ability ?: return@mapNotNull null
        if (!RulesSupport.abilityEnabled(s, pokemon)) return@mapNotNull null
        val key = abilityKey(pokemon, ability)
        if (key in s.usedAbilities) return@mapNotNull null
        val valid = when (ability) {
            "trade" -> handSize(s, p) > 0 && (s.board(p).knownDeckCount ?: 0) > 0
            "run-away-draw" -> (s.board(p).knownDeckCount ?: 0) > 0
            "subjugating-chains" -> s.board(p).bench.any { card(it.cardId).type == EnergyType.DARKNESS && card(it.cardId).identityName != "Pecharunt ex" }
            "adrena-brain" -> pokemon.energies.any { RulesSupport.energyType(it, catalog) == EnergyType.DARKNESS || RulesSupport.rocketEnergy(it.cardId, catalog) } && RulesSupport.inPlay(s.board(p)).any { it.damage >= 10 }
            "auto-ability" -> card(pokemon.cardId).abilityProgram?.let { EffectProgramRuntime.allowed(it, s, p, consumesCard = false) } == true
            "lunar" -> RulesSupport.inPlay(s.board(p)).any { card(it.cardId).identityName == "Solrock" } && hasHand(s, p, "fighting") && (s.board(p).knownDeckCount ?: 0) > 0
            "fez" -> recentKo(s, p) && (s.board(p).knownDeckCount ?: 0) > 0
            "recon" -> (s.board(p).knownDeckCount ?: 0) > 0
            "customers" -> pokemon == s.board(p).active && (s.board(p).knownDeckCount ?: 0) > 0
            "xatu" -> s.board(p).bench.isNotEmpty() && hasHand(s, p, "energy-type:PSYCHIC")
            "charging-up" -> hasDiscard(s, p, "energy")
            else -> league.abilityAllowed(s,p,pokemon) ?: four.abilityAllowed(s,p,pokemon) ?: november.abilityAllowed(s, p, pokemon) ?: false
        }
        if (!valid) null else LegalAction("ability:${pokemon.instanceId}", GameAction.UseAbility(pokemon.instanceId),
            "Use ${abilityName(ability)} de ${catalog.label(pokemon.cardId)}. Confirme os custos e escolhas físicas.")
    }
    private fun abilityKey(p: PokemonInPlay, code: String) = if (code in setOf("lunar", "fez", "subjugating-chains")) code else "${p.instanceId}:$code"
    private fun abilityName(code: String) = when (code) { "lunar" -> "Lunar Cycle"; "fez" -> "Flip the Script"; "recon" -> "Recon Directive"; "xatu" -> "Clairvoyant Sense"; "customers" -> "Attract Customers"; else -> "habilidade" }

    fun attackActions(s: GameState, p: PlayerId): List<LegalAction> {
        val active = s.board(p).active ?: return emptyList()
        if (s.turn.number == 1 || SpecialCondition.ASLEEP in active.conditions || SpecialCondition.PARALYZED in active.conditions || s.otherBoard(p).active == null) return emptyList()
        if (card(active.cardId).ability == "power-saver" && RulesSupport.inPlay(s.board(p)).count { RulesSupport.rocket(it.cardId, catalog) } < 4) return emptyList()
        return attacks(s, active).flatMap { attack ->
            if (RulesSupport.attackBlocked(s, active, attack) || !RulesSupport.pays(s,p,active,cost(s,active,attack))) return@flatMap emptyList()
            val targets = if (attack.effect=="snipe-ex-210")s.otherBoard(p).bench.filter { card(it.cardId).identityName.endsWith(" ex") }.map { it.instanceId }
                else if (attack.effect in setOf("snipe", "energy-snipe")) RulesSupport.inPlay(s.otherBoard(p)).map { it.instanceId } else listOf(null)
            val swaps = if (attack.switchSelf && s.board(p).bench.isNotEmpty()) listOf<String?>(null) + s.board(p).bench.map { it.instanceId } else listOf(null)
            val bonus = attack.program?.instructions?.firstOrNull { it.opcode == EffectOpcode.RETURN_ENERGY_BONUS }
            val options = if (bonus != null && active.energies.isNotEmpty()) listOf(false, true) else listOf(false)
            targets.flatMap { target -> swaps.flatMap { swap -> options.map { choice ->
                LegalAction("attack:${attack.id}:${swap.orEmpty()}:${target.orEmpty()}${if (choice) ":bonus" else ""}", GameAction.Attack(active.instanceId, attack.id, swap, targetId = target, programChoice = choice),
                "Use ${attack.name}${target?.let { " em ${catalog.label(RulesSupport.inPlay(s.otherBoard(p)).first { q -> q.instanceId == it }.cardId)}" }.orEmpty()}: base ${attack.damage + if (choice) bonus!!.amount else 0} de dano.${if (choice) " Devolva TODAS as Energias do atacante ao deck e embaralhe." else ""}${if (attack.recoil > 0) " Aplique também ${attack.recoil} de dano no atacante." else ""} ${EffectDescriptions.attack(attack.effect)} Encerra o turno.")
            } } }
        }
    }

    fun consume(s: GameState, p: PlayerId, id: CardId): GameState = if (p == PlayerId.BOT) {
        val index = s.botPrivateHand.indexOfFirst { same(it, id) }; require(index >= 0)
        s.copy(botPrivateHand = s.botPrivateHand.filterIndexed { i, _ -> i != index })
    } else { require(s.human.handCount > 0); s.withBoard(p, s.human.copy(handCount = s.human.handCount - 1)) }
    private fun addHand(s: GameState, p: PlayerId, ids: List<CardId>): GameState = if (p == PlayerId.BOT) s.copy(botPrivateHand = s.botPrivateHand + ids)
        else s.withBoard(p, s.human.copy(handCount = s.human.handCount + ids.size))
    private fun removeDiscard(s: GameState, p: PlayerId, id: CardId): GameState {
        val b = s.board(p); val i = b.discard.indexOfFirst { same(it, id) }; require(i >= 0)
        return s.withBoard(p, b.copy(discard = b.discard.filterIndexed { index, _ -> index != i }))
    }
    private fun map(s: GameState, p: PlayerId, transform: (PokemonInPlay) -> PokemonInPlay): GameState {
        val b = s.board(p); return s.withBoard(p, b.copy(active = b.active?.let(transform), bench = b.bench.map(transform)))
    }
    fun switch(s: GameState, p: PlayerId, targetId: String): GameState {
        val b = s.board(p); val target = b.bench.first { it.instanceId == targetId }
        val old = b.active!!.copy(conditions = emptySet(), paralyzedOnTurn = null, blockedAttack = null, blockedAttackTurn = null,
            retreatBlockedTurn = null, basicProtectionTurn = null)
        return s.withBoard(p, b.swapActiveWithBench(target.instanceId, old))
    }
    private fun enqueue(s: GameState, steps: List<EffectStep>) = normalize(s.copy(effects = s.effects + steps))
    fun attackToolTriggers(before: GameState, after: GameState): GameState {
        val p = before.turn.actor
        val defender = before.otherBoard(p).active ?: return after
        val remaining = RulesSupport.inPlay(after.otherBoard(p)).firstOrNull { it.instanceId == defender.instanceId } ?: return after
        if (remaining.damage <= defender.damage) return after
        val changed = if (card(defender.cardId).ability == "spiny-skull" && RulesSupport.abilityEnabled(before, defender) && !RulesSupport.protectedFromCounters(after, p, after.board(p).active!!, attack = false))
            map(after, p) { if (it.instanceId == before.board(p).active?.instanceId) it.copy(damage = it.damage + 30) else it } else after
        return when (defender.tool?.let(::card)?.effect) {
            "lucky-helmet" -> enqueue(changed, listOf(EffectStep("draw", p.opponent(), 2)))
            "punk-helmet" -> if (card(defender.cardId).type == EnergyType.DARKNESS)
                map(changed, p) { if (it.instanceId == before.board(p).active?.instanceId) it.copy(damage = it.damage + 40) else it } else changed
            else -> changed
        }
    }
    fun useTrainer(state: GameState, a: GameAction.PlayTrainer): GameState {
        val p = state.turn.actor; val c = card(a.cardId)
        if(c.effect=="legendary-pyroduct")return four.playPairedStadium(state,a)
        var s = consume(state, p, a.cardId)
        if (kind(c) == "Tool") return map(s, p) { if (it.instanceId == a.targetId) it.copy(tool = a.cardId) else it }
        if (kind(c) == "Stadium") {
            s.stadium?.let { old -> s = s.withBoard(old.owner, s.board(old.owner).copy(discard = s.board(old.owner).discard + listOfNotNull(old.cardId,old.otherHalf))) }
            return s.copy(stadium = StadiumCard(a.cardId, p), turn = s.turn.copy(stadiumPlayed = true))
        }
        s = s.withBoard(p, s.board(p).copy(discard = s.board(p).discard + a.cardId))
            .copy(turn = s.turn.copy(supporterPlayed = s.turn.supporterPlayed || c.supporter,
                rocketSupporterPlayed = s.turn.rocketSupporterPlayed || c.supporter && RulesSupport.rocket(c.id, catalog)))
        fun step(kind: String, count: Int = 1, filter: String = "any", destination: String = "hand", optional: Boolean = false) = EffectStep(kind, p, count, filter, destination, optional)
        if (c.supporter && c.ancient) s = s.copy(usedAbilities = s.usedAbilities + "ancient-supporter")
        val steps = when (c.effect) {
            "dawn" -> listOf("basic-pokemon", "stage-1", "stage-2").map { step("search", filter = it, optional = true) }
            "hilda" -> listOf("evolution", "any-energy").map { step("search", filter = it, optional = true) }
            "poke-pad" -> listOf(step("search", filter = "non-rule-pokemon", optional = true))
            "cyrano" -> listOf(step("search", 3, "pokemon-ex", optional = true))
            "lana-aid" -> listOf(step("recover", 3, "lana-recover", optional = true))
            "sacred-ash" -> listOf(step("recover", 5, "pokemon", "deck", true))
            "wondrous-patch" -> listOf(step("attach-discard", filter = "energy-type:PSYCHIC", destination = "bench").copy(targetEnergyType = EnergyType.PSYCHIC))
            "n-pp-up" -> listOf(step("attach-discard", filter = "n-basic-energy", destination = "bench"))
            "janine" -> listOf(step("training-janine", 2, optional = true))
            "wally-compassion" -> listOf(step("training-wally"))
            "black-belt" -> { s = s.copy(usedAbilities = s.usedAbilities + "black-belt"); emptyList() }
            "eri" -> listOf(step(if (p.opponent() == PlayerId.HUMAN) "training-reveal-hand" else "training-eri", 2).copy(sourceId = "training-eri", chosen = if (p.opponent() == PlayerId.BOT) s.botPrivateHand else emptyList()))
            "special-red-card" -> {
                val opponent = p.opponent(); val count = handSize(s, opponent); val board = s.board(opponent)
                if (opponent == PlayerId.BOT) s = VirtualBot.returnHand(s, bottom = true).copy(botPrivateHand = emptyList())
                s = s.withBoard(opponent, board.copy(knownDeckCount = board.knownDeckCount!! + count, handCount = if (opponent == PlayerId.HUMAN) 0 else board.handCount))
                if (count > 0) listOf(EffectStep("draw", opponent, 3)) else emptyList()
            }

            "auto-program" -> {
                c.automaticRule!!.program!!.steps(p)
            }
            "rocket-proton" -> listOf(step("search", 3, "rocket-basic", optional = true))
            "rocket-petrel" -> listOf(step("search", filter = "trainer", optional = true))
            "rocket-transceiver" -> listOf(step("search", filter = "rocket-supporter", optional = true))
            "rocket-ariana" -> listOf(step("draw-to", if (RulesSupport.inPlay(s.board(p)).all { RulesSupport.rocket(it.cardId, catalog) }) 8 else 5))
            "rocket-archer" -> listOf(step("reset-both", destination = "rocket-archer"))
            "rocket-giovanni" -> listOf(step("rocket-giovanni"))
            "energy-switch" -> listOf(step("rocket-energy-switch"))
            "scramble-switch" -> listOf(step("rocket-scramble"))
            "gong" -> listOf(step("search", filter = "gong", optional = true))
            "energy-search" -> listOf(step("search", filter = "energy", optional = true))
            "adventure-lantern" -> listOf(step("search", filter = "energy-type:FIRE", optional = true),
                step("search", filter = "energy-type:LIGHTNING", optional = true))
            "ultra" -> listOf(step("discard", 2), step("search", filter = "pokemon", optional = true))
            "vessel" -> listOf(step("discard"), step("search", 2, "energy", optional = true))
            "box" -> listOf(step("discard", 3)) + listOf("Item", "Tool", "Supporter", "Stadium").map { step("search", filter = it, optional = true) }
            "arven" -> listOf("Item", "Tool").map { step("search", filter = it, optional = true) }
            "iris" -> listOf(step("discard"), step("draw-to", 6))
            "lillie" -> listOf(step("shuffle-hand"), step("draw", if (s.board(p).prizesRemaining == 6) 8 else 6))
            "iono" -> listOf(step("reset-both", destination = "bottom"))
            "stamp" -> listOf(step("reset-both", destination = "shuffle"))
            "gust", "catcher" -> listOf(step("gust"))
            "switch" -> listOf(step("switch"))
            "surfer" -> listOf(step("switch"), step("draw-to", 5))
            "judge" -> listOf(step("reset-both", destination = "judge"))
            "az" -> listOf(EffectStep("dialga-az", p, sourceId = s.board(p).active!!.instanceId))
            "brock" -> listOf(step("dialga-brock"))
            "gwynn" -> listOf(EffectStep("dialga-discard", p, count = 2, filter = "non-rule-pokemon", sourceId = "gwynn"))
            "waitress", "drayton", "deduction" -> listOf(EffectStep("dialga-top", p,
                count = minOf(s.board(p).knownDeckCount!!, when (c.effect) { "waitress" -> 6; "drayton" -> 7; else -> 3 }), sourceId = c.effect))
            "iron-defender" -> { s = s.copy(ironDefense = s.ironDefense + (p to (s.ironDefense[p].orEmpty() + (s.turn.number + 1)))); emptyList() }
            "stretcher" -> listOf(step("recover", filter = "recover"))
            "rod" -> listOf(step("recover", 3, "recover", "deck", true).copy(minimum = 1))
            "poffin" -> listOf(step("search", minOf(2, RulesSupport.benchLimit(s,p)- s.board(p).bench.size), "poffin", "bench", true))
            "mela" -> listOf(step("attach-discard", filter = "fire"), step("draw-to", 6))
            "turo" -> listOf(step("return"))
            "candy" -> listOf(step("candy"))
            "power" -> { s = s.copy(powerBonus = s.powerBonus + 30); emptyList() }
            else -> league.trainerSteps(s,c.effect!!) ?: four.trainerSteps(s,c.effect!!) ?: november.trainerSteps(s,c.effect!!)
                ?: error("Efeito não implementado: ${c.effect}")
        }
        return enqueue(s, steps)
    }
    fun useAbility(state: GameState, a: GameAction.UseAbility): GameState {
        val p = state.turn.actor; val pokemon = RulesSupport.inPlay(state.board(p)).first { it.instanceId == a.pokemonId }
        val ability = card(pokemon.cardId).ability!!
        val s = state.copy(usedAbilities = state.usedAbilities + abilityKey(pokemon, ability))
        val steps = when (ability) {
            "trade" -> listOf(EffectStep("discard", p), EffectStep("draw", p, 2))
            "run-away-draw" -> listOf(EffectStep("draw", p, 3), EffectStep("training-shuffle-pokemon", p, sourceId = pokemon.instanceId))
            "subjugating-chains" -> listOf(EffectStep("training-chains", p))
            "adrena-brain" -> listOf(EffectStep("training-adrena-source", p))
            "auto-ability" -> card(pokemon.cardId).abilityProgram!!.steps(p)
            "charging-up" -> listOf(EffectStep("attach-discard", p, filter = "energy", sourceId = pokemon.instanceId))
            "lunar" -> listOf(EffectStep("discard", p, filter = "fighting"), EffectStep("draw", p, 3))
            "fez" -> listOf(EffectStep("draw", p, 3))
            "xatu" -> listOf(EffectStep("attach-hand", p, filter = "energy-type:PSYCHIC", destination = "bench"), EffectStep("draw", p, 2))
            "recon", "customers" -> listOf(EffectStep(if (p == PlayerId.BOT) "peek" else "human-top", p,
                count = minOf(if (ability == "recon") 2 else 6, s.board(p).knownDeckCount!!), filter = if (ability == "recon") "any" else "Supporter", sourceId = ability))
            else -> league.abilitySteps(s,pokemon) ?: four.abilitySteps(s,pokemon) ?: november.abilitySteps(s, pokemon) ?: error("Habilidade não disponível")
        }
        return enqueue(four.useAbilityMark(s,pokemon), steps)
    }
    fun evolve(s: GameState, p: PlayerId, target: String, id: CardId): GameState = map(s, p) { old ->
        if (old.instanceId == target) old.copy(cardId = id, evolutionStack = old.evolutionStack + old.cardId, lastEvolvedOnTurn = s.turn.number,
            conditions = emptySet(), paralyzedOnTurn = null, blockedAttack = null, blockedAttackTurn = null,
            retreatBlockedTurn = null, basicProtectionTurn = null) else old
    }
    fun playedBasic(s: GameState, id: CardId): GameState = if (card(id).ability == "last-ditch-catch" && "last-ditch" !in s.usedAbilities &&
        s.stadium?.let { card(it.cardId).effect } != "rocket-watchtower") enqueue(s, listOf(EffectStep("training-last-ditch", s.turn.actor, optional = true))) else four.playedBasic(s,id)
    fun attachedFromHand(s: GameState, id: CardId, target: String): GameState = when (card(id).effect) {
        "enriching-energy" -> enqueue(s, listOf(EffectStep("draw", s.turn.actor, 4)))
        "telepathic-energy" -> if (RulesSupport.inPlay(s.board(s.turn.actor)).first { it.instanceId == target }.let { card(it.cardId).type } == EnergyType.PSYCHIC)
            enqueue(s, listOf(EffectStep("search", s.turn.actor, minOf(2, RulesSupport.benchLimit(s,s.turn.actor) - s.board(s.turn.actor).bench.size), "basic-type:PSYCHIC", "bench", true))) else s
        else -> s
    }
    fun evolvedFromHand(s: GameState, id: CardId): GameState = when (card(id).ability) {
        "psychic-draw-2", "psychic-draw-3" -> enqueue(s, listOf(EffectStep("training-evolve-draw", s.turn.actor, if (card(id).ability == "psychic-draw-2") 2 else 3, optional = true)))
        "hariyama" -> if (s.otherBoard(s.turn.actor).bench.isNotEmpty()) enqueue(s, listOf(EffectStep("gust", s.turn.actor, optional = true))) else s
        "sneaky-bite", "biting-spree" -> enqueue(s, listOf(EffectStep("rocket-bite", s.turn.actor,
            count = minOf(if (card(id).ability == "biting-spree") 2 else 1, RulesSupport.inPlay(s.otherBoard(s.turn.actor)).size), optional = true)))
        else -> s
    }

    private fun damage(s: GameState, p: PlayerId, attack: AttackDefinition, target: PokemonInPlay, base: Int = attack.damage): Int {
        return RulesSupport.attackDamage(s, p, attack, target, base)
    }
    fun attack(state: GameState, a: GameAction.Attack, copiedAttack: AttackDefinition? = null): GameState {
        val p = state.turn.actor; val active = state.board(p).active!!
        val attack = copiedAttack ?: attacks(state, active).first { it.id == a.attackId }
        var s = state
        if (SpecialCondition.CONFUSED in active.conditions && a.confusionHeads == false) {
            return map(s, p) { if (it.instanceId == active.instanceId) it.copy(damage = it.damage + 30) else it }.copy(betweenTurns = true, checkupPending = true, repeatAttackPokemon = null)
        }
        league.attackOverride(state,attack)?.let{return normalize(it)}
        four.attackOverride(state,a,attack)?.let { return normalize(it) }
        if (attack.effect == "powerful-hand") {
            val target = s.otherBoard(p).active!!
            val count = handSize(s, p) * 20
            return map(s, p.opponent()) { if (it.instanceId == target.instanceId && !RulesSupport.protectedFromCounters(s, p.opponent(), it, attack = true)) it.copy(damage = it.damage + count) else it }.copy(betweenTurns = true, checkupPending = true)
        }
        if (attack.effect == "steel-cutter") return enqueue(s.copy(betweenTurns = true, checkupPending = true),
            listOf(EffectStep("dialga-discard", p, count = 2, filter = "energy-type:METAL", sourceId = "steel-cutter")))
        if (attack.effect == "erasure-ball") return enqueue(s.copy(betweenTurns = true, checkupPending = true),
            listOf(EffectStep("rocket-erasure", p, count = 2, optional = true, sourceId = attack.id)))
        if (attack.effect == "triple") return enqueue(s.copy(betweenTurns = true, checkupPending = true), listOf(EffectStep("coin", p, 3, sourceId = active.instanceId)))
        val bonus = attack.program?.instructions?.firstOrNull { it.opcode == EffectOpcode.RETURN_ENERGY_BONUS }
        if (a.programChoice) {
            require(bonus != null && active.energies.isNotEmpty())
            val returned = active.energies.map { it.cardId }
            val zones = s.virtualBot
            s = map(s, p) { if (it.instanceId == active.instanceId) it.copy(energies = emptyList()) else it }
            s = s.withBoard(p, s.board(p).copy(knownDeckCount = s.board(p).knownDeckCount!! + returned.size))
            if (p == PlayerId.BOT && zones != null) s = s.copy(virtualBot = VirtualBot.shuffled(zones, zones.deck + returned))
        }
        if (attack.effect !in setOf("devolution", "tm-evolve")) {
            val target = if (a.targetId != null) RulesSupport.inPlay(s.otherBoard(p)).first { it.instanceId == a.targetId } else s.otherBoard(p).active!!
            val dealt = damage(s, p, attack, target, attack.damage + if (a.programChoice) bonus!!.amount else 0)
            s = map(s, p.opponent()) { if (it.instanceId == target.instanceId) it.copy(damage = it.damage + dealt) else it }
            if (target.tool?.let(::card)?.effect == "haban-berry" && card(active.cardId).type == EnergyType.DRAGON && attack.effect != "shred" &&
                RulesSupport.attackDamage(state, p, attack, target, attack.damage + if (a.programChoice) bonus!!.amount else 0, ignoreHaban = true) > 0) {
                s = map(s, p.opponent()) { if (it.instanceId == target.instanceId) it.copy(tool = null) else it }
                s = s.withBoard(p.opponent(), s.otherBoard(p).copy(discard = s.otherBoard(p).discard + target.tool))
            }
            val programRecoil = attack.program?.instructions?.filter { it.opcode == EffectOpcode.SELF_DAMAGE }?.sumOf { it.amount } ?: 0
            s = map(s, p) { if (it.instanceId == active.instanceId) it.copy(damage = it.damage + attack.recoil + programRecoil,
                blockedAttack = when (attack.effect) { "cooldown" -> attack.id; "blood-moon", "no-attack" -> "*"; else -> it.blockedAttack },
                blockedAttackTurn = if (attack.effect in setOf("cooldown", "blood-moon", "no-attack")) s.turn.number + 2 else it.blockedAttackTurn,
                basicProtectionTurn = if (attack.effect == "coated") s.turn.number + 1 else it.basicProtectionTurn) else it }
            if (attack.effect == "corner" && !RulesSupport.protectedFromAttackEffects(s, p.opponent(), target)) s = map(s, p.opponent()) {
                if (it.instanceId == target.instanceId) it.copy(retreatBlockedTurn = s.turn.number + 1) else it
            }
            if (attack.effect in setOf("confuse", "poison") && !RulesSupport.protectedFromAttackEffects(s, p.opponent(), target)) s = map(s, p.opponent()) {
                if (it.instanceId != target.instanceId || card(it.cardId).effect == "skull-fossil") it else {
                    val condition = if (attack.effect == "confuse") SpecialCondition.CONFUSED else SpecialCondition.POISONED
                    it.copy(conditions = (if (condition == SpecialCondition.CONFUSED) it.conditions - setOf(SpecialCondition.ASLEEP, SpecialCondition.PARALYZED) else it.conditions) + condition,
                        paralyzedOnTurn = if (condition == SpecialCondition.CONFUSED) null else it.paralyzedOnTurn)
                }
            }
        }
        if (attack.effect == "item-lock") s = s.copy(itemLocks = s.itemLocks + (p.opponent() to s.turn.number + 1))
        if (attack.switchSelf && a.switchTo != null) s = switch(s, p, a.switchTo)
        val effects = when (attack.effect) {
            "thieving-swipe" -> if (handSize(s, p.opponent()) > 0) listOf(EffectStep(if (p.opponent() == PlayerId.HUMAN) "training-reveal-hand" else "training-thieving", p, sourceId = "training-thieving", chosen = if (p.opponent() == PlayerId.BOT) s.botPrivateHand else emptyList())) else emptyList()
            "tuck-tail" -> listOf(EffectStep("training-tuck-tail", p, sourceId = active.instanceId))
            "find-friend" -> listOf(EffectStep("search", p, filter = "pokemon", optional = true))
            "draw-three" -> listOf(EffectStep("draw", p, 3))
            "memory-lock" -> if (RulesSupport.protectedFromAttackEffects(s, p.opponent(), s.otherBoard(p).active!!)) emptyList() else listOf(EffectStep("dialga-memory", p, sourceId = s.otherBoard(p).active!!.instanceId))
            "discard-defender-energy" -> if (RulesSupport.protectedFromAttackEffects(s, p.opponent(), s.otherBoard(p).active!!)) emptyList() else listOf(EffectStep("dialga-discard-energy", p, sourceId = s.otherBoard(p).active!!.instanceId))
            "assassins-return" -> listOf(EffectStep("rocket-return", p, optional = true, sourceId = active.instanceId))
            "aura" -> listOf(EffectStep("attach-discard", p, 3, "fighting", "bench", true))
            "phantom" -> listOf(EffectStep("counters", p, 6))
            "tm-evolve" -> listOf(EffectStep("evolve-deck", p, 2, optional = true))
            "devolution" -> {
                RulesSupport.inPlay(s.otherBoard(p)).filter { it.evolutionStack.isNotEmpty() && !RulesSupport.protectedFromAttackEffects(s, p.opponent(), it) }.forEach { old ->
                    s = map(s, p.opponent()) { if (it.instanceId == old.instanceId) it.copy(cardId = old.evolutionStack.last(), evolutionStack = old.evolutionStack.dropLast(1),
                        conditions = emptySet(), paralyzedOnTurn = null, blockedAttack = null, blockedAttackTurn = null,
                        retreatBlockedTurn = null, basicProtectionTurn = null, lastEvolvedOnTurn = s.turn.number) else it }
                    s = addHand(s, p.opponent(), listOf(old.cardId))
                }
                emptyList()
            }
            else -> league.attackSteps(s,attack) ?: four.attackSteps(s,attack) ?: november.attackSteps(s, attack) ?: emptyList()
        }
        val festival=card(active.cardId).ability=="league-festival" && RulesSupport.abilityEnabled(state,active) &&
            state.stadium?.let{card(it.cardId).identityName}=="Festival Grounds" && state.repeatAttackPokemon==null
        return enqueue(s.copy(betweenTurns = !festival, checkupPending = !festival,repeatAttackPokemon=if(festival)active.instanceId else null), effects)
    }

    fun choices(s: GameState): List<LegalAction> {
        val step = s.effects.firstOrNull() ?: return emptyList()
        if (league.handles(step)) return league.choices(s)
        if (four.handles(step)) return four.choices(s)
        if (november.handles(step)) return november.choices(s)
        if (training.handles(step)) return training.choices(s)
        if (rocket.handles(step)) return rocket.choices(s)
        if (dialga.handles(step)) return dialga.choices(s)
        if (step.player == PlayerId.BOT && step.kind in setOf("search", "evolve-deck") && !step.candidatesReady) return emptyList()
        val p = step.player; val b = s.board(p)
        val result = mutableListOf<LegalAction>()
        fun add(id: CardId? = null, target: String? = null, text: String, option: String = "pick") {
            val position = if (target == null) "" else PlayerId.entries.firstNotNullOfOrNull { owner ->
                val board = s.board(owner); val pokemon = RulesSupport.inPlay(board).firstOrNull { it.instanceId == target }
                pokemon?.let { " ${if (owner == PlayerId.BOT) "BOT" else "Jogador"}, ${if (it == board.active) "Ativo" else "Banco ${board.bench.indexOf(it) + 1}"}, dano ${it.damage}, Energias ${it.energies.size}." }
            }.orEmpty()
            result += LegalAction("effect:$option:${id?.let(::catalogKey)}:$target", GameAction.ResolveEffect(id, target, option), text + position)
        }
        fun select(ids: List<CardId>, text: String) { ids.distinctBy(::catalogKey).forEach { add(it, text = "$text ${catalog.label(it)}. Confirme o movimento físico.") } }
        when (step.kind) {
            "discard" -> select(hand(s, p).filter { matches(card(it), step.filter) }, "Descarte da mão")
            "search", "human-top" -> if (step.kind != "human-top" || step.filter != "any") select(cards(s, p).filter { matches(it, step.filter) && RulesSupport.remaining(s, p, it.id) > 0 && (p != PlayerId.BOT || it.id in step.chosen) && (step.destination != "bench" || b.bench.size < RulesSupport.benchLimit(s,p)) }.map { it.id },
                if (step.kind == "human-top") "Declaro encontrar entre as cartas olhadas e revelar" else "Após procurar no deck físico, revele e mova para ${if (step.destination == "bench") "o Banco" else "a mão"}; embaralhe ao concluir:")
            "pick-top" -> select(step.chosen.filter { matches(card(it), step.filter) }, "Escolha entre as cartas olhadas e mova para a mão; coloque as demais ${if (step.sourceId == "recon") "no fundo" else "de volta e embaralhe"}:")
            "recover" -> select(b.discard.filter { matches(card(it), step.filter) }, "Recupere do descarte para ${if (step.destination == "deck") "o deck e embaralhe" else "a mão"}:")
            "gust" -> s.otherBoard(p).bench.forEach { add(target = it.instanceId, text = "Traga ${catalog.label(it.cardId)} do Banco adversário a Ativo.") }
            "switch" -> b.bench.forEach { add(target = it.instanceId, text = "Troque seu Ativo com ${catalog.label(it.cardId)}.") }
            "return" -> RulesSupport.inPlay(b).forEach { add(target = it.instanceId, text = "Retorne ${catalog.label(it.cardId)} e sua pilha de evolução para a mão; descarte Energias e ferramenta.") }
            "heal" -> RulesSupport.inPlay(b).filter { it.damage > 0 }.forEach { add(target = it.instanceId, text = "Cure ${step.amount} de dano de ${catalog.label(it.cardId)}.") }
            "candy" -> candyPairs(s, p).forEach { (id, target) -> add(id, target.instanceId, "Evolua ${catalog.label(target.cardId)} diretamente para ${catalog.label(id)} da mão.") }
            "evolve-deck" -> b.bench.filter { it.instanceId !in step.targets }.forEach { target ->
                cards(s, p).filter { it.evolvesFrom == card(target.cardId).identityName && RulesSupport.remaining(s, p, it.id) > 0 && (p != PlayerId.BOT || it.id in step.chosen) }.forEach { c ->
                    add(c.id, target.instanceId, "Procure no deck e evolua ${catalog.label(target.cardId)} para ${c.originalName}; embaralhe ao concluir.")
                }
            }
            "attach-discard", "attach-hand" -> {
                val source = if (step.kind == "attach-hand") hand(s, p) else b.discard
                val targets = (if (step.destination == "bench") b.bench else RulesSupport.inPlay(b)).filter {
                    (step.targetEnergyType == null || card(it.cardId).type == step.targetEnergyType) &&
                        (step.filter != "n-basic-energy" || card(it.cardId).identityName.startsWith("N's ")) &&
                        (step.sourceId == null || step.sourceId == it.instanceId) &&
                        (!step.sameTarget || step.targets.isEmpty() || it.instanceId == step.targets.first())
                }
                source.filter { matches(card(it), step.filter) }.distinctBy(::catalogKey).forEach { id -> targets.forEach { target ->
                    add(id, target.instanceId, "Ligue ${catalog.label(id)} ${if (step.kind == "attach-hand") "da mão" else "do descarte"} a ${catalog.label(target.cardId)}. Não gasta a ligação manual.")
                } }
            }
            "counters" -> s.otherBoard(p).bench.forEach { add(target = it.instanceId, text = if (RulesSupport.protectedFromCounters(s, p.opponent(), it, attack = true))
                "Escolha ${catalog.label(it.cardId)} no Banco: a proteção impedirá este contador. Faltam ${step.count}."
                else "Coloque 1 contador de dano em ${catalog.label(it.cardId)} no Banco adversário; faltam ${step.count}.") }
        }
        if (step.optional && step.minimum == 0 || step.kind == "human-top" && step.filter == "Supporter" || step.kind == "pick-top" && step.filter == "Supporter")
            add(text = "Concluir esta busca/efeito sem escolher mais cartas; embaralhe quando indicado.", option = "finish")
        if (step.kind == "human-top" && step.filter == "any") add(text = "Olhei as cartas fisicamente, coloquei uma na mão e a outra no fundo, sem informar identidades privadas.", option = "hidden")
        return result
    }

    fun resolve(state: GameState, a: GameAction.ResolveEffect): GameState {
        if(state.effects.firstOrNull()?.let(league::handles)==true)return normalize(league.resolve(state,a))
        val step = state.effects.first(); val p = step.player
        if (four.handles(step)) return normalize(four.resolve(state,a))
        if (november.handles(step)) return normalize(november.resolve(state, a))
        if (training.handles(step)) return normalize(training.resolve(state, a, this))
        if (rocket.handles(step)) return normalize(rocket.resolve(state, a))
        if (dialga.handles(step)) return normalize(dialga.resolve(state, a))
        var s = state
        if (step.kind == "coin") {
            require(a.option in setOf("heads", "tails") && a.cardId == null && a.targetId == null)
            val heads = step.amount + if (a.option == "heads") 1 else 0
            if (step.count > 1) return s.copy(effects = listOf(step.copy(count = step.count - 1, amount = heads)) + s.effects.drop(1))
            val attacker = s.board(p).active!!; val attack = attacks(s, attacker).first { it.effect == "triple" }
            val target = s.otherBoard(p).active!!
            val dealt = damage(s, p, attack, target, heads * 10)
            s = map(s, p.opponent()) { if (it.instanceId == target.instanceId) it.copy(damage = it.damage + dealt) else it }
            return normalize(s.copy(effects = s.effects.drop(1)))
        }
        require(choices(s).any { it.action == a }) { "Escolha não permitida para esta etapa." }
        if (a.option == "finish") return normalize(VirtualBot.deckChoice(s, step, a).copy(effects = s.effects.drop(1)))
        if (a.option == "hidden") {
            s = s.withBoard(p, s.board(p).copy(knownDeckCount = s.board(p).knownDeckCount!! - 1, handCount = s.board(p).handCount + 1))
            return normalize(s.copy(effects = s.effects.drop(1)))
        }
        val id = a.cardId
        when (step.kind) {
            "discard" -> {
                s = consume(s, p, id!!)
                s = s.withBoard(p, s.board(p).copy(discard = s.board(p).discard + id))
            }
            "search", "human-top", "pick-top" -> {
                s = s.withBoard(p, s.board(p).copy(knownDeckCount = s.board(p).knownDeckCount!! - 1))
                s = if (step.destination == "bench") s.withBoard(p, s.board(p).copy(bench = s.board(p).bench + PokemonInPlay(nextId(), id!!, s.turn.number))) else addHand(s, p, listOf(id!!))
            }
            "recover" -> {
                s = removeDiscard(s, p, id!!)
                s = if (step.destination == "deck") s.withBoard(p, s.board(p).copy(knownDeckCount = s.board(p).knownDeckCount!! + 1)) else addHand(s, p, listOf(id))
            }
            "attach-discard", "attach-hand" -> {
                s = if (step.kind == "attach-hand") consume(s, p, id!!) else removeDiscard(s, p, id!!)
                s = map(s, p) { if (it.instanceId == a.targetId) it.copy(energies = it.energies + AttachedEnergy(nextId(), id)) else it }
            }
            "gust" -> s = switch(s, p.opponent(), a.targetId!!)
            "switch" -> s = switch(s, p, a.targetId!!)
            "heal" -> s = map(s, p) { if (it.instanceId == a.targetId) it.copy(damage = (it.damage - step.amount).coerceAtLeast(0)) else it }
            "return" -> {
                val b = s.board(p); val target = RulesSupport.inPlay(b).first { it.instanceId == a.targetId }
                s = s.withBoard(p, b.copy(active = b.active?.takeUnless { it.instanceId == target.instanceId }, bench = b.bench - target,
                    discard = b.discard + target.energies.map { it.cardId } + listOfNotNull(target.tool)))
                s = addHand(s, p, target.evolutionStack + target.cardId)
            }
            "candy" -> { s = consume(s, p, id!!); s = evolve(s, p, a.targetId!!, id) }
            "evolve-deck" -> { s = s.withBoard(p, s.board(p).copy(knownDeckCount = s.board(p).knownDeckCount!! - 1)); s = evolve(s, p, a.targetId!!, id!!) }
            "counters" -> s = map(s, p.opponent()) { if (it.instanceId == a.targetId && !RulesSupport.protectedFromCounters(s, p.opponent(), it, attack = true)) it.copy(damage = it.damage + 10) else it }
        }
        val repeat = step.kind in setOf("discard", "search", "recover", "attach-discard", "evolve-deck", "counters") && step.count > 1
        val selected = step.chosen.toMutableList().also { if (step.kind in setOf("search", "evolve-deck") && id != null) it.remove(id) }
        val rest = if (repeat) listOf(step.copy(count = step.count - 1, minimum = (step.minimum - 1).coerceAtLeast(0), targets = step.targets + listOfNotNull(a.targetId), chosen = selected)) + s.effects.drop(1) else s.effects.drop(1)
        val next = normalize(VirtualBot.deckChoice(s, step, a).copy(effects = rest))
        return if (step.kind == "candy") evolvedFromHand(next, id!!) else if (step.kind == "attach-hand") attachedFromHand(next, id!!, a.targetId!!) else next
    }
    fun peek(s: GameState, a: GameAction.RecordPeek): GameState {
        val step = s.effects.first()
        if (step.kind in setOf("four-slowking-top","four-explorers-look"))
            return normalize(four.recordPeek(s,a.cardId))
        if (step.kind == "training-reveal-hand") return normalize(training.reveal(s, a.cardId))
        if (step.kind == "dialga-top") {
            require(step.player == PlayerId.BOT && s.virtualBot == null && step.chosen.size < step.count)
            require(RulesSupport.remaining(s, PlayerId.BOT, a.cardId) > step.chosen.count { same(it, a.cardId) } && cards(s, PlayerId.BOT).any { same(it.id, a.cardId) })
            val chosen = step.chosen + a.cardId
            return normalize(s.copy(effects = listOf(step.copy(chosen = chosen,
                kind = if (chosen.size == step.count) "dialga-top-choice" else step.kind)) + s.effects.drop(1)))
        }
        require(step.kind == "peek" && step.player == PlayerId.BOT && step.chosen.size < step.count)
        require(RulesSupport.remaining(s, PlayerId.BOT, a.cardId) > 0 && cards(s, PlayerId.BOT).any { same(it.id, a.cardId) })
        val chosen = step.chosen + a.cardId
        val next = if (chosen.size == step.count) step.copy(kind = "pick-top", chosen = chosen, count = 1) else step.copy(chosen = chosen)
        return normalize(s.copy(effects = listOf(next) + s.effects.drop(1)))
    }
    fun searchCandidates(s: GameState): List<CardId> {
        val step = s.effects.firstOrNull() ?: return emptyList()
        if (step.player != PlayerId.BOT || step.kind !in setOf("search", "evolve-deck") || step.candidatesReady) return emptyList()
        return cards(s, PlayerId.BOT).filter { c -> RulesSupport.remaining(s, PlayerId.BOT, c.id) > step.chosen.count { same(it, c.id) } &&
            if (step.kind == "search") matches(c, step.filter) && (step.destination != "bench" || s.bot.bench.size < RulesSupport.benchLimit(s,PlayerId.BOT))
            else s.bot.bench.any { it.instanceId !in step.targets && card(it.cardId).identityName == c.evolvesFrom }
        }.map { it.id }
    }
    fun reportSearch(s: GameState, a: GameAction.ReportSearch): GameState {
        val step = s.effects.first()
        require(step.player == PlayerId.BOT && step.kind in setOf("search", "evolve-deck") && !step.candidatesReady)
        require(if (a.complete) a.cardId == null else a.cardId in searchCandidates(s))
        val next = if (a.complete) step.copy(candidatesReady = true) else step.copy(chosen = step.chosen + a.cardId!!)
        return normalize(s.copy(effects = listOf(next) + s.effects.drop(1)))
    }
    fun draw(s: GameState, a: GameAction.RecordDraw): GameState {
        val step = s.effects.first(); val p = step.player
        require(step.kind == "draw" && (s.board(p).knownDeckCount ?: 0) > 0)
        require(if (p == PlayerId.HUMAN) a.cardId == null else a.cardId != null && RulesSupport.remaining(s, p, a.cardId) > 0 && cards(s, p).any { same(it.id, a.cardId) })
        var next = (if (p == PlayerId.BOT) VirtualBot.draw(s, a.cardId) else s).withBoard(p, s.board(p).copy(knownDeckCount = s.board(p).knownDeckCount!! - 1))
        next = if (p == PlayerId.BOT) addHand(next, p, listOf(a.cardId!!)) else next.withBoard(p, next.board(p).copy(handCount = next.board(p).handCount + 1))
        return normalize(next.copy(effects = if (step.count > 1) listOf(step.copy(count = step.count - 1)) + s.effects.drop(1) else s.effects.drop(1)))
    }

    fun normalize(state: GameState): GameState {
        var s = league.enforce(state)
        while (s.effects.isNotEmpty()) {
            val step = s.effects.first(); val p = step.player; val b = s.board(p); val rest = s.effects.drop(1)
            val autoLeague=league.automatic(s)
            if(autoLeague!=null){s=league.enforce(autoLeague);continue}
            val autoFour = four.automatic(s)
            if(autoFour != null) {s = autoFour;continue}
            val automatic = november.automatic(s)
            if (automatic != null) { s = automatic; continue }
            when (step.kind) {
                "dialga-top" -> {
                    val next = dialga.prepareTop(s)
                    if (next == s) return s
                    s = next
                }
                "shuffle-hand" -> {
                    val count = handSize(s, p)
                    if (p == PlayerId.BOT) s = VirtualBot.returnHand(s, bottom = false)
                    s = s.withBoard(p, b.copy(knownDeckCount = b.knownDeckCount!! + count, handCount = if (p == PlayerId.HUMAN) 0 else b.handCount))
                    if (p == PlayerId.BOT) s = s.copy(botPrivateHand = emptyList())
                    s = s.copy(effects = rest)
                }
                "reset-both" -> {
                    val total = handSize(s, p) + handSize(s, p.opponent())
                    s = VirtualBot.returnHand(s, bottom = step.destination == "bottom")
                    PlayerId.entries.forEach { player ->
                        val board = s.board(player); val count = handSize(s, player)
                        s = s.withBoard(player, board.copy(knownDeckCount = board.knownDeckCount!! + count, handCount = if (player == PlayerId.HUMAN) 0 else board.handCount))
                    }
                    s = s.copy(botPrivateHand = emptyList(), effects =
                        if (step.destination == "bottom" && total == 0) rest else listOf(
                            EffectStep("draw", p, if (step.destination == "bottom") s.board(p).prizesRemaining else if (step.destination == "judge") 4 else 5),
                            EffectStep("draw", p.opponent(), if (step.destination == "bottom") s.otherBoard(p).prizesRemaining else if (step.destination == "judge") 4 else if (step.destination == "rocket-archer") 3 else 2)) + rest)
                }
                "draw-to" -> s = s.copy(effects = listOf(step.copy(kind = "draw", count = (step.count - handSize(s, p)).coerceAtLeast(0))) + rest)
                "draw" -> {
                    val count = minOf(step.count, b.knownDeckCount ?: 0)
                    if (count == 0) s = s.copy(effects = rest) else return s.copy(effects = listOf(step.copy(count = count)) + rest)
                }
                "peek" -> {
                    val zones = s.virtualBot
                    if (p != PlayerId.BOT || zones == null) return s
                    s = s.copy(effects = listOf(step.copy(kind = "pick-top", chosen = zones.deck.take(step.count), count = 1)) + rest)
                }
                "training-shuffle-pokemon", "training-tuck-tail" -> s = training.shufflePokemon(s, step).copy(effects = rest)
                "training-reveal-hand" -> if (s.otherBoard(p).handCount == 0) s = s.copy(effects = rest) else return s
                "coin", "four-slowking-top", "four-explorers-look" -> return s
                else -> {
                    if (p == PlayerId.BOT && step.kind in setOf("search", "evolve-deck") && !step.candidatesReady) {
                        val zones = s.virtualBot ?: return s
                        val eligible = searchCandidates(s).map(::catalogKey).toSet()
                        s = s.copy(effects = listOf(step.copy(chosen = zones.deck.filter { catalogKey(it) in eligible }, candidatesReady = true)) + rest)
                        continue
                    }
                    // Empty public destinations/choices have no effect; hidden searches may fail explicitly.
                    val choices = choices(s)
                    if (choices.none { (it.action as GameAction.ResolveEffect).option != "finish" }) {
                        if ((league.handles(step) || four.handles(step) || november.handles(step) || dialga.handles(step) || rocket.handles(step) || training.handles(step)) && choices.isNotEmpty()) {
                            s = if(league.handles(step))league.resolve(s,choices.first().action as GameAction.ResolveEffect) else if(four.handles(step))four.resolve(s,choices.first().action as GameAction.ResolveEffect)
                                else if (november.handles(step)) november.resolve(s, choices.first().action as GameAction.ResolveEffect) else if (training.handles(step)) training.resolve(s, choices.first().action as GameAction.ResolveEffect, this) else if (rocket.handles(step)) rocket.resolve(s, choices.first().action as GameAction.ResolveEffect)
                                else dialga.resolve(s, choices.first().action as GameAction.ResolveEffect)
                            continue
                        }
                        require(step.kind != "discard") { "Não há carta elegível para pagar o custo; desfaça e reconcilie a mão física." }
                        s = VirtualBot.deckChoice(s, step, GameAction.ResolveEffect(option = "finish")).copy(effects = rest)
                    } else return s
                }
            }
        }
        return s
    }
    fun endTools(input: GameState): GameState {
        val state=LeagueDeckEffects.endEnergy(input)
        val p = state.turn.actor; val removed = RulesSupport.inPlay(state.board(p)).mapNotNull { it.tool }.filter { card(it).effect in setOf("tm-evolution", "tm-devolution") }
        val cleared = map(state, p) { if (it.tool?.let(::card)?.effect in setOf("tm-evolution", "tm-devolution")) it.copy(tool = null) else it }
        return cleared.withBoard(p, cleared.board(p).copy(discard = cleared.board(p).discard + removed))
    }
}
