package br.com.solotrainer.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import br.com.solotrainer.domain.TrainingSession
import br.com.solotrainer.domain.botDeckDisplayName

@Composable
internal fun RetiredMatchScreen(model: TrainerViewModel, session: TrainingSession, busy: Boolean) {
    InfoCard("Partida experimental arquivada", "O modo Gemma foi encerrado. Este registro foi preservado e não pode ser continuado pelo motor Kotlin. Inicie uma nova partida com cartas suportadas.")
    Text("${session.humanDeck.name} × ${session.botDeckDisplayName}")
    session.state.events.forEach { Text("${historyHeading(session.state,it)}\n${it.description}") }
    SessionActions(model, session, busy)
}
