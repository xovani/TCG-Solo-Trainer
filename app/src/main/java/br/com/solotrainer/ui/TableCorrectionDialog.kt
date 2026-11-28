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
internal fun TableCorrectionDialog(state: GameState, dismiss: () -> Unit,
    remove: (PlayerId, String, TableCorrection.Destination, String) -> Unit,
    confirm: (PlayerId, String, CardId, Int, String) -> Unit) {
    val name = LocalCardNames.current
    val layout=effectiveBenchLayout(state,LocalAndroidBenchLayout.current)
    var player by remember { mutableStateOf(PlayerId.HUMAN) }
    var instance by remember(player) { mutableStateOf<String?>(null) }
    var card by remember(player, instance) { mutableStateOf<String?>(null) }
    var damage by remember(player, instance) { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var removing by remember(player, instance) { mutableStateOf(false) }
    var destination by remember(player, instance) { mutableStateOf<TableCorrection.Destination?>(null) }
    val board = state.board(player)
    val pokemon = RulesSupport.inPlay(board)
    val original = pokemon.find { it.instanceId == instance }
    val entries = if (player == PlayerId.HUMAN) state.humanDeckEntries else state.botDeckEntries
    val cards = entries.map { it.card }.filter { it.category == CardCategory.POKEMON && it.validated &&
        it.stage == original?.let { p -> RulesSupport.definition(state, p.cardId)?.stage } }.distinctBy { catalogKey(it.id) }
    val replacement = cards.find { catalogKey(it.id) == card }
    val validation = if (removing) {
        if (original != null && destination != null)
            runCatching { TableCorrection.removePokemon(state, player, original.instanceId, destination!!) }.exceptionOrNull()?.message
        else "Escolha a posição e o destino das cartas."
    } else if (original != null && replacement != null && damage.toIntOrNull() != null)
        runCatching { TableCorrection.replacePokemon(state, player, original.instanceId, replacement.id, damage.toInt()) }.exceptionOrNull()?.message
        else "Escolha a posição, a carta correta e o dano."
    AlertDialog(onDismissRequest = dismiss, title = { Text("Corrigir mesa") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Corrija a identidade ou o dano sem jogar outra carta. Energias, condições e posição são preservadas. Para refazer uma evolução ou escolha durante efeito, use Desfazer.")
            PlayerId.entries.forEach { side -> FilterChip(player == side, { player = side }, label = { Text(side.label) }) }
            SearchableChoice("Posição", pokemon.map { p -> ActionSearchOption(p.instanceId,
                "${layout.position(state,player,p.instanceId)} • ${name(p.cardId)}") },
                instance, player, true, voice = false) { id -> instance = id; damage = pokemon.first { it.instanceId == id }.damage.toString() }
            if (original != null) Toggle("Remover Pokémon desta posição", removing) { removing = it }
            if (removing) {
                Text("A posição ficará vazia. Escolha o destino do Pokémon, da pilha de evolução e de todas as cartas ligadas. Isto corrige um registro; não é nocaute nem efeito de carta e não desfaz custos anteriores.")
                TableCorrection.Destination.entries.forEach { target -> FilterChip(destination == target, { destination = target }, label = { Text(target.label) }) }
                if (destination == TableCorrection.Destination.DECK) Text(if (player == PlayerId.BOT && state.virtualBot != null)
                    "As cartas serão devolvidas ao baralho virtual e ele será embaralhado. Os Prêmios não mudam."
                    else "Devolva as cartas ao baralho físico e embaralhe. A contagem será atualizada quando conhecida.")
                if (original?.instanceId == board.active?.instanceId) Text("Depois da remoção, promova um Pokémon do Banco pelo fluxo da partida.")
            } else {
            if (original != null) SearchableChoice("Pokémon correto", cards.map { ActionSearchOption(catalogKey(it.id), "${name(it.id)} • ${it.id.setCode} ${it.id.number}") },
                card, original.instanceId, true, voice = false) { card = it }
            if (player == PlayerId.BOT) Text("Para trocar a carta do BOT, a correta precisa estar na mão virtual. Deck e Prêmios não são alterados.")
            OutlinedTextField(damage, { damage = it }, label = { Text("Dano correto") })
            }
            OutlinedTextField(reason, { reason = it }, label = { Text("Motivo obrigatório") })
            validation?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }, confirmButton = { TextButton(onClick = {
        if (removing) remove(player, original!!.instanceId, destination!!, reason)
        else confirm(player, original!!.instanceId, replacement!!.id, damage.toInt(), reason)
    }, enabled = validation == null && reason.isNotBlank()) { Text(if (removing) "Confirmar remoção" else "Salvar correção auditada") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
}
