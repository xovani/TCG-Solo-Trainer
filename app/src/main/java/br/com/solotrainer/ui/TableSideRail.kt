package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Stadium and publicly played Trainers live on the right, saving the central horizontal row. */
@Composable
internal fun TableSideRail(state: GameState, modifier: Modifier, cardHeight: Dp) {
    val name = LocalCardNames.current
    val botItems = tableTurnItems(state, PlayerId.BOT)
    val humanItems = tableTurnItems(state, PlayerId.HUMAN)
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()).padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Estádio", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            state.stadium?.let { stadium ->
                SideTrainerArtwork(stadium.cardId, name(stadium.cardId), cardHeight,
                    Modifier.testTag("table-side-stadium"))
            } ?: Text("Nenhum", style = MaterialTheme.typography.labelSmall)
            HorizontalDivider()
            Text("Treinadores", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            if (botItems.isEmpty() && humanItems.isEmpty()) {
                Text("Nenhum Item recente", style = MaterialTheme.typography.labelSmall)
            }
            if (botItems.isNotEmpty()) Text("BOT · Itens utilizados", style = MaterialTheme.typography.labelSmall)
            botItems.forEach { item ->
                SideTrainerArtwork(item.cardId, name(item.cardId) +
                    (if (item.quantity > 1) " · " + item.quantity + " usos" else ""), cardHeight,
                    Modifier.testTag("table-item-" + PlayerId.BOT.name + "-" + catalogKey(item.cardId)))
            }
            if (humanItems.isNotEmpty()) Text("Você · Itens utilizados", style = MaterialTheme.typography.labelSmall)
            humanItems.forEach { item ->
                SideTrainerArtwork(item.cardId, name(item.cardId) +
                    (if (item.quantity > 1) " · " + item.quantity + " usos" else ""), cardHeight,
                    Modifier.testTag("table-item-" + PlayerId.HUMAN.name + "-" + catalogKey(item.cardId)))
            }
        }
    }
}

@Composable
private fun SideTrainerArtwork(id: CardId, label: String, height: Dp, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        CardArtwork(id, false, height)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
