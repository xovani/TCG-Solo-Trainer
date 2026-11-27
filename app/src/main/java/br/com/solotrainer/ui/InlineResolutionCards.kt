package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Selection for physical reveal/search steps in the same modern action column.
 * No legacy dropdown or nested scroll; the parent right column owns scrolling.
 */
@Composable
internal fun InlineResolutionCards(
    label: String,
    cards: List<CardId>,
    busy: Boolean,
    onChoose: (CardId) -> Unit
) {
    val name = LocalCardNames.current
    val unique = cards.distinctBy(::catalogKey)
    var query by remember(label) { mutableStateOf("") }
    OutlinedTextField(value = query, onValueChange = { query = it },
        label = { Text("Buscar • $label") }, singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("modern-card-query"), enabled = !busy)
    val filtered = unique.filter { card ->
        query.isBlank() || name(card).contains(query, ignoreCase = true) ||
            catalogKey(card).contains(query, ignoreCase = true)
    }
    Text("$label • ${filtered.size} opção(ões)", style = MaterialTheme.typography.labelMedium)
    filtered.take(30).forEach { card ->
        OutlinedButton(onClick = { onChoose(card) }, enabled = !busy,
            modifier = Modifier.fillMaxWidth().testTag("modern-card-option-${catalogKey(card)}"),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
            Text("${name(card)} • ${card.setCode} ${card.number}",
                modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (filtered.size > 30)
        Text("Refine a busca para visualizar as demais cartas.",
            style = MaterialTheme.typography.bodySmall)
}
