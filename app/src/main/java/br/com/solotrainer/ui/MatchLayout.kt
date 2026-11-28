package br.com.solotrainer.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

internal class MatchScroll(val scroll: ScrollState) {
    var source by mutableStateOf<GameState?>(null)
    var actionTop = 0
    var origin = 0f
    fun afterAction(state: GameState) { source = state }
}
internal val LocalMatchScroll = staticCompositionLocalOf<MatchScroll?> { null }

@Composable
internal fun MatchTitle(session: TrainingSession, back: () -> Unit, clock:@Composable ()->Unit={}) {
    val s = session.state
    val status = if (s.physicalBot != null) if (s.ruleset == SoloGuidedTraining.RULESET) "Solo Guiado" else "Condução física"
        else when (BotConduction.status(session)) {
            BotConduction.Status.WAITING_ACKNOWLEDGEMENT -> "Aguardando Ciente"
            BotConduction.Status.PAUSED -> "Condução pausada"
            BotConduction.Status.FINISHED -> "Encerrada"
            BotConduction.Status.WAITING_CONFIRMATION -> "Aguardando confirmação"
            BotConduction.Status.HUMAN_TURN -> "Sua vez"
            BotConduction.Status.INPUT_REQUIRED -> "Aguardando informação"
            BotConduction.Status.READY -> "BOT preparando jogada"
            else -> "Condução manual"
        }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).testTag("screen-title").semantics { heading() }) {
            Text("Pokémon TCG Solo Trainer",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
            Text(if(session.botVirtual)"BOT Virtual" else "Mesa física",style=MaterialTheme.typography.labelMedium)
        }
        Column(Modifier.weight(1.3f)) {
            Text(status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            Text("Turno ${s.turn.number} • ${s.actingPlayer.label}${if (s.betweenTurns || s.physicalBot?.phase == PhysicalPhase.CHECKUP) " • Checape" else ""} • ${session.difficulty.label}", style = MaterialTheme.typography.bodySmall)
        }
        Box(Modifier.weight(1f),contentAlignment=Alignment.Center){clock()}
        TextButton(onClick = back) { Text("Voltar ao início", style = MaterialTheme.typography.labelSmall) }
    }
}

@Composable
internal fun MatchActionArea(content: @Composable ColumnScope.() -> Unit) {
    val control = LocalMatchScroll.current
    Column(Modifier.fillMaxWidth().testTag("match-actions").onGloballyPositioned { coordinates ->
        control?.let { it.actionTop = (coordinates.positionInRoot().y - it.origin + it.scroll.value).toInt().coerceAtLeast(0) }
    }, verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
internal fun AdaptiveMatchSections(primary: @Composable () -> Unit, secondary: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 840.dp) Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1.2f)) { primary() }
            Box(Modifier.weight(1f)) { secondary() }
        } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { primary(); secondary() }
    }
}

@Composable
internal fun CollapsibleMatchSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { expanded = !expanded }) { Text(title) }
        if (expanded) content()
    }
}
