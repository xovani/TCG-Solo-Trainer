package br.com.solotrainer.domain

object SessionLifecycle {
    fun finish(session: TrainingSession, winner: PlayerId?, reason: String, now: Long): TrainingSession {
        require(session.state.result == null) { "Partida já finalizada." }
        val message = reason.trim().ifBlank { "Finalização manual pelo usuário." }
        val event = GameEvent("finish-$now", session.state.turn.number, now, InformationOrigin.USER_REPORTED,
            "Partida finalizada manualmente: ${winner?.name ?: "sem resultado"}. $message", actor=PlayerId.HUMAN)
        return SessionSetup.commit(session, session.state.copy(result = GameResult(winner, message, abandoned = winner == null),
            events = session.state.events + event), now).copy(retiredGenerativePending = null)
    }
}
