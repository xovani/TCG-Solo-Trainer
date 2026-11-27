package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Old saved acknowledgements contain the explanation on a separate line. Keep every other line visible. */
internal fun botActionPresentation(instruction: String, explanation: String? = null): Pair<String, String?> {
    val lines = instruction.lines()
    val strategy = Regex("^(Aprendiz|Intermediário|Competitivo):")
    val reasons = lines.filter { strategy.containsMatchIn(it.trim()) }
    val movement = lines.filterNot { strategy.containsMatchIn(it.trim()) }.joinToString("\n").trim()
    return movement to (listOfNotNull(explanation) + reasons).distinct().joinToString("\n").takeIf { it.isNotBlank() }
}

@Composable
internal fun BotActionCard(instruction: String, explanation: String? = null) {
    val localize = LocalCardText.current
    val (movement, reason) = botActionPresentation(instruction, explanation)
    val text = localize(movement)
    val boundary = Regex("(?<=[.!?])\\s+|\\n").find(text)
    val title = boundary?.let { text.substring(0, it.range.first) } ?: text
    val details = boundary?.let { text.substring(it.range.last + 1).trim() }.orEmpty()
    var expanded by remember(instruction, explanation) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider(color = MaterialTheme.colorScheme.primary, thickness = 1.dp)
            if (details.isNotBlank()) Text(details, style = MaterialTheme.typography.bodyMedium)
            if (reason != null) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Ocultar justificativa" else "Por que esta jogada?")
                }
                if (expanded) Text(localize(reason), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
