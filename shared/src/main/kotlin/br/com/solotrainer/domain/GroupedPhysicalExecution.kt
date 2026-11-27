package br.com.solotrainer.domain

/** Grouped presentation only. Every intermediate move is checked by the existing rule engine,
 * but the complete group is saved as one undoable transaction. No partial updates on failure. */
object GroupedPhysicalExecution {
    fun drawHuman(engine: RulesEngine, state: GameState, count: Int): ApplyResult {
        require(count in 2..60) { "Quantidade inválida." }
        require(state.effects.firstOrNull()?.let { it.kind == "draw" && it.player == PlayerId.HUMAN && it.count >= count } == true ||
            (state.actingPlayer == PlayerId.HUMAN && state.pendingEffectDraws >= count && !state.turn.drawPending)) {
            "Agrupamento disponível apenas para compras físicas consecutivas por efeito."
        }
        return batch(engine, state, List(count) { GameAction.RecordDraw(null) }) { current ->
            current.effects.firstOrNull()?.let { it.kind == "draw" && it.player == PlayerId.HUMAN } == true ||
                current.actingPlayer == PlayerId.HUMAN && current.pendingEffectDraws > 0 && !current.turn.drawPending
        }
    }

    fun discardHuman(engine: RulesEngine, state: GameState, actions: List<GameAction.ResolveEffect>): ApplyResult {
        val step = state.effects.firstOrNull()
        require(step != null && step.kind == "discard" && step.player == PlayerId.HUMAN &&
            !step.optional && step.count >= 2 && actions.size == step.count &&
            actions.all { it.option == "pick" && it.cardId != null && it.targetId == null }) {
            "Descarte agrupado exige todas as escolhas físicas da etapa obrigatória."
        }
        return batch(engine, state, actions) { current ->
            current.effects.firstOrNull()?.let { it.kind == "discard" && it.player == PlayerId.HUMAN } == true
        }
    }

    private fun batch(
        engine: RulesEngine, state: GameState, actions: List<GameAction>,
        allowed: (GameState) -> Boolean
    ): ApplyResult {
        var current = state
        val events = mutableListOf<GameEvent>()
        actions.forEachIndexed { index, action ->
            if (!allowed(current)) return ApplyResult.Rejected("A sequência mudou na etapa ${index + 1}; nenhuma ação foi registrada.")
            when (val result = ConfirmedActionExecution.apply(engine, current, action)) {
                is ApplyResult.Applied -> {
                    current = result.state
                    events += result.events
                    if (current.result != null && index < actions.lastIndex)
                        return ApplyResult.Rejected("A partida terminou durante o lote; nenhuma ação foi registrada.")
                }
                is ApplyResult.Rejected -> return result
                is ApplyResult.PendingValidation -> return result
            }
        }
        return ApplyResult.Applied(current, events)
    }
}
