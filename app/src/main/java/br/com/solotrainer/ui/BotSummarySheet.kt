package br.com.solotrainer.ui

import br.com.solotrainer.presentation.BotTurnNarrative

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** An independent, expandable sheet for the complete BOT turn. Dismissing it never confirms actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BotSummarySheet(message: String, busy: Boolean, close: () -> Unit, acknowledge: () -> Unit) {
    val localize = LocalCardText.current
    var detailed by remember(message) { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.fillMaxWidth().testTag("bot-summary-sheet")) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Resumo completo do turno do BOT", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = { detailed = !detailed }) { Text(if (detailed) "Voltar ao resumo" else "Detalhes do registro") }
            HorizontalDivider()
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .testTag("bot-summary-full")) {
                Text(if (detailed) localize(message) else BotTurnNarrative.format(localize(message)), style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(20.dp))
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = close, modifier = Modifier.weight(1f)) {
                    Text("Voltar à mesa")
                }
                Button(onClick = { close(); acknowledge() }, enabled = !busy,
                    modifier = Modifier.weight(1f).testTag("summary-acknowledge")) {
                    Text("Ciente")
                }
            }
        }
    }
}
