package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*
import java.text.DateFormat
import java.util.Date

internal val LocalCardNames = staticCompositionLocalOf<(CardId) -> String> { CardCatalog::label }
internal val LocalCardText = staticCompositionLocalOf<(String) -> String> { { it } }
internal val LocalCardDetails = staticCompositionLocalOf<(CardId) -> List<String>> { { emptyList() } }

@Composable
internal fun CardReference(entry: DeckEntry, identities: Map<String, CardIdentity>, language: CardLanguage) {
    var showing by remember { mutableStateOf(false) }
    val localizer = remember(identities, language) { CardTextLocalizer(identities, language) }
    val card = entry.card
    val identity = identities[catalogKey(card.id)]
    val resolved = card.identityResolved(identities)
    TextButton(onClick = { showing = true }) {
        Text("${entry.quantity} ${card.referenceName(identities, language)} ${card.id.setCode} ${card.id.number}\n" +
            when { !resolved && identity != null -> "Conflito de nome — confira a impressão"
                !resolved -> "Identidade pendente — consultar online"
                card.automaticRule != null -> "Identificada · regra reconhecida automaticamente"
                card.validated -> "Identificada · efeito suportado"
                else -> "Identificada · efeito ainda não implementado" })
    }
    if (showing) {
        val uri = LocalUriHandler.current
        AlertDialog(onDismissRequest = { showing = false }, title = { Text(card.referenceName(identities, language)) },
            text = { Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${card.id.setCode} ${card.id.number} · nome importado: ${card.originalName}")
                if (identity != null) {
                    if (!resolved) Text("O nome importado diverge dos nomes disponíveis na fonte. Confira a lista antes de usar.")
                    if (language == CardLanguage.PORTUGUESE && identity.portuguese == null) Text("Português indisponível na fonte. Exibindo inglês.")
                    val text = identity.text(language)
                    Text(when (text.category) { CardCategory.POKEMON -> "Pokémon"; CardCategory.TRAINER -> "Treinador"; CardCategory.ENERGY -> "Energia"; else -> "Categoria pendente" })
                    text.hp?.let { Text("PV: $it") }
                    text.lines.forEach { Text(localizer.text(it)) }
                    Text("Dados de referência TCGdex · salvos em ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(identity.fetchedAt))}", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { uri.openUri(identity.source) }) { Text("Fonte dos dados") }
                } else Text("Dados completos ainda não baixados. Use Consultar cartas online; depois ficam disponíveis sem conexão.")
                Text(when { card.automaticRule != null -> "Regra reconhecida automaticamente pelo interpretador local. Não é uma revisão oficial de todas as interações."
                    card.validated -> "Efeito coberto pelo catálogo local selecionado."
                    identity != null -> "Reconhecimento automático: ${AutomaticRules.recognize(identity).reason}"
                    else -> "Baixe a carta para consultar a identidade e tentar o reconhecimento automático das regras." })
                val code = card.id.setCode
                if (code != "DEMO") TextButton(onClick = { uri.openUri("https://limitlesstcg.com/cards/$code/${card.id.number}") }) { Text("Conferir no Limitless") }
            } }, confirmButton = { TextButton(onClick = { showing = false }) { Text("Fechar carta") } })
    }
}
