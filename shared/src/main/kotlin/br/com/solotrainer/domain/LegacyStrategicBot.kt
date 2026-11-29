package br.com.solotrainer.domain

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Bounded, local evaluation. Unknown draws, search results and opponent actions are never simulated. */
internal class LegacyStrategicBot internal constructor(
    private val dice: D6,
    private val nanoTime: () -> Long,
    private val catalog: CardLookup,
) : BotDecisionProvider {
    constructor(dice: D6 = D6(), nanoTime: () -> Long = System::nanoTime) : this(dice, nanoTime, LiveCardLookup)
    private class Work(val budget: BotSearchBudget, val clock: () -> Long) {
        private val start = clock()
        var nodes = 0
        var limited = false
        fun take(): Boolean {
            if (nodes >= budget.maxNodes || (clock() - start) / 1_000_000 >= budget.maxMillis) {
                limited = true; return false
            }
            nodes++; return true
        }
    }
    private data class Ranked(val action: LegalAction, var value: Int, val reason: String, val after: GameState?, var turns: Int = 0)

    override suspend fun decide(request: BotDecisionRequest): BotDecisionResult {
        request.view.effectKnowledge?.let { knowledge ->
            if (!knowledge.usable) return BotDecisionResult.Unavailable("Conhecimento fixado incompatível.")
            if (catalog === LiveCardLookup) return LegacyStrategicBot(dice, nanoTime, knowledge.lookup).decide(request)
        }
        val actions = request.legalActions
        if (actions.isEmpty()) return BotDecisionResult.Unavailable("Nenhuma ação legal disponível. Informe compras, buscas, moedas ou Prêmios pendentes.")
        if (actions.any { it.id.isBlank() } || actions.map { it.id }.distinct().size != actions.size)
            return BotDecisionResult.Unavailable("A lista de ações legais contém identificadores vazios ou repetidos.")
        val v = request.view
        if (v.turn.actor != PlayerId.BOT) return BotDecisionResult.Unavailable("Aguarde o turno ou a resolução do BOT.")
        if (v.demonstrated) {
            val legacy = OfflinePolicy(dice).choose(v, actions, request.difficulty)
            return BotDecisionResult.Selected(legacy.copy(reason = "Compatibilidade com demonstração antiga. ${legacy.reason}"))
        }
        if (v.ruleset != CardCatalog.REAL_RULESET ||
            (v.botPrivateHand + RulesSupport.knownCards(v.botPublic) + RulesSupport.knownCards(v.humanPublic)).any { catalog.find(it)?.validated != true })
            return BotDecisionResult.Unavailable("Há cartas ou efeitos sem implementação no motor validado. O BOT estratégico não inventa regras.")
        // A coin is chance, never a strategic choice. Both faces have exactly the
        // same probability regardless of difficulty and regardless of the reward.
        if (v.effectKind == "coin") {
            val outcomes = actions.filter { (it.action as? GameAction.ResolveEffect)?.option in setOf("heads","tails") }
            if (outcomes.size == 2 && outcomes.map { (it.action as GameAction.ResolveEffect).option }.toSet() == setOf("heads","tails")) {
                val (index, rolls) = dice.select(2)
                val selected = outcomes[index]
                val label = if ((selected.action as GameAction.ResolveEffect).option == "heads") "Cara" else "Coroa"
                return BotDecisionResult.Selected(DecisionExplanation(selected.id,
                    "Moeda do efeito sorteada pelo aplicativo: $label. Resultado aleatório, sem decisão estratégica.",
                    diceRolls = rolls, score = 0))
            }
        }
        val work = Work(request.budget, nanoTime)
        var instance = 0
        val engine = SelectedRulesEngine({ 0L }, { "projection-${instance++}" })
        val initial = projection(v)
        val baseline = position(initial, request.strategy)
        val ranked = mutableListOf<Ranked>()
        for (action in actions) {
            currentCoroutineContext().ensureActive()
            if (!work.take()) break
            val (base, reason) = immediate(v, initial, action.action, request)
            val after = if (v.effectKind == null) simulate(engine, initial, action.action) else null
            val delta = if (after == null) 0 else position(after, request.strategy) - baseline
            ranked += Ranked(action, base + if (request.difficulty == Difficulty.APPRENTICE) delta / 8 else delta, reason, after)
        }
        if (ranked.isEmpty()) {
            // Even an exhausted deadline cannot fabricate an action or freeze the caller.
            return BotDecisionResult.Selected(DecisionExplanation(actions.first().id,
                "Limite de cálculo atingido antes da avaliação; primeira ação legal como alternativa segura. ${actions.first().instruction}",
                score = 0, budgetLimited = true))
        }
        if (request.difficulty != Difficulty.APPRENTICE && v.effectKind == null) {
            val depth = if (request.difficulty == Difficulty.COMPETITIVE) 3 else 1
            for (root in ranked.sortedByDescending { it.value }.take(request.budget.beamWidth)) {
                currentCoroutineContext().ensureActive()
                val after = root.after ?: continue
                val future = explore(engine, after, depth, baseline, request, work)
                root.value += (future - (position(after, request.strategy) - baseline)).coerceAtLeast(0) * 3 / 4
                if (!work.limited && after.effects.isEmpty()) {
                    val horizon = if (request.difficulty == Difficulty.COMPETITIVE) 2 else 1
                    val forecast = forecast(after, horizon, request.strategy, work)
                    root.value += forecast.first
                    root.turns = forecast.second
                }
            }
        }
        val best = ranked.maxOf { it.value }
        val tied = ranked.filter { it.value == best }
        val (index, rolls) = dice.select(tied.size)
        val choice = tied[index]
        val level = when (request.difficulty) { Difficulty.APPRENTICE -> "Aprendiz"; Difficulty.INTERMEDIATE -> "Intermediário"; Difficulty.COMPETITIVE -> "Competitivo" }
        val reason = buildString {
            append("$level: ${choice.reason} ${choice.action.instruction} Pontuação estratégica: ${choice.value}.")
            if (choice.turns > 0) append(" Projeção de até ${choice.turns} turno(s) próprio(s) com cartas já conhecidas e campo adversário mantido; não prevê compras nem respostas ocultas.")
            if (work.limited) append(" Busca reduzida pelo limite de cálculo.")
            if (rolls.isNotEmpty()) append(" Desempate D6: ${rolls.joinToString()}.")
        }
        return BotDecisionResult.Selected(DecisionExplanation(choice.action.id, reason, rolls, choice.value, work.nodes, choice.turns, work.limited))
    }

    internal fun projection(v: BotView): GameState {
        // Only already known own cards are reconstructed for bounded simulation, never a deck order.
        val known = v.botPrivateHand + RulesSupport.knownCards(v.botPublic) + listOfNotNull(v.stadium?.takeIf { it.owner == PlayerId.BOT }?.cardId, v.stadium?.takeIf { it.owner == PlayerId.BOT }?.otherHalf)
        val entries = known.groupingBy(::catalogKey).eachCount().map { (key, quantity) ->
            DeckEntry(catalog.find(known.first { catalogKey(it) == key })!!, quantity.coerceAtMost(60))
        }
        return GameState("bot-projection", v.humanPublic, v.botPublic, v.botPrivateHand, v.turn,
            botDeckEntries = entries, ruleset = v.ruleset, humanHandCountKnown = true,
            itemLocks = v.itemLocks, attackShields = v.attackShields, benchToActiveTurn = v.benchToActiveTurn, prizeGains = v.prizeGains,
            stadium = v.stadium, powerBonus = v.powerBonus, usedAbilities = v.usedAbilities, lastKnockoutTurn = v.lastKnockoutTurn, ironDefense = v.ironDefense,
            lastRocketKnockoutTurn = v.lastRocketKnockoutTurn, effectKnowledge = v.effectKnowledge,attackReductions=v.attackReductions,repeatAttackPokemon=v.repeatAttackPokemon)
    }

    internal fun simulate(engine: SelectedRulesEngine, state: GameState, action: GameAction): GameState? =
        try { (engine.apply(state, action) as? ApplyResult.Applied)?.state }
        catch (_: IllegalArgumentException) { null }
        catch (_: IllegalStateException) { null }

    private fun canExpand(s: GameState): Boolean = s.result == null && s.actingPlayer == PlayerId.BOT && !s.turn.drawPending &&
        !s.betweenTurns && s.prizesDue == 0 && s.pendingEffectDraws == 0 &&
        (s.effects.isEmpty() || s.effects.first().kind in setOf("switch", "gust", "counters", "attach-hand", "attach-discard", "recover", "discard", "return", "candy"))

    private fun explore(engine: SelectedRulesEngine, s: GameState, depth: Int, baseline: Int, request: BotDecisionRequest, work: Work): Int {
        var best = position(s, request.strategy) - baseline
        if (depth == 0 || !canExpand(s)) return best
        val options = engine.legalActions(s, PlayerId.BOT).sortedByDescending {
            immediate(BotViewProjector.project(s), s, it.action, request).first
        }.take(request.budget.beamWidth)
        for (option in options) {
            if (!work.take()) break
            val next = simulate(engine, s, option.action) ?: continue
            best = maxOf(best, explore(engine, next, depth - 1, baseline, request, work))
        }
        return best
    }

    private fun attacks(p: PokemonInPlay): List<AttackDefinition> = catalog.find(p.cardId)!!.attacks + p.tool?.let(catalog::find)?.attacks.orEmpty()
    private fun hp(s: GameState, p: PokemonInPlay) = RulesSupport.effectiveHp(s, p)
    private fun energyGap(energies: List<AttachedEnergy>, cost: List<EnergyType>): Int {
        val remaining = energies.filterNot { RulesSupport.rocketEnergy(it.cardId, catalog) }.mapNotNull({ RulesSupport.energyType(it, catalog) }).toMutableList()
        var flexible = energies.count { RulesSupport.rocketEnergy(it.cardId, catalog) } * 2
        var missing = 0
        for (type in cost.filter { it != EnergyType.COLORLESS }) if (!remaining.remove(type)) {
            if (type in setOf(EnergyType.PSYCHIC, EnergyType.DARKNESS) && flexible > 0) flexible-- else missing++
        }
        return missing + (cost.count { it == EnergyType.COLORLESS } - remaining.size - flexible).coerceAtLeast(0)
    }
    private fun attackState(s: GameState, owner: PlayerId, pokemon: PokemonInPlay): GameState {
        val b = s.board(owner)
        return s.withBoard(owner, if (b.active?.instanceId == pokemon.instanceId) b.copy(active = pokemon)
            else b.swapActiveWithBench(pokemon.instanceId))
            .copy(powerBonus = if (owner == s.turn.actor) s.powerBonus else 0)
    }
    internal fun readyDamage(s: GameState, owner: PlayerId, p: PokemonInPlay, target: PokemonInPlay?): Int {
        if (target == null || SpecialCondition.ASLEEP in p.conditions || SpecialCondition.PARALYZED in p.conditions) return 0
        if (catalog.find(p.cardId)?.ability == "power-saver" && RulesSupport.inPlay(s.board(owner)).count { RulesSupport.rocket(it.cardId, catalog) } < 4) return 0
        val projected = attackState(s, owner, p)
        return RulesSupport.attacks(s, owner, p).filter { a -> RulesSupport.pays(p.energies, RulesSupport.attackCost(s, owner, p, a), catalog) &&
            !RulesSupport.attackBlocked(s, p, a)
        }.maxOfOrNull { a ->
            if (a.effect == "triple") (0..3).sumOf { heads ->
                RulesSupport.attackDamage(projected, owner, a, target, heads * 10) * listOf(1, 3, 3, 1)[heads]
            } / 8 else RulesSupport.attackDamage(projected, owner, a, target)
        } ?: 0
    }

    internal fun position(s: GameState, strategy: BotStrategyConfig): Int {
        s.result?.let { return when (it.winner) { PlayerId.BOT -> 50000; PlayerId.HUMAN -> -50000; null -> -200 } }
        fun claims(owner: PlayerId) = (s.pendingPrizeClaims[owner] ?: 0) + RulesSupport.inPlay(s.otherBoard(owner))
            .filter { it.damage >= hp(s, it) }.sumOf { catalog.find(it.cardId)!!.prizeValue!! }
        val gain = claims(PlayerId.BOT); val loss = claims(PlayerId.HUMAN)
        val own = RulesSupport.inPlay(s.bot); val other = RulesSupport.inPlay(s.human)
        val ownWins = gain >= s.bot.prizesRemaining || other.isEmpty()
        val otherWins = loss >= s.human.prizesRemaining || own.isEmpty()
        if (ownWins && !otherWins) return 40000
        if (otherWins && !ownWins) return -40000
        if (ownWins && otherWins) return -200
        var value = (6 - s.bot.prizesRemaining + gain) * 220 - (6 - s.human.prizesRemaining + loss) * 240
        own.forEach { p ->
            if (p.damage >= hp(s, p)) return@forEach
            val card = catalog.find(p.cardId)!!
            val damage = readyDamage(s, PlayerId.BOT, p, s.human.active)
            value += (hp(s, p) - p.damage).coerceAtLeast(0) / 10 + card.stage.coerceAtLeast(0) * 8 + if (p == s.bot.active) 0 else 8
            value += damage / if (p == s.bot.active) 3 else 5
            if (card.identityName == strategy.primaryAttackerName) value += 15
        }
        other.forEach { value += it.damage.coerceAtMost(hp(s, it)) / 4 }
        val active = s.bot.active
        val enemy = s.human.active
        if (active != null && enemy != null && active.damage < hp(s, active)) {
            val threatState = s.copy(powerBonus = 0, turn = s.turn.copy(actor = PlayerId.HUMAN,
                number = s.turn.number + if (s.turn.actor == PlayerId.BOT) 1 else 0))
            val threat = readyDamage(threatState, PlayerId.HUMAN, enemy, active)
            if (threat >= hp(s, active) - active.damage) value -= (60 + (catalog.find(active.cardId)?.prizeValue ?: 1) * 100) * strategy.riskAversion / 100
        }
        if (strategy.preserveResources) value += s.botPrivateHand.sumOf { resourceValue(it, s, strategy) } / 4
        return value
    }

    internal fun resourceValue(id: CardId, s: GameState, config: BotStrategyConfig): Int {
        val c = catalog.find(id) ?: return 0
        return when {
            c.aceSpec -> 65
            c.identityName == config.primaryAttackerName -> 60
            c.category == CardCategory.POKEMON && RulesSupport.inPlay(s.bot).any { c.evolvesFrom == catalog.find(it.cardId)?.identityName } -> 55
            c.energyType != null -> if (RulesSupport.inPlay(s.bot).any { p -> attacks(p).any { a -> energyGap(p.energies, RulesSupport.attackCost(s, PlayerId.BOT, p, a)) > 0 &&
                energyGap(p.energies + AttachedEnergy("resource", id), RulesSupport.attackCost(s, PlayerId.BOT, p, a)) < energyGap(p.energies, RulesSupport.attackCost(s, PlayerId.BOT, p, a)) } }) 45 else 10
            c.supporter -> if (s.botPrivateHand.size <= 4) 40 else 20
            else -> 20
        }
    }

    internal fun immediate(v: BotView, s: GameState, move: GameAction, request: BotDecisionRequest): Pair<Int, String> {
        val advanced = request.difficulty != Difficulty.APPRENTICE
        val own = RulesSupport.inPlay(s.bot)
        val active = s.bot.active
        val strategy = request.strategy
        return when (move) {
            is GameAction.Attack -> {
                val attack = active?.let { RulesSupport.attacks(s, PlayerId.BOT, it) }?.firstOrNull { it.id == move.attackId }
                if (attack == null) 0 to "Escolher um ataque permitido pelo motor." else {
                    val target = if (move.targetId == null) s.human.active else RulesSupport.inPlay(s.human).firstOrNull { it.instanceId == move.targetId }
                    val bonus = if (move.programChoice) attack.program?.instructions?.firstOrNull { it.opcode == EffectOpcode.RETURN_ENERGY_BONUS }?.amount ?: 0 else 0
                    val damage = target?.let { targetPokemon -> when (attack.effect) {
                        "powerful-hand" -> if (RulesSupport.protectedFromCounters(s, PlayerId.HUMAN, targetPokemon, attack = true)) 0 else s.botPrivateHand.size * 20
                        "steel-cutter" -> RulesSupport.attackDamage(s, PlayerId.BOT, attack, targetPokemon,
                            minOf(2, s.botPrivateHand.count { id -> catalog.find(id)?.let { c -> c.copyLimit == 60 && c.energyType == EnergyType.METAL } == true }) * 40)
                        "erasure-ball" -> RulesSupport.attackDamage(s, PlayerId.BOT, attack, targetPokemon,
                            attack.damage + minOf(2, s.bot.bench.sumOf { it.energies.size }) * 60)
                        "triple" -> (0..3).sumOf { heads -> RulesSupport.attackDamage(s, PlayerId.BOT, attack, targetPokemon, heads * 10) * listOf(1, 3, 3, 1)[heads] } / 8
                        else -> RulesSupport.attackDamage(s, PlayerId.BOT, attack, targetPokemon, attack.damage + bonus)
                    } } ?: 0
                    val remainingHp = target?.let { hp(s, it) - it.damage } ?: 0
                    val ko = attack.effect != "triple" && target != null && damage >= remainingHp
                    val prizes = target?.let { catalog.find(it.cardId)?.prizeValue } ?: 0
                    val risk = active.damage + attack.recoil + (attack.program?.instructions?.filter { it.opcode == EffectOpcode.SELF_DAMAGE }?.sumOf { it.amount } ?: 0) >= hp(s, active)
                    val returnCost = if (move.programChoice) active.energies.size * 18 else 0
                    val counterOpportunity = if (advanced && attack.effect == "phantom") s.human.bench.filter {
                        !RulesSupport.protectedFromCounters(s, PlayerId.HUMAN, it, attack = true) && hp(s, it) - it.damage <= 60
                    }.maxOfOrNull { 90 + (catalog.find(it.cardId)?.prizeValue ?: 1) * 30 } ?: 0 else 0
                    val value = 65 + (if (advanced) minOf(damage, remainingHp.coerceAtLeast(0)) / 5 else damage / 10) +
                        (if (advanced && ko) 220 + prizes * 40 + if (prizes >= s.bot.prizesRemaining) 10000 else 0 else 0) +
                        counterOpportunity - (if (advanced && risk) 140 else 0) - (if (advanced) returnCost else 0)
                    value to when {
                        attack.effect == "triple" -> "As moedas permanecem físicas; não assumo um resultado favorável."
                        ko && advanced -> "O ataque disponível nocauteia o alvo conhecido e disputa $prizes Prêmio(s)."
                        risk -> "Avaliei o dano e o risco de nocaute no próprio atacante."
                        else -> "Atacar com o custo permitido e aproveitar o dano disponível."
                    }
                }
            }
            is GameAction.AttachEnergy -> {
                val target = own.first { it.instanceId == move.pokemonId }
                val id = s.botPrivateHand.getOrNull(move.handInstanceId.toIntOrNull() ?: -1)
                val added = if (id == null) target.energies else target.energies + AttachedEnergy("candidate-energy", id)
                val improvements = attacks(target).map { a ->
                    val cost = RulesSupport.attackCost(s, PlayerId.BOT, target, a)
                    energyGap(target.energies, cost) - energyGap(added, cost)
                }.maxOrNull() ?: 0
                val ready = attacks(target).any { a -> !RulesSupport.pays(target.energies, RulesSupport.attackCost(s, PlayerId.BOT, target, a), catalog) && RulesSupport.pays(added, RulesSupport.attackCost(s, PlayerId.BOT, target, a), catalog) }
                val damageGain = readyDamage(s, PlayerId.BOT, target.copy(energies = added), s.human.active) - readyDamage(s, PlayerId.BOT, target, s.human.active)
                (if (improvements == 0) 5 else if (target == active) 105 else if (advanced) 85 else 35) +
                    (if (advanced && ready) 50 else 0) + (if (damageGain > 0) 30 + damageGain / 4 else 0) +
                    (if (catalog.find(target.cardId)?.identityName == strategy.primaryAttackerName) 15 else 0) to
                    if (ready) "A Energia do tipo correto libera um ataque; preservo a ligação manual para onde ela faz diferença." else "Preparar ${if (target == active) "o Ativo" else "um atacante reserva"} sem desperdiçar Energias incompatíveis."
            }
            is GameAction.PlayBasic -> (if (own.any { catalog.find(it.cardId)?.ability == "power-saver" } && own.count { RulesSupport.rocket(it.cardId, catalog) } < 4) 125 else if (s.bot.bench.isEmpty()) 115 else if (s.bot.bench.size >= 3 && advanced) 25 else 70) to "Desenvolver o Banco e evitar ficar sem Pokémon de reserva; Mewtwo precisa de quatro Pokémon da Equipe Rocket em jogo."
            is GameAction.Evolve -> 100 to "Evoluir um Pokémon elegível, preparando o atacante e seus PV."
            is GameAction.Promote -> 100 to "Escolher novo Ativo considerando ataques preparados e risco público."
            is GameAction.Retreat -> {
                val reserve = own.first { it.instanceId == move.pokemonId }
                val newDamage = readyDamage(s, PlayerId.BOT, reserve, s.human.active)
                val current = active?.let { readyDamage(s, PlayerId.BOT, it, s.human.active) } ?: 0
                val repeated = request.history.takeLast(6).any { it.turn == s.turn.number && it.kind == "retreat" }
                ((if (advanced && newDamage > current) 100 else 10) - move.energyIds.size * 15 - if (repeated) 25 else 0) to "Comparar o atacante reserva com o Ativo e descontar as Energias pagas no recuo."
            }
            is GameAction.PlayTrainer -> {
                val c = catalog.find(move.cardId)!!
                val canAttack = active != null && s.turn.number > 1 && SpecialCondition.ASLEEP !in active.conditions && SpecialCondition.PARALYZED !in active.conditions &&
                    (readyDamage(s, PlayerId.BOT, active, s.human.active) > 0 || !s.turn.energyAttached && s.botPrivateHand.any { id ->
                        catalog.find(id)?.energyType != null && readyDamage(s, PlayerId.BOT, active.copy(energies = active.energies + AttachedEnergy("possible-energy", id)), s.human.active) > 0
                    })
                val recentSwitch = request.history.takeLast(8).any { it.turn == s.turn.number && it.kind == "trainer" && it.cardId?.let(catalog::find)?.let { card -> card.effect in setOf("switch", "surfer") || card.trainerEffect == TrainerEffect.SWITCH } == true }
                val score = when {
                    c.trainerEffect == TrainerEffect.DRAW_3 -> when (minOf(3, s.bot.knownDeckCount ?: 0)) { 3 -> 110; 2 -> 75; else -> 30 }
                    c.effect in setOf("lillie", "iris", "iono", "stamp", "rocket-ariana", "rocket-archer") -> if (s.botPrivateHand.size <= 4) 110 else 35
                    c.effect == "rocket-proton" -> if (own.count { RulesSupport.rocket(it.cardId, catalog) } < 4) 120 else 60
                    c.effect in setOf("rocket-transceiver", "rocket-petrel") -> if (!s.turn.supporterPlayed) 90 else 50
                    c.effect == "rocket-factory" -> if (s.turn.rocketSupporterPlayed) 100 else 40
                    c.effect == "energy-switch" -> RocketEffects(catalog).energyMoves(s, PlayerId.BOT).maxOfOrNull { (from, e, to) -> energyMoveValue(s, from, e, to) }?.let { if (it > 0) 80 + it else -40 } ?: -40
                    c.effect == "scramble-switch" -> if (own.any { it != active && readyDamage(s, PlayerId.BOT, it, s.human.active) > (active?.let { a -> readyDamage(s, PlayerId.BOT, a, s.human.active) } ?: 0) }) 90 else -30
                    c.trainerEffect == TrainerEffect.HEAL_30 -> 65
                    c.effect in setOf("gong", "ultra", "arven", "poffin", "vessel", "box", "candy") -> 85
                    c.effect == "power" -> if (canAttack && active?.let { catalog.find(it.cardId)?.type } == EnergyType.FIGHTING) 95 else -40
                    c.effect in setOf("gust", "catcher") -> 50
                    c.effect == "turo" && s.bot.bench.isEmpty() -> -500
                    c.effect == "turo" && own.none { it.damage >= 30 } -> -30
                    c.effect == "gravity" -> 25
                    c.trainerEffect == TrainerEffect.SWITCH || c.effect in setOf("switch", "surfer") -> if (active?.conditions?.isNotEmpty() == true) 115 else if (c.effect == "surfer" && s.botPrivateHand.size <= 4) 80 else -15 - if (recentSwitch) 20 else 0
                    else -> 55
                }
                (score - if (advanced && strategy.preserveResources && c.aceSpec) 15 else 0) to "Avaliar o benefício do Treinador, sua oportunidade e os recursos consumidos; buscas e compras respeitam as informações permitidas pelo efeito."
            }
            is GameAction.UseAbility -> {
                val pokemon = own.firstOrNull { it.instanceId == move.pokemonId }
                if (move.pokemonId.startsWith("four-excited:")) {
                    120 to "Usar Mergulho Animado de Talonflame ex diretamente da mão para desenvolver o Banco com uma Megaevolução Incolor em jogo."
                } else if (pokemon == null) {
                    -500 to "Esta Habilidade não corresponde a um Pokémon visível na mesa; não estimar uma jogada inexistente."
                } else {
                    val aloneReturning = catalog.find(pokemon.cardId)?.ability == "run-away-draw" && own.size == 1
                    (if (aloneReturning) -50000 else 95) to if (aloneReturning)
                        "Evitar embaralhar o último Pokémon e perder a partida por ficar sem campo."
                        else "Usar uma habilidade legal para desenvolver recursos; a resolução respeita os requisitos implementados da carta."
                }
            }
            GameAction.UseStadium -> when (s.stadium?.let { catalog.find(it.cardId)?.effect }) {
                "lumiose" -> (if (own.size < 3 && active?.let { readyDamage(s,PlayerId.BOT,it,s.human.active) } == 0) 80 else -40) to "Buscar um Básico somente se compensar encerrar o turno."
                "prism-tower" -> (if (s.botPrivateHand.size > 5) 15 else -20) to "Avaliar o custo de descartar duas cartas para comprar uma."
                else -> 110 to "Aproveitar a Fábrica após o Apoiador da Equipe Rocket; comprar duas cartas sem gastar outro Apoiador."
            }
            is GameAction.ResolveEffect -> when {
                move.option == "discard-fossil" -> (if (own.size == 1) -10000 else -50) to "Preservar o Fóssil para evoluir e evitar perder o último Pokémon."
                v.effectKind == "nov-naveen" && move.option == "finish" -> 200 to "Encerrar os descartes opcionais e comprar até cinco sem desperdiçar mais cartas."
                v.effectKind == "training-adrena-source" -> (own.firstOrNull { it.instanceId == move.targetId }?.damage ?: 0) to "Retirar marcadores de um Pokémon ferido."
                v.effectKind == "training-adrena-target" && move.option != "finish" -> {
                    val target = RulesSupport.inPlay(s.human).first { it.instanceId == move.targetId }
                    val amount = (move.option.toIntOrNull() ?: 0) * 10
                    val protected = RulesSupport.protectedFromCounters(s, PlayerId.HUMAN, target, attack = false)
                    (amount + if (protected) 0 else amount * 2 + if (amount >= hp(s,target)-target.damage) 300 + (catalog.find(target.cardId)?.prizeValue ?: 1) * 80 else 0) to
                        "Comparar cura, proteções e nocaute ao mover os marcadores permitidos."
                }
                v.effectKind == "training-janine" && move.option != "finish" -> {
                    val target = own.first { it.instanceId == move.targetId }
                    val added = target.energies + AttachedEnergy("janine-candidate", move.cardId!!)
                    val improvement = attacks(target).maxOfOrNull { a -> energyGap(target.energies,RulesSupport.attackCost(s,PlayerId.BOT,target,a)) - energyGap(added,RulesSupport.attackCost(s,PlayerId.BOT,target,a)) } ?: 0
                    (if (improvement > 0) 100 + improvement * 30 else 10) to "Ligar Energia onde ela aproxima um ataque, sem repetir o alvo da Janine."
                }
                v.effectKind == "training-eri" && move.cardId != null -> (40 + resourceValue(move.cardId, s, strategy)) to "Descartar um Item efetivamente revelado, preservando as outras cartas da mão adversária."
                v.effectKind == "rocket-erasure" -> {
                    val target = s.human.active!!
                    val attack = active?.let { RulesSupport.attacks(s, PlayerId.BOT, it) }?.firstOrNull { it.id == v.effectSourceId }
                    val alreadyEnough = attack != null && RulesSupport.attackDamage(s, PlayerId.BOT, attack, target, attack.damage + v.effectAmount * 60) >= hp(s, target) - target.damage
                    (if (move.option == "finish") 0 else if (advanced && alreadyEnough) -50 else 90 - (own.flatMap { it.energies }.firstOrNull { it.instanceId == move.targetId }?.let { if (RulesSupport.rocketEnergy(it.cardId, catalog)) 20 else 0 } ?: 0)) to
                        "Comparar o dano já garantido com os PV restantes; cada carta de Energia descartada do Banco acrescenta 60."
                }
                v.effectKind == "rocket-return" -> (if (move.option == "finish") 0 else if (s.bot.bench.isEmpty()) -1000 else if ((active?.damage ?: 0) >= 60) 80 else -20) to "Preservar Crobat ferido retornando sua evolução à mão; evitar perder por retirar o último Pokémon."
                v.effectKind == "rocket-transfer" -> {
                    val from = own.firstOrNull { it.instanceId == v.effectSourceId }
                    val energy = from?.energies?.firstOrNull { it.instanceId == move.targetId }
                    (if (move.option == "finish") 0 else if (from != null && energy != null && active != null && RulesSupport.canAttach(energy.cardId, active, catalog)) 25 + energyMoveValue(s, from, energy, active) else -100) to "Mover Energias do antigo Ativo somente para o novo Ativo, respeitando a restrição da Energia Especial."
                }
                v.effectKind == "rocket-energy-switch" -> {
                    val from = own.first { p -> p.energies.any { it.instanceId == move.option } }
                    val energy = from.energies.first { it.instanceId == move.option }
                    val to = own.first { it.instanceId == move.targetId }
                    energyMoveValue(s, from, energy, to) to "Mover apenas Energia básica e comparar a preparação dos dois atacantes."
                }
                move.option == "finish" -> 0 to "Concluir um efeito opcional sem gastar recursos desnecessários."
                v.effectKind == "rocket-bite" -> {
                    val target = RulesSupport.inPlay(s.human).first { it.instanceId == move.targetId }
                    val left = hp(s, target) - target.damage
                    (if (left <= 20) 300 + (catalog.find(target.cardId)?.prizeValue ?: 1) * 80 else 150 - left / 10) to "Distribuir dois contadores por alvo distinto, priorizando nocautes e Prêmios."
                }
                v.effectKind == "dialga-discard" -> (100 - (move.cardId?.let { resourceValue(it, s, strategy) } ?: 0)) to "Usar somente descartes elegíveis e preservar os recursos mais valiosos; compras ou dano dependem das cartas descartadas."
                v.effectKind == "dialga-memory" -> (s.human.active?.let(::attacks)?.firstOrNull { it.id == move.targetId }?.damage ?: 0) to "Bloquear o ataque adversário mais forte entre as escolhas permitidas."
                v.effectKind == "dialga-discard-energy" -> 90 to "Remover uma Energia conhecida do Ativo adversário para dificultar seu próximo ataque."
                v.effectKind == "discard" -> (100 - (move.cardId?.let { resourceValue(it, s, strategy) } ?: 0)) to "Pagar o custo com a carta de menor valor para o plano conhecido, preservando atacante e recursos importantes."
                v.effectKind == "counters" -> {
                    val target = s.human.bench.first { it.instanceId == move.targetId }
                    val left = hp(s, target) - target.damage
                    (if (RulesSupport.protectedFromCounters(s, PlayerId.HUMAN, target, attack = true)) -1000 else if (left <= 10) 300 + (catalog.find(target.cardId)?.prizeValue ?: 1) * 80 else 150 - left / 10) to "Concentrar contadores em alvos próximos do nocaute, respeitar proteções e considerar os Prêmios conhecidos."
                }
                v.effectKind == "gust" -> {
                    val target = s.human.bench.first { it.instanceId == move.targetId }
                    val switched = s.copy(human = s.human.swapActiveWithBench(target.instanceId))
                    val damage = active?.let { readyDamage(switched, PlayerId.BOT, it, target) } ?: 0
                    (if (damage >= hp(s, target) - target.damage) 300 + (catalog.find(target.cardId)?.prizeValue ?: 1) * 80 else 40 + damage - (hp(s, target) - target.damage)) to "Trazer um alvo que o atacante preparado pode nocautear, em vez de escolher apenas pelos PV."
                }
                v.effectKind in setOf("switch", "rocket-scramble", "rocket-giovanni") -> {
                    val target = own.first { it.instanceId == move.targetId }
                    readyDamage(s, PlayerId.BOT, target, s.human.active) to "Promover um atacante preparado e remover as condições do antigo Ativo."
                }
                else -> (50 + (move.cardId?.let { resourceValue(it, s, strategy) } ?: 0)) to "Escolher somente entre os alvos e cartas legais já informados; priorizar recursos do plano do deck."
            }
            GameAction.EndTurn -> -10 to "Encerrar se não houver desenvolvimento ou ataque mais vantajoso."
            else -> 0 to "Escolher uma ação permitida e aguardar os dados indispensáveis."
        }
    }

    private fun energyMoveValue(s: GameState, from: PokemonInPlay, energy: AttachedEnergy, to: PokemonInPlay): Int {
        if (!RulesSupport.canAttach(energy.cardId, to, catalog)) return -100
        val before = readyDamage(s, PlayerId.BOT, to, s.human.active) + readyDamage(s, PlayerId.BOT, from, s.human.active)
        val afterTo = to.copy(energies = to.energies + energy)
        val afterFrom = from.copy(energies = from.energies - energy)
        val after = readyDamage(s, PlayerId.BOT, afterTo, s.human.active) + readyDamage(s, PlayerId.BOT, afterFrom, s.human.active)
        val gaps = attacks(to).maxOfOrNull { a -> energyGap(to.energies, a.cost) - energyGap(afterTo.energies, a.cost) } ?: 0
        return (after - before) / 2 + gaps * 15 + if (to == s.bot.active && after > before) 20 else 0
    }

    /** Conditional readiness, not an invented opponent turn or a sampled hidden draw. */
    private fun forecast(s: GameState, horizon: Int, strategy: BotStrategyConfig, work: Work): Pair<Int, Int> {
        if (s.result != null || s.effects.isNotEmpty() || s.pendingEffectDraws > 0 || s.betweenTurns && s.checkupPending) return 0 to 0
        val energyCards = s.botPrivateHand.filter { catalog.find(it)?.energyType != null }
            .groupBy(::catalogKey).values.flatMap { it.take(horizon) }.take(10)
        val evolutions = s.botPrivateHand.filter { catalog.find(it)?.evolvesFrom != null }.distinctBy(::catalogKey)
        var totalBest = 0
        var exploredTurns = 0
        for (turn in 1..horizon) {
            var best = 0
            val nextOwnTurn = s.turn.number + if (s.turn.actor == PlayerId.BOT) 2 else 1
            val future = s.copy(turn = TurnState(nextOwnTurn + 2 * (turn - 1), PlayerId.BOT, s.turn.startingPlayer, drawPending = false), powerBonus = 0)
            for (p in RulesSupport.inPlay(s.bot)) {
                val forms = mutableListOf(p)
                repeat(turn) {
                    forms.toList().forEach { form -> evolutions.filter { id -> catalog.find(id)?.evolvesFrom == catalog.find(form.cardId)?.identityName && id !in form.evolutionStack }.forEach { id ->
                        val next = form.copy(cardId = id, evolutionStack = form.evolutionStack + form.cardId, conditions = emptySet(), blockedAttack = null, blockedAttackTurn = null)
                        if (next.cardId !in forms.map { it.cardId }) forms += next
                    } }
                }
                for (form in forms) {
                    fun evaluate(energy: List<CardId>) {
                        if (energy.any { !RulesSupport.canAttach(it, form, catalog) }) return
                        if (!work.take()) return
                        val candidate = form.copy(energies = form.energies + energy.mapIndexed { index, id -> AttachedEnergy("future-$index", id) })
                        val value = readyDamage(future, PlayerId.BOT, candidate, future.human.active) / 8 +
                            if (catalog.find(candidate.cardId)?.identityName == strategy.primaryAttackerName) 5 else 0
                        best = maxOf(best, value)
                    }
                    evaluate(emptyList())
                    energyCards.forEachIndexed { index, first ->
                        if (work.limited) return@forEachIndexed
                        evaluate(listOf(first))
                        if (turn == 2) energyCards.drop(index + 1).forEach { second -> if (!work.limited) evaluate(listOf(first, second)) }
                    }
                    if (work.limited) break
                }
                if (work.limited) break
            }
            if (work.limited) break
            totalBest += best / turn
            exploredTurns = turn
        }
        return totalBest to exploredTurns
    }
}
