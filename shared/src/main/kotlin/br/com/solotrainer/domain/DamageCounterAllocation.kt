package br.com.solotrainer.domain

/** Atomic batch composed exclusively of choices enumerated by the existing rules engine. */
object DamageCounterAllocation {
    fun describe(state: GameState, amounts: Map<String, Int>): String = "Distribua os marcadores: " + amounts.entries.joinToString { (target, amount) ->
        val bench = state.otherBoard(state.effects.first().player).bench
        val pokemon = bench.first { it.instanceId == target }
        "$amount em ${state.cardLookup.label(pokemon.cardId)} (Banco ${bench.indexOf(pokemon) + 1})"
    }
    fun apply(state: GameState, amounts: Map<String, Int>, engine: RulesEngine): ApplyResult {
        val step = state.effects.firstOrNull()
        if (step?.kind != "counters" || step.count !in 1..60 || amounts.size !in 1..5 ||
            amounts.values.any { it !in 1..60 } || amounts.values.sum() != step.count)
            return ApplyResult.Rejected("Distribua exatamente os marcadores pendentes entre os alvos permitidos.")
        var next = state
        val events = mutableListOf<GameEvent>()
        amounts.forEach { (target, count) -> repeat(count) {
            val legal = engine.legalActions(next, step.player).singleOrNull {
                it.action == GameAction.ResolveEffect(targetId = target)
            } ?: return ApplyResult.Rejected("Alvo indisponível para esta distribuição; nenhuma alteração foi salva.")
            when (val result = engine.apply(next, legal.action)) {
                is ApplyResult.Applied -> { next = result.state; events += result.events }
                else -> return result
            }
        } }
        return ApplyResult.Applied(next, events)
    }
}
