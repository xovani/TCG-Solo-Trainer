package br.com.solotrainer.domain

/** Executes the already confirmed physical instruction as one persistence/undo transaction. */
object ConfirmedActionExecution {
    fun apply(engine: RulesEngine, state: GameState, action: GameAction): ApplyResult {
        val first = engine.apply(state, action)
        if (first !is ApplyResult.Applied || action !is GameAction.UseAbility || state.actingPlayer != PlayerId.HUMAN) return first
        val step = first.state.effects.firstOrNull()
        if (step?.kind != "human-top" || step.filter != "any") return first
        val only = engine.legalActions(first.state, PlayerId.HUMAN).singleOrNull()
        if (only?.action != GameAction.ResolveEffect(option = "hidden")) return first
        return when (val second = engine.apply(first.state, only.action)) {
            is ApplyResult.Applied -> second.copy(events = first.events + second.events)
            else -> second
        }
    }
}
