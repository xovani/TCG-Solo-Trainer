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

/** Public attachments beside the artwork; complete names, no effect text or hidden cards. */
@Composable internal fun PokemonSideAttachments(state:GameState,pokemon:PokemonInPlay,height:Dp) {
    Column(Modifier.width(64.dp).heightIn(max=height).verticalScroll(rememberScrollState())
        .testTag("side-attachments-${pokemon.instanceId}"),verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Text("Dano: ${pokemon.damage} / ${RulesSupport.definition(state,pokemon.cardId)?.hp ?: "?"}",style=MaterialTheme.typography.labelSmall)
        EnergyTypeBadges(state,pokemon)
        PokemonTableStatus(state,pokemon,showToolLabel=false)
        pokemon.tool?.let{CardArtwork(it,false,38.dp)}
    }
}
