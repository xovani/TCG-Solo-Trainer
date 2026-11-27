package br.com.solotrainer.domain

/** Explicit continuations for reviewed mechanics, shared by either player. No prose execution. */
class DialgaEffects(private val catalog: CardLookup = LiveCardLookup) {
    fun handles(step: EffectStep) = step.kind.startsWith("dialga-")
    private fun card(id: CardId) = catalog.find(id)!!
    private fun field(s: GameState, p: PlayerId, change: (PokemonInPlay) -> PokemonInPlay): GameState {
        val b = s.board(p)
        return s.withBoard(p, b.copy(active = b.active?.let(change), bench = b.bench.map(change)))
    }
    private fun available(s: GameState, p: PlayerId): List<CardId> = if (p == PlayerId.BOT) s.botPrivateHand else
        CardCatalog.cardsFor(s, p).filter { RulesSupport.remaining(s, p, it.id) > 0 }.map { it.id }.takeIf { s.human.handCount > 0 }.orEmpty()
    private fun consume(s: GameState, p: PlayerId, id: CardId): GameState = if (p == PlayerId.BOT)
        s.copy(botPrivateHand = VirtualBot.remove(s.botPrivateHand, id)) else s.withBoard(p, s.human.copy(handCount = s.human.handCount - 1))
    private fun hand(s: GameState, p: PlayerId, id: CardId): GameState = if (p == PlayerId.BOT)
        s.copy(botPrivateHand = s.botPrivateHand + id) else s.withBoard(p, s.human.copy(handCount = s.human.handCount + 1))
    private fun basicMetal(id: CardId) = card(id).energyType == EnergyType.METAL && card(id).copyLimit == 60
    private fun noRule(id: CardId) = card(id).category == CardCategory.POKEMON && card(id).prizeValue == 1 && !card(id).tera
    private fun topCandidates(s: GameState, step: EffectStep): List<CardId> = if (step.player == PlayerId.BOT) step.chosen else
        CardCatalog.cardsFor(s, step.player).filter { RulesSupport.remaining(s, step.player, it.id) > 0 }.map { it.id }

    fun prepareTop(s: GameState): GameState {
        val step = s.effects.first()
        require(step.kind == "dialga-top")
        val z = s.virtualBot
        if (step.player != PlayerId.BOT) return s.copy(effects = listOf(step.copy(kind = "dialga-top-choice")) + s.effects.drop(1))
        if (z == null) return s // Legacy physical sessions require explicit peek records.
        return s.copy(effects = listOf(step.copy(kind = "dialga-top-choice", chosen = z.deck.take(step.count))) + s.effects.drop(1))
    }

    fun choices(s: GameState): List<LegalAction> {
        val step = s.effects.first(); val p = step.player
        val result = mutableListOf<LegalAction>()
        fun add(text: String, id: CardId? = null, target: String? = null, option: String = "pick") {
            result += LegalAction("dialga:${step.kind}:$option:${id?.let(::catalogKey)}:$target", GameAction.ResolveEffect(id, target, option), text)
        }
        when (step.kind) {
            "dialga-brock" -> {
                add("Procure até dois Pokémon Básicos; revele, coloque na mão e embaralhe.", option = "basic")
                add("Procure um Pokémon de Evolução; revele, coloque na mão e embaralhe.", option = "evolution")
            }
            "dialga-az" -> s.board(p).bench.forEach { add("Troque por ${catalog.label(it.cardId)}. Se o antigo Ativo for Pokémon ex, cure 80 de dano dele no Banco.", target = it.instanceId) }
            "dialga-discard" -> {
                available(s, p).filter { if (step.sourceId == "gwynn") noRule(it) else basicMetal(it) }.distinctBy(::catalogKey).forEach {
                    add("Descarte ${catalog.label(it)} da mão: ${if (step.sourceId == "gwynn") "comprará três cartas por descarte" else "40 de dano por descarte"}.", id = it)
                }
                add("Concluir os descartes opcionais (${step.amount} carta(s) descartada(s)).", option = "finish")
            }
            "dialga-memory" -> s.otherBoard(p).active?.takeIf { it.instanceId == step.sourceId }?.let { target ->
                (card(target.cardId).attacks + target.tool?.let(::card)?.attacks.orEmpty()).forEach {
                    add("Bloqueie ${it.name} de ${catalog.label(target.cardId)} no próximo turno do oponente.", target = it.id)
                }
            }
            "dialga-discard-energy" -> s.otherBoard(p).active?.takeIf { it.instanceId == step.sourceId }?.energies?.forEach {
                add("Descarte ${catalog.label(it.cardId)} do Ativo adversário (${it.instanceId}).", target = it.instanceId)
            }
            "dialga-top-choice" -> {
                if (step.sourceId == "deduction") {
                    add("Reordene as ${step.count} cartas olhadas no topo, sem revelar cartas privadas.", option = "top")
                    add("Embaralhe somente as ${step.count} cartas olhadas e coloque-as no fundo.", option = "bottom")
                } else {
                    topCandidates(s, step).distinctBy(::catalogKey).forEach { id ->
                        val c = card(id)
                        if (step.sourceId == "waitress" && c.energyType != null && c.copyLimit == 60)
                            RulesSupport.inPlay(s.board(p)).forEach { target -> add("Revele ${catalog.label(id)} entre as ${step.count} cartas olhadas e ligue a ${catalog.label(target.cardId)}; embaralhe as demais.", id, target.instanceId) }
                        if (step.sourceId == "bug-set" && step.amount < 2 && (c.category == CardCategory.POKEMON && c.type == EnergyType.GRASS || c.copyLimit == 60 && c.energyType == EnergyType.GRASS))
                            add("Revele ${catalog.label(id)} e coloque na mão; até duas cartas entre Pokémon Planta e Energia básica Planta.", id)
                        if (step.sourceId == "drayton" && c.category in setOf(CardCategory.POKEMON, CardCategory.TRAINER) && c.category.name !in step.targets)
                            add("Revele ${catalog.label(id)} entre as ${step.count} cartas olhadas e coloque na mão; até um Pokémon e um Treinador.", id)
                    }
                    if (step.sourceId in setOf("drayton", "bug-set") || result.isEmpty() || p == PlayerId.HUMAN)
                        add("Concluir consulta; embaralhe no deck as cartas olhadas restantes. Declare somente cartas realmente encontradas.", option = "finish")
                }
            }
            "dialga-order" -> step.chosen.forEachIndexed { index, id ->
                add("Topo posição ${step.ordered.size + 1}: ${catalog.label(id)} (cópia ${index + 1} da consulta).", option = index.toString())
            }
            "dialga-mill" -> {
                val ids = if (p == PlayerId.BOT && s.virtualBot != null) listOfNotNull(s.virtualBot.deck.firstOrNull()) else
                    CardCatalog.cardsFor(s, p).filter { RulesSupport.remaining(s, p, it.id) > 0 }.map { it.id }
                ids.distinctBy(::catalogKey).forEach { add("Revele e descarte do topo: ${catalog.label(it)}. Faltam ${step.count} carta(s).", id = it) }
            }
        }
        return result
    }

    fun resolve(state: GameState, a: GameAction.ResolveEffect): GameState {
        require(choices(state).any { it.action == a }) { "Escolha não permitida para este efeito." }
        val step = state.effects.first(); val p = step.player; val rest = state.effects.drop(1)
        var s = state
        fun done(next: GameState = s) = next.copy(effects = rest)
        when (step.kind) {
            "dialga-brock" -> return s.copy(effects = listOf(EffectStep("search", p, if (a.option == "basic") 2 else 1,
                if (a.option == "basic") "basic-pokemon" else "evolution", optional = true)) + rest)
            "dialga-az" -> {
                val b = s.board(p); val old = b.active!!; val target = b.bench.first { it.instanceId == a.targetId }
                val ex = card(old.cardId).identityName.endsWith(" ex")
                return done(s.withBoard(p, b.swapActiveWithBench(target.instanceId, old.copy(
                    damage = (old.damage - if (ex) 80 else 0).coerceAtLeast(0), conditions = emptySet(), paralyzedOnTurn = null,
                    blockedAttack = null, blockedAttackTurn = null, retreatBlockedTurn = null, basicProtectionTurn = null))))
            }
            "dialga-discard" -> {
                if (a.option != "finish") {
                    s = consume(s, p, a.cardId!!)
                    s = s.withBoard(p, s.board(p).copy(discard = s.board(p).discard + a.cardId))
                    if (step.count > 1) return s.copy(effects = listOf(step.copy(count = step.count - 1, amount = step.amount + 1)) + rest)
                }
                val count = step.amount + if (a.option == "finish") 0 else 1
                if (step.sourceId == "gwynn") return s.copy(effects = (if (count == 0) emptyList() else listOf(EffectStep("draw", p, count * 3))) + rest)
                val attack = card(s.board(p).active!!.cardId).attacks.first { it.effect == "steel-cutter" }
                val target = s.otherBoard(p).active!!
                val damage = RulesSupport.attackDamage(s, p, attack, target, count * 40)
                return done(field(s, p.opponent()) { if (it.instanceId == target.instanceId) it.copy(damage = it.damage + damage) else it })
            }
            "dialga-memory" -> return done(field(s, p.opponent()) {
                if (it.instanceId == step.sourceId) it.copy(blockedAttack = a.targetId, blockedAttackTurn = s.turn.number + 1) else it
            })
            "dialga-discard-energy" -> {
                val b = s.otherBoard(p); val target = b.active!!; val energy = target.energies.first { it.instanceId == a.targetId }
                return done(s.withBoard(p.opponent(), b.copy(active = target.copy(energies = target.energies - energy), discard = b.discard + energy.cardId)))
            }
            "dialga-top-choice" -> {
                val z = s.virtualBot
                if (step.sourceId == "deduction") {
                    if (p == PlayerId.HUMAN || z == null) return done()
                    if (a.option == "top") return s.copy(effects = listOf(step.copy(kind = "dialga-order")) + rest)
                    val mixed = VirtualBot.shuffled(z, step.chosen)
                    return done(s.copy(virtualBot = mixed.copy(deck = z.deck.drop(step.count) + mixed.deck)))
                }
                if (a.option != "finish") {
                    val id = a.cardId!!
                    if (p == PlayerId.BOT && z != null) s = s.copy(virtualBot = z.copy(deck = VirtualBot.remove(z.deck, id)))
                    s = s.withBoard(p, s.board(p).copy(knownDeckCount = s.board(p).knownDeckCount!! - 1))
                    s = if (step.sourceId == "waitress") field(s, p) {
                        if (it.instanceId == a.targetId) it.copy(energies = it.energies + AttachedEnergy("waitress-${s.turn.number}-${it.instanceId}-${it.energies.size}", id)) else it
                    } else hand(s, p, id)
                    if (step.sourceId == "bug-set" && step.amount < 1 && (p == PlayerId.HUMAN || step.chosen.size > 1)) return s.copy(effects = listOf(step.copy(
                        chosen = if (p == PlayerId.BOT) VirtualBot.remove(step.chosen, id) else step.chosen, amount = step.amount + 1)) + rest)
                    if (step.sourceId == "drayton" && step.targets.size < 1 && step.targets.size + 1 < step.count) return s.copy(effects = listOf(step.copy(
                        chosen = if (p == PlayerId.BOT) VirtualBot.remove(step.chosen, id) else step.chosen,
                        targets = step.targets + card(id).category.name)) + rest)
                }
                if (p == PlayerId.BOT && s.virtualBot != null) s = s.copy(virtualBot = VirtualBot.shuffled(s.virtualBot, s.virtualBot.deck))
                return done()
            }
            "dialga-order" -> {
                val index = a.option.toInt(); val remaining = step.chosen.filterIndexed { i, _ -> i != index }
                val ordered = step.ordered + step.chosen[index]
                if (remaining.isNotEmpty()) return s.copy(effects = listOf(step.copy(chosen = remaining, ordered = ordered)) + rest)
                return done(s.copy(virtualBot = s.virtualBot!!.copy(deck = ordered + s.virtualBot.deck.drop(step.count))))
            }
            "dialga-mill" -> {
                val id = a.cardId!!
                if (p == PlayerId.BOT && s.virtualBot != null) s = s.copy(virtualBot = s.virtualBot.copy(deck = s.virtualBot.deck.drop(1)))
                s = s.withBoard(p, s.board(p).copy(knownDeckCount = s.board(p).knownDeckCount!! - 1, discard = s.board(p).discard + id))
                val remaining = if (step.count > 1 && s.board(p).knownDeckCount!! > 0) listOf(step.copy(count = step.count - 1)) else emptyList()
                val trigger = card(id).ability == "startling-drop" && p != s.turn.actor && step.sourceId in setOf("attack", "ability", "Item", "Supporter")
                val retaliation = if (trigger && s.otherBoard(p).knownDeckCount!! > 0) listOf(EffectStep("dialga-mill", p.opponent(), minOf(8, s.otherBoard(p).knownDeckCount!!), sourceId = "ability")) else emptyList()
                return s.copy(effects = retaliation + remaining + rest)
            }
        }
        error("Continuação não implementada: ${step.kind}")
    }
}
