package br.com.solotrainer.domain

/** Explicit continuations reviewed against the public references in artifacts/references/training-decks. */
class TrainingDeckEffects(private val catalog: CardLookup) {
    fun handles(step: EffectStep) = step.kind.startsWith("training-")
    private fun field(s: GameState, p: PlayerId, transform: (PokemonInPlay) -> PokemonInPlay): GameState {
        val b = s.board(p)
        return s.withBoard(p, b.copy(active = b.active?.let(transform), bench = b.bench.map(transform)))
    }
    fun choices(s: GameState): List<LegalAction> {
        val step = s.effects.first(); val p = step.player; val b = s.board(p)
        val result = mutableListOf<LegalAction>()
        fun add(text: String, target: String? = null, option: String = "pick", card: CardId? = null) {
            result += LegalAction("${step.kind}:$option:$target:${card?.let(::catalogKey)}", GameAction.ResolveEffect(card, target, option), text)
        }
        when (step.kind) {
            "training-evolve-draw" -> add("Usar a habilidade ao evoluir: compre até ${step.count} cartas.")
            "training-last-ditch" -> add("Usar Captura de Última Hora: procure um Apoiador e embaralhe.")
            "training-wally" -> RulesSupport.inPlay(b).filter { it.damage > 0 && catalog.find(it.cardId)?.identityName?.startsWith("Mega ") == true }.forEach {
                add("Cure todo o dano de ${catalog.label(it.cardId)} e devolva suas Energias à mão.", it.instanceId)
            }
            "training-chains" -> b.bench.filter { catalog.find(it.cardId)?.type == EnergyType.DARKNESS && catalog.find(it.cardId)?.identityName != "Pecharunt ex" }.forEach {
                add("Promova ${catalog.label(it.cardId)} e deixe o novo Ativo Envenenado.", it.instanceId)
            }
            "training-adrena-source" -> RulesSupport.inPlay(b).filter { it.damage >= 10 }.forEach {
                add("Mover até três marcadores de ${catalog.label(it.cardId)}.", it.instanceId)
            }
            "training-adrena-target" -> RulesSupport.inPlay(b).firstOrNull { it.instanceId == step.sourceId }?.let { from ->
                RulesSupport.inPlay(s.otherBoard(p)).forEach { target ->
                    (1..minOf(3, from.damage / 10)).forEach { count ->
                        add("Mova $count marcador(es) para ${catalog.label(target.cardId)}. Proteções aplicáveis podem impedir a colocação.", target.instanceId, count.toString())
                    }
                }
            }
            "training-janine" -> {
                val energies = if (p == PlayerId.BOT && s.virtualBot != null) s.virtualBot.deck else
                    CardCatalog.cardsFor(s, p).filter { RulesSupport.remaining(s, p, it.id) > 0 }.map { it.id }
                energies.distinctBy(::catalogKey).filter { catalog.find(it)?.let { c -> c.copyLimit == 60 && c.energyType == EnergyType.DARKNESS } == true }.forEach { id ->
                    RulesSupport.inPlay(b).filter { catalog.find(it.cardId)?.type == EnergyType.DARKNESS && it.instanceId !in step.targets }.forEach {
                        add("Procure uma Energia básica Escuridão e ligue a ${catalog.label(it.cardId)}; se for o Ativo, ele ficará Envenenado.", it.instanceId, card = id)
                    }
                }
            }
            "training-eri", "training-thieving" -> {
                val ids = if (p.opponent() == PlayerId.BOT) s.botPrivateHand else step.chosen
                ids.distinctBy(::catalogKey).filter { step.kind != "training-eri" || catalog.find(it)?.let { c -> c.category == CardCategory.TRAINER && (c.trainerKind ?: if (c.supporter) "Supporter" else "Item") == "Item" } == true }.forEach {
                    add(if (step.kind == "training-eri") "Descarte ${catalog.label(it)} da mão revelada." else "Coloque ${catalog.label(it)} da mão revelada no fundo do baralho.", card = it)
                }
            }
        }
        if (step.optional || step.kind in setOf("training-evolve-draw", "training-last-ditch", "training-adrena-source", "training-adrena-target", "training-janine", "training-eri"))
            add("Concluir sem utilizar mais este efeito opcional.", option = "finish")
        return result
    }
    fun resolve(s: GameState, a: GameAction.ResolveEffect, core: DeckEffects): GameState {
        require(choices(s).any { it.action == a }) { "Escolha não permitida para este efeito." }
        val step = s.effects.first(); val p = step.player; val rest = s.effects.drop(1)
        fun done(next: GameState = s) = next.copy(effects = rest)
        if (a.option == "finish") {
            if (step.kind == "training-janine" && p == PlayerId.BOT && s.virtualBot != null)
                return done(s.copy(virtualBot = VirtualBot.shuffled(s.virtualBot, s.virtualBot.deck)))
            return done()
        }
        return when (step.kind) {
            "training-evolve-draw" -> s.copy(effects = listOf(EffectStep("draw", p, step.count)) + rest)
            "training-last-ditch" -> s.copy(usedAbilities = s.usedAbilities + "last-ditch", effects = listOf(EffectStep("search", p, filter = "Supporter", optional = true)) + rest)
            "training-wally" -> {
                val target = RulesSupport.inPlay(s.board(p)).first { it.instanceId == a.targetId }
                val next = field(s, p) { if (it.instanceId == target.instanceId) it.copy(damage = 0, energies = emptyList()) else it }
                val cards = target.energies.map { it.cardId }
                done(if (p == PlayerId.BOT) next.copy(botPrivateHand = next.botPrivateHand + cards)
                    else next.withBoard(p, next.human.copy(handCount = next.human.handCount + cards.size)))
            }
            "training-chains" -> done(field(core.switch(s, p, a.targetId!!), p) { if (it.instanceId == a.targetId) it.copy(conditions = it.conditions + SpecialCondition.POISONED) else it })
            "training-adrena-source" -> s.copy(effects = listOf(step.copy(kind = "training-adrena-target", sourceId = a.targetId)) + rest)
            "training-adrena-target" -> {
                val count = a.option.toInt() * 10
                val target = RulesSupport.inPlay(s.otherBoard(p)).first { it.instanceId == a.targetId }
                val from = field(s, p) { if (it.instanceId == step.sourceId) it.copy(damage = it.damage - count) else it }
                // A prevented destination does not prevent removal from the source.
                done(if (RulesSupport.protectedFromCounters(s, p.opponent(), target, attack = false)) from else
                    field(from, p.opponent()) { if (it.instanceId == target.instanceId) it.copy(damage = it.damage + count) else it })
            }
            "training-janine" -> {
                val id = a.cardId!!; val b = s.board(p)
                var next = field(s.withBoard(p, b.copy(knownDeckCount = b.knownDeckCount!! - 1)), p) {
                    if (it.instanceId == a.targetId) it.copy(energies = it.energies + AttachedEnergy("janine-${s.turn.number}-${it.instanceId}", id),
                        conditions = if (it == b.active) it.conditions + SpecialCondition.POISONED else it.conditions) else it
                }
                if (p == PlayerId.BOT && next.virtualBot != null) next = next.copy(virtualBot = next.virtualBot.copy(deck = VirtualBot.remove(next.virtualBot.deck, id)))
                if (step.count > 1) next.copy(effects = listOf(step.copy(count = step.count - 1, targets = step.targets + a.targetId!!)) + rest)
                else {
                    if (p == PlayerId.BOT && next.virtualBot != null) next = next.copy(virtualBot = VirtualBot.shuffled(next.virtualBot, next.virtualBot.deck))
                    done(next)
                }
            }
            "training-eri", "training-thieving" -> {
                val opponent = p.opponent(); val id = a.cardId!!; val b = s.board(opponent)
                var next = if (opponent == PlayerId.BOT) s.copy(botPrivateHand = VirtualBot.remove(s.botPrivateHand, id))
                    else s.withBoard(opponent, b.copy(handCount = b.handCount - 1))
                if (step.kind == "training-eri") next = next.withBoard(opponent, next.board(opponent).copy(discard = b.discard + id))
                else {
                    next = next.withBoard(opponent, next.board(opponent).copy(knownDeckCount = b.knownDeckCount!! + 1))
                    if (opponent == PlayerId.BOT && next.virtualBot != null) next = next.copy(virtualBot = next.virtualBot.copy(deck = next.virtualBot.deck + id))
                }
                if (step.kind == "training-eri" && step.count > 1) next.copy(effects = listOf(step.copy(count = step.count - 1, chosen = VirtualBot.remove(step.chosen, id))) + rest)
                else done(next)
            }
            else -> error("Continuação não implementada: ${step.kind}")
        }
    }
    fun reveal(s: GameState, id: CardId): GameState {
        val step = s.effects.first()
        require(step.kind == "training-reveal-hand" && step.player.opponent() == PlayerId.HUMAN)
        require(step.chosen.size < s.human.handCount && CardCatalog.cardsFor(s, PlayerId.HUMAN).any { catalogKey(it.id) == catalogKey(id) } &&
            RulesSupport.remaining(s, PlayerId.HUMAN, id) > step.chosen.count { catalogKey(it) == catalogKey(id) }) { "Carta incompatível com a mão revelada." }
        val chosen = step.chosen + id
        return s.copy(effects = listOf(if (chosen.size == s.human.handCount) step.copy(kind = step.sourceId!!, chosen = chosen) else step.copy(chosen = chosen)) + s.effects.drop(1))
    }
    fun shufflePokemon(s: GameState, step: EffectStep): GameState {
        val p = step.player; val b = s.board(p); val target = RulesSupport.inPlay(b).firstOrNull { it.instanceId == step.sourceId } ?: return s
        val cards = target.evolutionStack + target.cardId + target.energies.map { it.cardId } + listOfNotNull(target.tool)
        if (step.kind == "training-tuck-tail") {
            val cleared = s.withBoard(p, b.copy(active = b.active?.takeUnless { it.instanceId == target.instanceId }, bench = b.bench - target,
                handCount = b.handCount + if (p == PlayerId.HUMAN) cards.size else 0))
            return if (p == PlayerId.BOT) cleared.copy(botPrivateHand = cleared.botPrivateHand + cards) else cleared
        }
        var next = s.withBoard(p, b.copy(active = b.active?.takeUnless { it.instanceId == target.instanceId }, bench = b.bench - target, knownDeckCount = b.knownDeckCount!! + cards.size))
        if (p == PlayerId.BOT && next.virtualBot != null) next = next.copy(virtualBot = VirtualBot.shuffled(next.virtualBot, next.virtualBot.deck + cards))
        return next
    }
}
