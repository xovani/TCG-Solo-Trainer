package br.com.solotrainer.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

internal data class PlayedTableItem(val cardId: CardId, val quantity: Int)

/** Registro público confirmado, independente da estratégia do BOT e da identidade das mãos. */
internal fun tableTurnItems(state: GameState, player: PlayerId): List<PlayedTableItem> {
    val played=state.publicItemPlays.filter { it.player==player && it.turn==state.turn.number && it.quantity>0 }
        .groupBy { catalogKey(it.cardId) }.values.map { PlayedTableItem(it.first().cardId,it.sumOf { p -> p.quantity }) }
    if(player!=PlayerId.BOT) return played
    // Compatibilidade com partidas salvas antes do registro público. Máximo evita contar o mesmo uso duas vezes.
    val legacy=state.botDecisionHistory.filter { it.turn==state.turn.number && it.kind=="trainer" }
        .mapNotNull { record -> record.cardId?.takeIf { id ->
            RulesSupport.definition(state,id)?.let { c -> c.category==CardCategory.TRAINER &&
                (c.trainerKind ?: if(c.supporter) "Supporter" else "Item")=="Item" }==true
        } }.groupBy(::catalogKey).values.map { PlayedTableItem(it.first(),it.size) }
    val merged=played.associateByTo(linkedMapOf(),{catalogKey(it.cardId)})
    legacy.forEach { item -> val old=merged[catalogKey(item.cardId)]
        if(old==null || old.quantity<item.quantity) merged[catalogKey(item.cardId)]=item }
    return merged.values.toList()
}
internal fun botTurnItems(state: GameState)=tableTurnItems(state,PlayerId.BOT)

@Composable
internal fun TableTrainerCards(player: PlayerId, state: GameState) {
    val stadium = state.stadium?.takeIf { it.owner == player }
    val items = tableTurnItems(state,player)
    if(stadium == null && items.isEmpty()) return
    HorizontalDivider(color=MaterialTheme.colorScheme.primary)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        stadium?.let {
            TableTrainerCard(it.cardId,"Estádio em jogo",Modifier.width(132.dp).testTag("table-stadium"))
        }
        if(items.isNotEmpty()) Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text("Itens recentes • ${player.label} • neste turno",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                items.forEach { item -> TableTrainerCard(item.cardId,if(item.quantity>1)"${item.quantity} usos" else "Item utilizado",
                    Modifier.width(112.dp).testTag("table-item-${player.name}-${catalogKey(item.cardId)}")) }
            }
        }
    }
}

@Composable
private fun TableTrainerCard(id: CardId, label: String, modifier: Modifier) {
    OutlinedCard(modifier) {
        Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(label,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
            CardArtwork(id,false,height=100.dp)
            Text(LocalCardNames.current(id),style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Medium)
        }
    }
}

@Composable
internal fun AttachedToolArtwork(pokemon: PokemonInPlay, position: String, modifier: Modifier = Modifier) {
    val tool = pokemon.tool ?: return
    val names = LocalCardNames.current
    Surface(modifier.testTag("table-tool-${pokemon.instanceId}").semantics {
        contentDescription = "Ferramenta de ${names(pokemon.cardId)} ($position): ${names(tool)}"
    },shape=MaterialTheme.shapes.small,
        color=MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(4.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text("Ferramenta",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
            CardArtwork(tool,false,height=76.dp)
            Text(LocalCardNames.current(tool),style=MaterialTheme.typography.labelSmall)
        }
    }
}
