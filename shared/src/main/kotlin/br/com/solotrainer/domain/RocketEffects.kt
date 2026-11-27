package br.com.solotrainer.domain

/** Reviewed continuations. Card text is displayed, never executed as code or guessed. */
class RocketEffects(private val catalog: CardLookup = LiveCardLookup) {
    fun handles(step: EffectStep) = step.kind.startsWith("rocket-")
    private fun field(s: GameState, p: PlayerId, change: (PokemonInPlay) -> PokemonInPlay): GameState {
        val b = s.board(p)
        return s.withBoard(p, b.copy(active = b.active?.let(change), bench = b.bench.map(change)))
    }
    fun energyMoves(s: GameState, p: PlayerId): List<Triple<PokemonInPlay, AttachedEnergy, PokemonInPlay>> =
        RulesSupport.inPlay(s.board(p)).flatMap { from -> from.energies.filter {
            catalog.find(it.cardId)?.copyLimit == 60
        }.flatMap { e -> RulesSupport.inPlay(s.board(p)).filter { it.instanceId != from.instanceId }.map { Triple(from, e, it) } } }

    fun choices(s: GameState): List<LegalAction> {
        val step = s.effects.first(); val p = step.player; val b = s.board(p)
        val result = mutableListOf<LegalAction>()
        fun add(text: String, target: String? = null, option: String = "pick") {
            result += LegalAction("${step.kind}:$option:$target", GameAction.ResolveEffect(targetId = target, option = option), text)
        }
        when (step.kind) {
            "rocket-erasure" -> b.bench.forEach { pokemon -> pokemon.energies.forEach { e ->
                add("Descarte ${catalog.label(e.cardId)} de ${catalog.label(pokemon.cardId)} do Banco: +60 de dano por carta descartada.", e.instanceId)
            } }
            "rocket-bite" -> RulesSupport.inPlay(s.otherBoard(p)).filter { it.instanceId !in step.targets }.forEach {
                add("Coloque 2 contadores de dano em ${catalog.label(it.cardId)} (${it.instanceId}). Alvos distintos; não aplica Fraqueza ou Resistência.", it.instanceId)
            }
            "rocket-return" -> RulesSupport.inPlay(b).firstOrNull { it.instanceId == step.sourceId }?.let {
                add("Retorne ${catalog.label(it.cardId)} e sua pilha de evolução para a mão; descarte todas as cartas ligadas.", it.instanceId)
            }
            "rocket-giovanni", "rocket-scramble" -> b.bench.filter { step.kind != "rocket-giovanni" || RulesSupport.rocket(it.cardId, catalog) }.forEach {
                add("Troque o Ativo por ${catalog.label(it.cardId)} (${it.instanceId}).", it.instanceId)
            }
            "rocket-transfer" -> b.bench.firstOrNull { it.instanceId == step.sourceId }?.energies?.forEach {
                add("Mova ${catalog.label(it.cardId)} do antigo Ativo para o novo Ativo. Uma Energia da Equipe Rocket em Pokémon incompatível será descartada.", it.instanceId)
            }
            "rocket-energy-switch" -> energyMoves(s, p).forEach { (from, e, to) ->
                add("Mova ${catalog.label(e.cardId)} de ${catalog.label(from.cardId)} para ${catalog.label(to.cardId)} (${to.instanceId}).", to.instanceId, e.instanceId)
            }
        }
        if (step.optional) add("Concluir este efeito opcional${if (step.kind == "rocket-erasure") "; aplicar dano com ${step.amount} descarte(s)" else ""}.", option = "finish")
        return result
    }

    fun resolve(s: GameState, a: GameAction.ResolveEffect): GameState {
        require(choices(s).any { it.action == a }) { "Escolha não permitida para o efeito da Equipe Rocket." }
        val step = s.effects.first(); val p = step.player; val rest = s.effects.drop(1)
        fun done(next: GameState = s) = next.copy(effects = rest)
        when (step.kind) {
            "rocket-erasure" -> {
                var next = s
                val count = step.amount + if (a.option == "finish") 0 else 1
                if (a.option != "finish") {
                    val from = s.board(p).bench.first { it.energies.any { e -> e.instanceId == a.targetId } }
                    val energy = from.energies.first { it.instanceId == a.targetId }
                    next = field(s, p) { if (it.instanceId == from.instanceId) it.copy(energies = it.energies - energy) else it }
                    next = next.withBoard(p, next.board(p).copy(discard = next.board(p).discard + energy.cardId))
                    if (step.count > 1) return next.copy(effects = listOf(step.copy(count = step.count - 1, amount = count)) + rest)
                }
                val attack = RulesSupport.attacks(next, p, next.board(p).active!!).first { it.id == step.sourceId }
                val target = next.otherBoard(p).active!!
                val damage = RulesSupport.attackDamage(next, p, attack, target, attack.damage + count * 60)
                return done(field(next, p.opponent()) { if (it.instanceId == target.instanceId) it.copy(damage = it.damage + damage) else it })
            }
            "rocket-bite" -> {
                if (a.option == "finish") return done()
                val next = field(s, p.opponent()) { if (it.instanceId == a.targetId && !RulesSupport.protectedFromCounters(s, p.opponent(), it, attack = false)) it.copy(damage = it.damage + 20) else it }
                // Choosing the ability is optional; after choosing, distribute on distinct available Pokémon.
                return if (step.count > 1) next.copy(effects = listOf(step.copy(count = step.count - 1,
                    targets = step.targets + a.targetId!!, optional = false)) + rest) else done(next)
            }
            "rocket-return" -> {
                if (a.option == "finish") return done()
                val b = s.board(p); val target = RulesSupport.inPlay(b).first { it.instanceId == step.sourceId }
                var next = s.withBoard(p, b.copy(active = b.active?.takeUnless { it.instanceId == target.instanceId }, bench = b.bench - target,
                    discard = b.discard + target.energies.map { it.cardId } + listOfNotNull(target.tool)))
                next = if (p == PlayerId.BOT) next.copy(botPrivateHand = next.botPrivateHand + target.evolutionStack + target.cardId)
                    else next.withBoard(p, next.board(p).copy(handCount = next.board(p).handCount + target.evolutionStack.size + 1))
                return done(next)
            }
            "rocket-giovanni", "rocket-scramble" -> {
                val old = s.board(p).active!!; val b = s.board(p); val target = b.bench.first { it.instanceId == a.targetId }
                val next = s.withBoard(p, b.swapActiveWithBench(target.instanceId, old.copy(conditions = emptySet(),
                    paralyzedOnTurn = null, blockedAttack = null, blockedAttackTurn = null, retreatBlockedTurn = null, basicProtectionTurn = null)))
                return next.copy(effects = listOf(if (step.kind == "rocket-giovanni") EffectStep("gust", p)
                    else EffectStep("rocket-transfer", p, optional = true, sourceId = old.instanceId)) + rest)
            }
            "rocket-transfer", "rocket-energy-switch" -> {
                if (a.option == "finish") return done()
                val b = s.board(p)
                val energyId = if (step.kind == "rocket-transfer") a.targetId else a.option
                val from = RulesSupport.inPlay(b).first { it.energies.any { e -> e.instanceId == energyId } }
                val energy = from.energies.first { it.instanceId == energyId }
                val to = if (step.kind == "rocket-transfer") b.active!! else RulesSupport.inPlay(b).first { it.instanceId == a.targetId }
                var next = field(s, p) { when (it.instanceId) {
                    from.instanceId -> it.copy(energies = it.energies - energy)
                    to.instanceId -> it.copy(energies = if (RulesSupport.canAttach(energy.cardId, to, catalog)) it.energies + energy else it.energies)
                    else -> it
                } }
                if (!RulesSupport.canAttach(energy.cardId, to, catalog)) next = next.withBoard(p, next.board(p).copy(discard = next.board(p).discard + energy.cardId))
                return if (step.kind == "rocket-transfer") next else done(next)
            }
        }
        error("Efeito não implementado: ${step.kind}")
    }
}
