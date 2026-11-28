package br.com.solotrainer.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import br.com.solotrainer.domain.*

@Composable
internal fun SessionActions(model: TrainerViewModel, session: TrainingSession, busy: Boolean) {
    var finishing by remember(session.state.id) { mutableStateOf(false) }
    var deleting by remember(session.state.id) { mutableStateOf(false) }
    var winner by remember(session.state.id) { mutableStateOf<PlayerId?>(null) }
    var reason by remember(session.state.id) { mutableStateOf("") }
    if (session.state.result == null) OutlinedButton(onClick = { finishing = true }, enabled = !busy) { Text("Finalizar partida") }
    OutlinedButton(onClick = { deleting = true }, enabled = !busy) { Text("Excluir partida e histórico") }
    if (finishing) AlertDialog(onDismissRequest = { finishing = false }, title = { Text("Finalizar esta partida?") }, text = {
        Column {
            Text("${session.humanDeck.name} × ${session.botDeckDisplayName}")
            FilterChip(winner == null, { winner = null }, label = { Text("Sem resultado") })
            PlayerId.entries.forEach { p -> FilterChip(winner == p, { winner = p }, label = { Text("Vitória ${p.label}") }) }
            OutlinedTextField(reason, { reason = it }, label = { Text("Observação (opcional)") })
            Text("A partida sai das partidas em andamento. Seu histórico e seus decks serão mantidos.")
        }
    }, confirmButton = { TextButton(onClick = { model.finishSession(session.state.id, winner, reason); finishing = false }, enabled = !busy) { Text("Confirmar finalização") } },
        dismissButton = { TextButton(onClick = { finishing = false }) { Text("Cancelar") } })
    if (deleting) AlertDialog(onDismissRequest = { deleting = false }, title = { Text("Excluir esta partida e seu histórico?") },
        text = { Text("${session.humanDeck.name} × ${session.botDeckDisplayName}\nSomente esta partida, seus registros e estados para desfazer serão apagados. Os decks e as cartas baixadas serão mantidos. Esta exclusão não pode ser desfeita.") },
        confirmButton = { TextButton(onClick = { model.deleteSession(session.state.id); deleting = false }, enabled = !busy) { Text("Excluir definitivamente") } },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancelar") } })
}
