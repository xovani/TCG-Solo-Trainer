package br.com.solotrainer.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import br.com.solotrainer.domain.*

@Composable
internal fun CardAccountingPanel(state: GameState, player: PlayerId, titleOnly: Boolean = false, detailsOnly: Boolean = false) {
    val counts = CardAccounting.count(state, player)
    if (!detailsOnly) Text("Cartas na mesa: ${counts.table}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
    if (titleOnly) return
    Text("Campo ${counts.field} = ${counts.pokemon} Pokémon + ${counts.evolutions} sob evoluções + ${counts.energies} Energias + ${counts.tools} ferramentas\n" +
        "Prêmios ${counts.prizes} · Descarte ${counts.discard} · Zona Perdida ${counts.lost} · Estádio ${counts.stadium}\n" +
        "Mão ${counts.hand ?: "?"} · Baralho ${counts.deck ?: "?"}", style = MaterialTheme.typography.bodySmall)
    val total = counts.total
    Text("Total geral: ${total?.toString() ?: "desconhecido"}/60",
        color = if (total != null && total != 60) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
    if (total != null && total != 60) Text("Há diferença nas contagens registradas. Confira as zonas na correção; nenhuma carta será criada automaticamente.", color = MaterialTheme.colorScheme.error)
}
