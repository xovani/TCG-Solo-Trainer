package br.com.solotrainer.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun DesktopKnowledgePanel(service:DesktopKnowledge,enabled:Boolean,runTask:(()->Unit)->Unit) {
    var version by remember {mutableStateOf(0)}
    var rows by remember{mutableStateOf<List<PortableEffect>>(emptyList())}
    var heads by remember{mutableStateOf<Map<String,String?>>(emptyMap())}
    var changes by remember{mutableStateOf<List<KnowledgeChange>>(emptyList())}
    var preview by remember{mutableStateOf<DesktopKnowledgeReview?>(null)}
    var approved by remember(preview){mutableStateOf(false)}
    var error by remember{mutableStateOf<String?>(null)}
    LaunchedEffect(version){try {withContext(Dispatchers.IO){rows=service.rows();heads=service.heads();changes=service.history()}}catch(e:Exception){error=e.message}}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text("CENTRAL DE EFEITOS",style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)
        Text("${heads.values.filterNotNull().size} definições adicionais ativas • ${rows.size} revisões preservadas")
        Text("Efeitos nativos têm prioridade. Arquivos externos só usam operações suportadas e referências locais verificadas. Aprovação estrutural não garante interpretação perfeita das regras.")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Button(enabled=enabled,onClick={runTask{val path=chooseFile(false,"stknowledge","Importar conhecimento") ?: return@runTask;preview=service.preview(readBounded(path).toByteArray(Charsets.UTF_8));version++}}){Text("Importar conhecimento")}
            OutlinedButton(enabled=enabled && heads.values.any{it!=null},onClick={runTask{val path=chooseFile(true,"stknowledge","Exportar conhecimento adicional") ?: return@runTask;atomicExport(path,service.export().toString(Charsets.UTF_8))}}){Text("Exportar conhecimento")}
        }
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
        preview?.let{review->
            HorizontalDivider();Text("Revisão da importação • ${review.value.definitions.size} definições • ${review.duplicates} duplicadas")
            (review.diagnostics+review.conflicts).forEach{Text(it,color=MaterialTheme.colorScheme.error)}
            review.value.definitions.forEach{row->Text("${row.definition.reference.card.setCode} ${row.definition.reference.card.number} • ${row.definition.reference.effect.name}");Text(row.definition.reference.text);Text("Operações: "+row.definition.program?.instructions?.joinToString{it.opcode}.orEmpty())}
            Row{Checkbox(approved,{approved=it},enabled=enabled && review.canApprove);Text("Revisei os textos e a interpretação dos efeitos.")}
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(enabled=enabled && review.canApprove && approved,onClick={runTask{service.approve(review);preview=null;version++}}){Text("Salvar efeitos aprovados")};OutlinedButton(onClick={preview=null}){Text("Cancelar")}}
        }
        HorizontalDivider();Text("Biblioteca e revisões",style=MaterialTheme.typography.titleMedium)
        rows.forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Column(Modifier.weight(1f)){Text("${row.definition.reference.card.setCode} ${row.definition.reference.card.number} • ${row.definition.reference.effect.name}");Text("Revisão ${row.definition.definitionVersion} • "+if(heads[row.effectKey]==row.revisionId)"ativa" else "histórica")};if(heads[row.effectKey]==row.revisionId)OutlinedButton(enabled=enabled,onClick={runTask{service.disable(row.effectKey);version++}}){Text("Desativar")}}}
        HorizontalDivider();Text("Histórico de alterações")
        changes.forEach{change->Row{Text(java.time.Instant.ofEpochMilli(change.createdAt).toString()+" • "+if(change.afterId==null)"desativação" else "ativação/reversão",modifier=Modifier.weight(1f));OutlinedButton(enabled=enabled && changes.firstOrNull{it.effectKey==change.effectKey}==change,onClick={runTask{service.revert(change);version++}}){Text("Reverter")}}}
    }
}
