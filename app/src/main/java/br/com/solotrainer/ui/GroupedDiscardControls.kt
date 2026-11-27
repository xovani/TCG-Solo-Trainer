package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Collects a mandatory multi-card physical discard as one explicit, validated transaction. */
@Composable
internal fun GroupedDiscardControls(
    state: GameState, engine: RulesEngine, busy: Boolean,
    confirm: (List<GameAction.ResolveEffect>) -> Unit
) {
    val step = state.effects.firstOrNull() ?: return
    if (step.kind != "discard" || step.player != PlayerId.HUMAN || step.optional || step.count < 2) return
    val options = engine.legalActions(state, state.actingPlayer).mapNotNull { legal ->
        (legal.action as? GameAction.ResolveEffect)?.takeIf {
            it.option == "pick" && it.cardId != null && it.targetId == null
        }?.let { legal to it }
    }
    if (options.isEmpty()) return
    val names = LocalCardNames.current
    val count = step.count
    var selected by remember(state) { mutableStateOf<Map<CardId, Int>>(emptyMap()) }
    val total = selected.values.sum()
    var review by remember(state) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().testTag("grouped-discard-card")) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Descarte físico agrupado · $total/$count cartas",
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("Selecione quantas cópias de cada carta você realmente possui na mão. A ação só será registrada depois de confirmar o lote.",
                style = MaterialTheme.typography.bodySmall)
            Column(Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.distinctBy { it.second.cardId }.forEach { (_, action) ->
                    val id = action.cardId!!
                    val quantity = selected[id] ?: 0
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(names(id), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = {
                            selected = if (quantity <= 1) selected - id else selected + (id to (quantity - 1))
                        }, enabled = quantity > 0 && !busy) { Text("−") }
                        Text(quantity.toString(), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = {
                            selected = selected + (id to (quantity + 1))
                        }, enabled = total < count && !busy) { Text("+") }
                    }
                }
            }
            Button(onClick = { review = true }, enabled = total == count && !busy,
                modifier = Modifier.fillMaxWidth().testTag("grouped-discard-review")) {
                Text("Descartar $count cartas de uma vez")
            }
        }
    }
    if (review) AlertDialog(
        onDismissRequest = { review = false },
        title = { Text("Confirmar descarte de $count cartas") },
        text = { Text(selected.entries.joinToString("\n") { (id, amount) -> "$amount × ${names(id)}" } +
            "\n\nO motor verificará todas as etapas; se alguma falhar, nenhuma alteração será salva.") },
        confirmButton = {
            TextButton(onClick = {
                review = false
                val batch = options.distinctBy { it.second.cardId }.flatMap { (_, action) ->
                    List(selected[action.cardId] ?: 0) { action }
                }
                confirm(batch)
            }, enabled = !busy) { Text("Confirmar lote") }
        },
        dismissButton = { TextButton(onClick = { review = false }) { Text("Voltar") } }
    )
}
