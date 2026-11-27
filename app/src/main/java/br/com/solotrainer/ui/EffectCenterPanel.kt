package br.com.solotrainer.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.solotrainer.domain.Deck
import br.com.solotrainer.domain.effects.*
import br.com.solotrainer.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun EffectCenterPanel(controller: EffectCenterController, decks: List<Deck>) {
    val state by controller.state.collectAsStateWithLifecycle()
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    var area by rememberSaveable { mutableStateOf(EffectCenterArea.OVERVIEW) }
    val top = remember { BringIntoViewRequester() }
    val focus = LocalFocusManager.current; val keyboard = LocalSoftwareKeyboardController.current
    var confirmation by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var deckId by rememberSaveable { mutableStateOf<String?>(null) }
    var export by remember { mutableStateOf<ByteArray?>(null) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var instruction by remember { mutableStateOf<String?>(null) }
    val saveInstruction = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        val text = instruction
        if (uri == null) controller.externalError("Salvamento cancelado; biblioteca preservada.")
        else if (text == null) controller.externalError("A geração foi interrompida. Gere a instrução novamente para salvar.")
        if (uri != null && text != null) scope.launch {
            try { EffectAndroidFiles.write(context, uri, text.toByteArray(Charsets.UTF_8)) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { controller.externalError(e.message ?: "Não foi possível salvar a instrução.") }
        }
    }
    LaunchedEffect(controller) { controller.initialize() }
    LaunchedEffect(area) { focus.clearFocus(); keyboard?.hide(); withFrameNanos { }; top.bringIntoView() }
    LaunchedEffect(state.transfer) { if (state.transfer != null) area = EffectCenterArea.REVIEW }
    fun external(block: suspend () -> Unit) { scope.launch { try { block() } catch (e: CancellationException) { throw e }
        catch (e: Exception) { controller.externalError(e.message ?: "Não foi possível abrir a operação Android.") } } }
    val openKnowledge = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) controller.externalError("Importação cancelada; biblioteca preservada.")
        if (uri != null) external { controller.importKnowledge(EffectAndroidFiles.read(context, uri)) }
    }
    val saveKnowledge = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val bytes = export; export = null
        if (uri == null) controller.externalError("Salvamento cancelado; biblioteca preservada.")
        if (uri != null && bytes != null) external { EffectAndroidFiles.write(context, uri, bytes); controller.externalError("Arquivo .stknowledge salvo.") }
        else if (uri != null) controller.externalError("A exportação foi interrompida. Exporte novamente para gerar o arquivo.")
    }
    Card(Modifier.fillMaxWidth().imePadding().testTag("effects-center")) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Central de Efeitos", modifier = Modifier.bringIntoViewRequester(top).semantics { heading() }, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text("${state.activeDefinitions} definições adicionais ativas. Fluxo manual e opcional; nenhuma API de IA é utilizada.")
        Text("Validação técnica e revisão humana não garantem interpretação oficial. Mecânicas ausentes continuam bloqueadas.", style = MaterialTheme.typography.bodySmall)
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.message?.let { Text(it, Modifier.testTag("effects-message").semantics { liveRegion = LiveRegionMode.Polite }) }
        EffectCenterNavigation(area, !state.busy) { area = it }
        if (area == EffectCenterArea.OVERVIEW) {
        if (decks.none { !it.demonstration }) Text("Nenhum deck salvo. Importe uma lista em Meus Decks.")
        var choosing by remember { mutableStateOf(false) }
        Box {
            OutlinedButton({ choosing = true }, enabled = !state.busy && decks.any { !it.demonstration }, modifier = Modifier.fillMaxWidth()) { Text(decks.firstOrNull { it.id == deckId }?.name ?: "Selecionar deck para analisar") }
            DropdownMenu(choosing, { choosing = false }, modifier = Modifier.heightIn(max = 360.dp)) { decks.filterNot { it.demonstration }.forEach { d ->
                DropdownMenuItem(text = { Text(d.name, Modifier.padding(vertical = 8.dp)) }, enabled = !state.busy, onClick = { deckId = d.id; choosing = false; controller.analyze(d.id) })
            } }
        }
        OutlinedButton({ deckId?.let(controller::analyze) }, enabled = deckId != null && !state.busy) { Text("Analisar deck") }
        state.report?.let { r ->
            OutlinedButton({ external { instruction = CodexInstructionGenerator.generate(r) } }, enabled = !state.busy) { Text("Gerar instrução para Codex") }
            Text("${r.deckName}: ${r.totalCards} cartas · ${r.distinctReferences} referências distintas")
            EffectCoverageSummary(r, state.legality)
            r.diagnostics.forEach { Text(it.message) }
            r.cards.filterNot { it.status.supported }.forEach { c ->
                Text("${c.identity.setCode} ${c.identity.number} · ${c.names.joinToString()} · ${c.copies} cópia(s): ${c.status.label}")
                c.diagnostics.forEach { Text(it.message, style = MaterialTheme.typography.bodySmall) }
                c.components.filterNot { it.status in listOf(ComponentCoverage.NATIVE, ComponentCoverage.LOCAL, ComponentCoverage.IMPORTED) }.forEach { component ->
                    Text("${component.component.name}: ${component.diagnostics.joinToString { it.message }}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        }
        if (area == EffectCenterArea.TRANSFER) {
        HorizontalDivider()
        Text("Conhecimento entre dispositivos", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text("Exporta apenas definições adicionais ativas. O destino precisa ter referências independentes baixadas. Revisões existentes e decisões locais são preservadas.", style = MaterialTheme.typography.bodySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ external { controller.exportFile()?.let { export = it; saveKnowledge.launch("solo-trainer.stknowledge") } } }, enabled = !state.busy && state.activeDefinitions > 0) { Text("Exportar conhecimento") }
            OutlinedButton({ external { controller.exportFile()?.let { EffectAndroidFiles.share(context, it) } } }, enabled = !state.busy && state.activeDefinitions > 0) { Text("Compartilhar") }
            OutlinedButton({ openKnowledge.launch(arrayOf("*/*")) }, enabled = !state.busy) { Text("Importar conhecimento") }
        }
        Text("O arquivo contém somente conhecimento adicional aprovado; não contém decks nem partidas. A importação abre uma prévia em Revisão e só modifica a biblioteca após aprovação.")
        }
        if (area == EffectCenterArea.REVIEW) {
        val reviewStatus = state.transfer?.status
        if (reviewStatus == null) Text("Importe conhecimento para revisar. Nenhuma definição aguarda aprovação.")
        if (reviewStatus != null) {
            Text("Revisão: ${reviewStatus.label}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            val hash = state.transfer?.contentDigest.orEmpty()
            SelectionContainer { Text("Hash do pacote: $hash", style = MaterialTheme.typography.bodySmall) }
            state.transfer?.diagnostics?.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            state.transfer?.conflicts.orEmpty().forEach { Text("${it.code}: ${it.message}") }
            state.transfer?.let { Text("${it.duplicateDefinitions} definição(ões) já presente(s).") }
            state.transfer?.rows.orEmpty().forEach { row ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val ref = row.definition.reference
                        val evidence = state.evidence[KnowledgeRepository.effectKey(ref)]
                        Text("${evidence?.cardName ?: ref.effect.name} · ${ref.card.setCode} ${ref.card.number} · ${ref.effect.name}", color = MaterialTheme.colorScheme.primary)
                        SelectionContainer { Text(ref.text) }
                        Text("${ref.language} · ${ref.source}", style = MaterialTheme.typography.bodySmall)
                        Text("Interpretação em português", color = MaterialTheme.colorScheme.primary)
                        Text(row.summary)
                        EffectEvidencePanel(evidence, row.definition.referenceDigest)
                        Text("Capacidades: ${row.capabilities.joinToString()}", style = MaterialTheme.typography.bodySmall)
                        row.definition.diagnostics.forEach { Text("${it.kind}: ${it.text}") }
                        var expanded by remember(hash, ref) { mutableStateOf(false) }
                        TextButton({ expanded = !expanded }) { Text(if (expanded) "Ocultar programa" else "Ver programa declarativo e digests") }
                        if (expanded) SelectionContainer { Text(Json.encodeToString(row.definition), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            if (reviewStatus == EffectReviewStatus.REQUIRES_REVIEW) {
                var approved by remember(hash) { mutableStateOf(false) }
                var note by remember(hash) { mutableStateOf("") }
                Text("Confira custos, alvos, condições, limites e ordem com o texto original. A validação técnica não garante correção oficial.")
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(approved, enabled = !state.busy, role = Role.Checkbox, onValueChange = { approved = it }).testTag("effects-semantic-approval")) { Checkbox(approved, null); Text("Revisei os textos e aprovo exatamente estas definições.", Modifier.weight(1f).padding(vertical = 12.dp)) }
                OutlinedTextField(note, { note = it.take(500) }, label = { Text("Registro da revisão (3–500 caracteres)") }, modifier = Modifier.fillMaxWidth(), enabled = !state.busy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(controller::clearReview, enabled = !state.busy) { Text("Cancelar") }
                    Button({ controller.approve(note) }, modifier = Modifier.testTag("effects-save-approved"), enabled = approved && note.trim().length >= 3 && !state.busy && state.transfer?.rows.orEmpty().all { state.evidence[KnowledgeRepository.effectKey(it.definition.reference)]?.matches == true }) { Text("Salvar efeitos aprovados") }
                }
            }
            if (reviewStatus != EffectReviewStatus.REQUIRES_REVIEW) OutlinedButton(controller::clearReview, enabled = !state.busy) { Text("Fechar revisão") }
        }
        }
        if (area == EffectCenterArea.LIBRARY) {
        EffectLibraryPanel(state, !state.busy, { entry -> confirmation = (if (entry.active) "Desativar esta revisão para novas partidas?" else "Ativar a revisão ${entry.record.version}? Isso poderá retornar a uma revisão anterior. Partidas existentes serão preservadas.") to { controller.setActivation(entry, !entry.active) } }, { change -> confirmation = "Reverter a última alteração deste efeito?" to { controller.revertChange(change.id) } })
        TextButton({ showHistory = !showHistory }, enabled = !state.busy) { Text(if (showHistory) "Ocultar histórico" else "Histórico de atualizações") }
        if (showHistory) state.history.reversed().forEach { entry ->
            Text("${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(entry.createdAt))} · ${entry.origin} · ${entry.definitionCount} definição(ões) · pacote ${entry.id.take(12)}")
            TextButton({ confirmation = "Reverter este pacote? Alterações posteriores bloquearão a operação integralmente. Partidas existentes serão preservadas." to { controller.revert(entry.id) } }, enabled = !state.busy) { Text("Reverter este pacote") }
        }
        }
    } }
    instruction?.let { text -> AlertDialog(onDismissRequest = { instruction = null },
        title = { Text("Instrução para Codex") },
        text = { SelectionContainer { Text(text, Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) } },
        confirmButton = { Column {
            TextButton({ external {
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Instrução para Codex", text))
                controller.externalError("Instrução copiada.")
            } }) { Text("Copiar conteúdo") }
            TextButton({ saveInstruction.launch("solo-trainer-instrucao-codex.md") }) { Text("Salvar .md") }
        } }, dismissButton = { TextButton({ instruction = null }) { Text("Fechar") } }) }
    confirmation?.let { (message, action) -> AlertDialog(onDismissRequest = { confirmation = null },
        title = { Text("Confirmar alteração da biblioteca") }, text = { Text(message) },
        dismissButton = { TextButton({ confirmation = null }) { Text("Cancelar") } },
        confirmButton = { TextButton({ confirmation = null; action() }, enabled = !state.busy) { Text("Confirmar") } }) }
}

internal val DeckReferenceStatus.label: String get() = when (this) {
    DeckReferenceStatus.SUPPORTED_NATIVE -> "Suporte nativo"; DeckReferenceStatus.SUPPORTED_LOCAL -> "Compilado localmente"; DeckReferenceStatus.SUPPORTED_IMPORTED -> "Suporte importado"
    DeckReferenceStatus.PENDING -> "Pendente"; DeckReferenceStatus.MISSING_REFERENCE -> "Referência insuficiente"; DeckReferenceStatus.INCOMPATIBLE -> "Incompatível"
}
internal val EffectReviewStatus.label: String get() = when (this) {
    EffectReviewStatus.REQUIRES_REVIEW -> "Compatível tecnicamente; aguarda revisão"; EffectReviewStatus.INCOMPATIBLE -> "Incompatível"
    EffectReviewStatus.DUPLICATE -> "Duplicado; nada será reativado"; EffectReviewStatus.CONFLICT -> "Conflito; nada será substituído"; EffectReviewStatus.INVALID -> "Inválido"
}
