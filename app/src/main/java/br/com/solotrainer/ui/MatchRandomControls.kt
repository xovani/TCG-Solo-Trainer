package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.GameState

@Composable
internal fun MatchRandomControls(state: GameState, busy: Boolean, dice: () -> Unit, coin: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Button(dice,enabled=!busy && state.result==null,modifier=Modifier.weight(1f).fillMaxHeight().heightIn(min=56.dp).testTag("match-dice")) {
            Text("Rolar D6 virtual e registrar")
        }
        Button(coin,enabled=!busy && state.result==null,modifier=Modifier.weight(1f).fillMaxHeight().heightIn(min=56.dp).testTag("match-coin")) {
            Text(if(state.effects.firstOrNull()?.kind=="coin")"Resolver moeda do efeito" else "Jogar moeda virtual e registrar")
        }
    }
    state.events.lastOrNull { it.description.startsWith("Moeda virtual") || it.description.startsWith("D6 virtual:") }?.let {
        Text("Último lançamento • ${it.description}",color=MaterialTheme.colorScheme.primary)
    }
}
