package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

@Composable
internal fun CoinChoice(label: String, value: Boolean?, set: (Boolean) -> Unit) {
    Text(label)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilterChip(value == true, { set(true) }, label = { Text("Cara") })
        FilterChip(value == false, { set(false) }, label = { Text("Coroa") })
    }
}

@Composable
internal fun CheckupControls(state: GameState, busy: Boolean, resolve: () -> Unit) {
    val required = RulesSupport.checkupCoins(state)
    InfoCard("Checape Pokémon • entre turnos",
        "O aplicativo sorteará cada moeda necessária de forma independente, aplicando a regra automaticamente.")
    required.forEach { key ->
        val (player, condition) = key.split(':')
        Text("🪙 ${PlayerId.valueOf(player).label} · ${RulesSupport.conditionName(SpecialCondition.valueOf(condition))}")
    }
    ActionButton(if (required.isEmpty()) "Resolver Checape" else "Jogar ${required.size} moeda(s) e resolver Checape",
        !busy, resolve)
}

@Composable
internal fun ConditionsDialog(dismiss: () -> Unit, confirm: (GameAction.SetCondition) -> Unit) {
    var player by remember { mutableStateOf(PlayerId.HUMAN) }
    var condition by remember { mutableStateOf(SpecialCondition.POISONED) }
    var reason by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = dismiss, title = { Text("Condição informada nas cartas físicas") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Registro assistido do estado público. O app não presume qual efeito causou a condição. Adormecido, Confuso e Paralisado se substituem.")
            PlayerId.entries.forEach { side -> FilterChip(player == side, { player = side }, label = { Text(side.label) }) }
            SpecialCondition.entries.forEach { status -> FilterChip(condition == status, { condition = status }, label = { Text(RulesSupport.conditionName(status)) }) }
            OutlinedTextField(reason, { reason = it }, label = { Text("Carta/efeito ou motivo da correção") })
            TextButton(onClick = { confirm(GameAction.SetCondition(player, null, reason)) }, enabled = reason.isNotBlank()) { Text("Remover condições com este motivo") }
        }
    }, confirmButton = { TextButton(onClick = { confirm(GameAction.SetCondition(player, condition, reason)) }, enabled = reason.isNotBlank()) { Text("Confirmar condição informada") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
}
