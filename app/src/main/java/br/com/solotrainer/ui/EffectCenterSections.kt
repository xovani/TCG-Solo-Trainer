package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.DeckValidation
import br.com.solotrainer.domain.effects.*

internal enum class EffectCenterArea(val label: String) {
    OVERVIEW("Visão geral"), REVIEW("Revisão de efeitos"),
    LIBRARY("Minha biblioteca"), TRANSFER("Transferência")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun EffectCenterNavigation(area: EffectCenterArea, enabled: Boolean, select: (EffectCenterArea) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        EffectCenterArea.entries.forEach { target -> FilterChip(area == target, { select(target) }, enabled = enabled,
            label = { Text(target.label) }, modifier = Modifier.heightIn(min = 48.dp).testTag("effects-area-${target.name}")) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun EffectCoverageSummary(report: DeckEffectReport, legality: DeckValidation?) {
    val covered = report.cards.count { it.status.supported }
    val percent = if (report.distinctReferences == 0) 0 else covered * 100 / report.distinctReferences
    Text("Cobertura de efeitos: $percent%", Modifier.testTag("effects-coverage"), color = MaterialTheme.colorScheme.primary)
    LinearProgressIndicator(progress = { if (report.distinctReferences == 0) 0f else covered.toFloat() / report.distinctReferences }, modifier = Modifier.fillMaxWidth())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DeckReferenceStatus.entries.forEach { status ->
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text("${status.label}: ${report.counts[status] ?: 0}", Modifier.padding(12.dp))
            }
        }
    }
    Text("Cobertura não é legalidade do deck. O formato competitivo não é verificado.")
    legality?.let { validation ->
        Text(if (validation.readyForValidatedGame) "Requisitos locais para treino automático atendidos." else "Requisitos locais ainda não atendidos.")
        (validation.errors + validation.pending).distinct().forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable internal fun EffectEvidencePanel(evidence: EffectEvidenceComparison?, receivedDigest: String) {
    Text("Comparação com referência independente", color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { heading() })
    Text(if (evidence?.matches == true) "Texto, identidade e digest correspondem ao catálogo local independente." else "Referência ausente ou divergente; aprovação indisponível.")
    evidence?.expectedText?.let { SelectionContainer { Text("Catálogo: $it", style = MaterialTheme.typography.bodySmall) } }
    SelectionContainer { Text("Digest recebido: $receivedDigest\nDigest local: ${evidence?.expectedDigest ?: "indisponível"}", style = MaterialTheme.typography.bodySmall) }
}

@Composable internal fun EffectLibraryPanel(state: EffectCenterState, enabled: Boolean,
    activation: (EffectLibraryEntry) -> Unit, revert: (EffectChangeRecord) -> Unit) {
    Text("Conhecimento adicional", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Text("Prioridade: nativo revisado, compilação local integral e depois definições adicionais aprovadas. Não há substituição de efeitos nativos. Partidas iniciadas mantêm suas revisões fixadas.")
    if (state.library.isEmpty()) Text("Nenhuma definição adicional aprovada. Os efeitos nativos continuam disponíveis.")
    state.library.groupBy { it.record.effectKey }.forEach { (_, revisions) ->
        val ref = revisions.first().definition.reference
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${ref.card.setCode} ${ref.card.number} · ${ref.effect.name}", color = MaterialTheme.colorScheme.primary)
                Text("Revisão ativa: ${revisions.firstOrNull { it.active }?.record?.version ?: "nenhuma"}")
                revisions.sortedByDescending { it.record.version }.forEach { entry ->
                    Text("Revisão ${entry.record.version} · ${if (entry.active) "ativa" else "inativa"} · ${entry.origin}")
                    Text("${date(entry.record.reviewedAt)} · ${entry.record.reviewNote}", style = MaterialTheme.typography.bodySmall)
                    Text(definitionReview(entry.definition).summary, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton({ activation(entry) }, enabled = enabled) { Text(if (entry.active) "Desativar revisão ${entry.record.version}" else "Ativar revisão ${entry.record.version}") }
                }
                var history by remember(ref) { mutableStateOf(false) }
                TextButton({ history = !history }) { Text(if (history) "Ocultar alterações" else "Histórico deste efeito") }
                if (history) revisions.first().changes.reversed().forEach { change ->
                    Text("${date(change.createdAt)} · ${change.kind} · ${change.note}", style = MaterialTheme.typography.bodySmall)
                    if (change.generation == revisions.first().generation) TextButton({ revert(change) }, enabled = enabled) { Text("Reverter alteração") }
                }
            }
        }
    }
    Text("Lacunas do deck analisado", color = MaterialTheme.colorScheme.primary)
    if (state.report == null) Text("Analise um deck em Visão geral para identificar cartas ainda não cobertas integralmente.")
    else {
        val gaps = state.report.cards.filterNot { it.status.supported }
        Text("${gaps.size} referência(s) sem cobertura integral.")
        gaps.forEach { Text("${it.names.joinToString()} · ${it.status.label}", style = MaterialTheme.typography.bodySmall) }
    }
    Text("Conflitos são apresentados em Revisão e bloqueiam a importação. Nenhuma revisão é sobrescrita automaticamente.", style = MaterialTheme.typography.bodySmall)
}

private fun date(value: Long) = java.text.DateFormat.getDateTimeInstance().format(java.util.Date(value))
