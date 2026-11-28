package br.com.solotrainer.ui

import br.com.solotrainer.data.AndroidBenchLayout

import br.com.solotrainer.domain.*

/** Action and public-zone deltas only. Never serialize hands, deck order or hidden Prizes. */
internal object AndroidPublicActionHistory {
    fun describe(before: GameState, after: GameState, action: GameAction, catalog: CardLookup, beforeLayout:AndroidBenchLayout, afterLayout:AndroidBenchLayout): String = buildList {
        fun name(id: CardId) = catalog.label(id)
        fun side(p: PlayerId) = if (p == PlayerId.HUMAN) "Jogador" else "BOT"
        fun position(board: PlayerBoard, p: PokemonInPlay) = if (board.active?.instanceId == p.instanceId) "Ativo"
            else PlayerId.entries.first{board===before.board(it) || board===after.board(it)}.let{owner->
                val layout=if(board===before.board(owner))beforeLayout else afterLayout
                "Banco ${layout.side(owner).getValue(p.instanceId)+1}"
            }
        fun subject(owner: PlayerId, p: PokemonInPlay, board: PlayerBoard = before.board(owner)) = "${name(p.cardId)} (${side(owner)}, ${position(board, p)})"
        fun publicPokemon(id: String) = PlayerId.entries.firstNotNullOfOrNull { owner ->
            RulesSupport.inPlay(before.board(owner)).firstOrNull { it.instanceId == id }?.let { subject(owner, it) }
        } ?: "posição não encontrada"
        when (action) {
            is GameAction.Attack -> {
                val attacker = before.board(before.turn.actor).active!!
                val attack = RulesSupport.attacks(before, before.turn.actor, attacker).firstOrNull { it.id == action.attackId }
                val target = before.otherBoard(before.turn.actor).active
                add("Ataque ${attack?.name ?: action.attackId}: ${subject(before.turn.actor, attacker)} → ${target?.let { subject(before.turn.actor.opponent(), it) } ?: "sem Ativo"}.")
            }
            is GameAction.UseAbility -> add("Habilidade de ${publicPokemon(action.pokemonId)}.")
            is GameAction.Retreat -> add("Recuo de ${before.board(before.turn.actor).active?.cardId?.let(::name)} para ${publicPokemon(action.pokemonId)}.")
            is GameAction.PlayTrainer -> add("Treinador ${name(action.cardId)}${action.targetId?.let { "; alvo: ${publicPokemon(it)}" }.orEmpty()}.")
            is GameAction.ResolveEffect -> {
                val step = before.effects.firstOrNull()
                action.targetId?.let { id ->
                    val target = PlayerId.entries.firstNotNullOfOrNull { owner -> RulesSupport.inPlay(before.board(owner)).firstOrNull { it.instanceId == id } }
                    if (target != null) {
                        add("Alvo da etapa ${step?.kind}: ${publicPokemon(id)}.")
                        if (step?.kind == "counters" && RulesSupport.protectedFromCounters(before, step.player.opponent(), target, attack = true))
                            add("Proteção em vigor: o marcador não foi aplicado a ${publicPokemon(id)}.")
                    }
                }
                if (step?.kind == "search") action.cardId?.let { add("Carta revelada na busca: ${name(it)}.") }
                if (action.option in setOf("heads", "tails")) add("Moeda: ${if (action.option == "heads") "Cara" else "Coroa"}.")
            }
            else -> Unit
        }
        PlayerId.entries.forEach { owner ->
            val old = before.board(owner); val current = after.board(owner)
            val remaining = RulesSupport.inPlay(current).associateBy { it.instanceId }
            RulesSupport.inPlay(old).forEach { p ->
                val q = remaining[p.instanceId]
                if (q != null) {
                    if (position(old, p) != position(current, q)) add("${name(q.cardId)} (${side(owner)}): ${position(old, p)} → ${position(current, q)}.")
                    if (p.cardId != q.cardId) add("Evolução de ${name(p.cardId)} para ${name(q.cardId)} (${side(owner)}).")
                    if (p.damage != q.damage) {
                        val delta = q.damage - p.damage
                        add("${subject(owner, q, current)}: ${if (delta > 0) "+$delta de dano" else "${-delta} de dano curado"}; dano acumulado ${p.damage} → ${q.damage}.")
                    }
                    (q.energies.filter { energy -> p.energies.none { it.instanceId == energy.instanceId } }).forEach { add("${name(it.cardId)} ligada a ${subject(owner, q, current)}.") }
                    (p.energies.filter { energy -> q.energies.none { it.instanceId == energy.instanceId } }).forEach { add("${name(it.cardId)} removida de ${subject(owner, p)}.") }
                    if (p.tool != q.tool) {
                        p.tool?.let { add("Ferramenta ${name(it)} removida de ${subject(owner, p)}.") }
                        q.tool?.let { add("Ferramenta ${name(it)} ligada a ${subject(owner, q, current)}.") }
                    }
                    if (p.conditions != q.conditions) add("${subject(owner, q, current)}: condições ${q.conditions.joinToString { RulesSupport.conditionName(it) }.ifBlank { "nenhuma" }}.")
                    if (p.retreatBlockedTurn != q.retreatBlockedTurn && q.retreatBlockedTurn != null)
                        add("${subject(owner, q, current)}: recuo impedido no turno ${q.retreatBlockedTurn}.")
                    if (p.basicProtectionTurn != q.basicProtectionTurn && q.basicProtectionTurn != null)
                        add("${subject(owner, q, current)}: proteção contra dano de ataques de Pokémon Básicos no turno ${q.basicProtectionTurn}.")
                    if (p.blockedAttackTurn != q.blockedAttackTurn && q.blockedAttackTurn != null)
                        add("${subject(owner, q, current)}: restrição de ataque no turno ${q.blockedAttackTurn}.")
                } else {
                    val discarded = current.discard.count { it == p.cardId } > old.discard.count { it == p.cardId }
                    val ko = discarded && (p.damage >= (RulesSupport.definition(before, p.cardId)?.hp ?: Int.MAX_VALUE) ||
                        (after.pendingPrizeClaims[owner.opponent()] ?: 0) > (before.pendingPrizeClaims[owner.opponent()] ?: 0))
                    add("${if (ko) "Nocaute de" else "Saiu da mesa:"} ${subject(owner, p)}${if (discarded) "; enviado ao descarte com a pilha e anexos" else ""}.")
                }
            }
            RulesSupport.inPlay(current).filter { q -> RulesSupport.inPlay(old).none { it.instanceId == q.instanceId } }.forEach {
                add("${subject(owner, it, current)} entrou em jogo.")
            }
            val discards = current.discard.groupingBy(::catalogKey).eachCount().mapNotNull { (key, count) ->
                val delta = count - old.discard.count { catalogKey(it) == key }
                if (delta > 0) "$delta ${name(current.discard.first { catalogKey(it) == key })}" else null
            }
            if (discards.isNotEmpty()) add("Descarte de ${side(owner)}: ${discards.joinToString()}.")
            val recovered = old.discard.groupingBy(::catalogKey).eachCount().mapNotNull { (key, count) ->
                val delta = count - current.discard.count { catalogKey(it) == key }
                if (delta > 0) "$delta ${name(old.discard.first { catalogKey(it) == key })}" else null
            }
            if (recovered.isNotEmpty()) add("Retiradas do descarte de ${side(owner)}: ${recovered.joinToString()}.")
            val lost = current.lostZone.groupingBy(::catalogKey).eachCount().mapNotNull { (key, count) ->
                val delta = count - old.lostZone.count { catalogKey(it) == key }
                if (delta > 0) "$delta ${name(current.lostZone.first { catalogKey(it) == key })}" else null
            }
            if (lost.isNotEmpty()) add("Enviadas à Zona Perdida de ${side(owner)}: ${lost.joinToString()}.")
            if (old.prizesRemaining != current.prizesRemaining) add("Prêmios restantes de ${side(owner)}: ${old.prizesRemaining} → ${current.prizesRemaining}; identidades preservadas.")
            if (old.knownDeckCount != current.knownDeckCount) add("Cartas no baralho de ${side(owner)}: ${old.knownDeckCount ?: "?"} → ${current.knownDeckCount ?: "?"}.")
            val oldHand = if (owner == PlayerId.BOT) before.botPrivateHand.size else old.handCount.takeIf { before.humanHandCountKnown }
            val newHand = if (owner == PlayerId.BOT) after.botPrivateHand.size else current.handCount.takeIf { after.humanHandCountKnown }
            if (oldHand != newHand) add("Cartas na mão de ${side(owner)}: ${oldHand ?: "?"} → ${newHand ?: "?"}; identidades ocultas.")
        }
        if (before.stadium != after.stadium) add("Estádio: ${before.stadium?.cardId?.let(::name) ?: "nenhum"} → ${after.stadium?.cardId?.let(::name) ?: "nenhum"}.")
        val counters = after.effects.firstOrNull { it.kind == "counters" }
        if (counters != null && before.effects.none { it.kind == "counters" })
            add("Pendente: distribuir ${counters.count} marcadores no Banco adversário. O dano do ataque ao Ativo já foi processado; os nocautes são conferidos ao concluir seus efeitos.")
    }.joinToString("\n")
}
