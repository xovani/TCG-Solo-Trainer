package br.com.solotrainer.domain

/** Scheduling permission only. The rules engine still enumerates/applies every action. */
object BotConduction {
    enum class Status { WAITING_ACKNOWLEDGEMENT, DISABLED, PAUSED, FINISHED, WAITING_CONFIRMATION, HUMAN_TURN, INPUT_REQUIRED, READY }
    fun status(session: TrainingSession): Status {
        val s = session.state
        if (!session.botAutopilot || session.isRetiredGenerative || !s.realRules || s.virtualBot == null || s.physicalBot != null) return Status.DISABLED
        if (session.botAcknowledgement != null) return Status.WAITING_ACKNOWLEDGEMENT
        if (s.result != null) return Status.FINISHED
        if (session.botAutopilotPaused) return Status.PAUSED
        if (s.pendingManualEffect != null || !s.humanHandCountKnown || AutomaticRules.mismatch(s)) return Status.INPUT_REQUIRED
        if (session.pendingBotChoice != null) return Status.WAITING_CONFIRMATION
        if (s.actingPlayer != PlayerId.BOT) return Status.HUMAN_TURN
        if (s.effects.firstOrNull()?.kind == "coin") return Status.INPUT_REQUIRED
        if (s.effects.firstOrNull()?.kind == "training-reveal-hand") return Status.INPUT_REQUIRED
        if (s.prizesDue > 0 || s.turn.drawPending || s.pendingEffectDraws > 0 || s.effects.firstOrNull()?.kind == "draw") return Status.READY
        if (s.bot.active == null && s.bot.bench.isNotEmpty()) return Status.READY
        // An attack marks the end of the turn before its choices are resolved. Finish those
        // choices (discards, counters, returns) before waiting for the actual Pokémon checkup.
        if (s.effects.isNotEmpty()) return Status.READY
        if (s.betweenTurns) return Status.INPUT_REQUIRED
        return Status.READY
    }
}
