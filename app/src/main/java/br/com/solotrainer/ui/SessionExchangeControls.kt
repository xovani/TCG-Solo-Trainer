package br.com.solotrainer.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Explicit SAF transfer; no broad storage permission, no replacement of a local session. */
@Composable
internal fun SessionExchangeControls(model:TrainerViewModel,sessions:List<TrainingSession>,busy:Boolean) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var preview by remember{mutableStateOf<TrainingSession?>(null)}
    var export by remember{mutableStateOf<String?>(null)}
    var selected by remember{mutableStateOf<String?>(null)}
    var menu by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf<String?>(null)}
    var working by remember{mutableStateOf(false)}
    val create=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        val text=export
        if(uri!=null && text!=null)scope.launch{working=true;try{withContext(Dispatchers.IO){requireNotNull(context.contentResolver.openOutputStream(uri)).use{it.write(text.toByteArray(Charsets.UTF_8))}}}catch(e:Exception){error=e.message}finally{working=false;export=null}}
    }
    val open=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{working=true;error=null;try{preview=withContext(Dispatchers.IO){
            val bytes=requireNotNull(context.contentResolver.openInputStream(uri)).use{it.readBytesLimited(SessionTransfer.MAX_BYTES)}
            SessionTransfer.decode(bytes.toString(Charsets.UTF_8))
        }}catch(e:Exception){error=e.message ?: "Arquivo de partida inválido."}finally{working=false}}
    }
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text("Transferir partidas Android ↔ Windows",color=MaterialTheme.colorScheme.primary)
        Text("O arquivo inclui as zonas privadas do BOT. Use para transferir seu treino; não o consulte durante a partida.",style=MaterialTheme.typography.bodySmall)
        OutlinedButton(enabled=!busy && !working,onClick={open.launch(arrayOf("*/*"))}){Text("Importar partida (.stsession)")}
        Box {
            OutlinedButton(enabled=!busy && !working && sessions.isNotEmpty(),onClick={menu=true}){Text(sessions.firstOrNull{it.state.id==selected}?.let{it.humanDeck.name+" × "+it.botDeckDisplayName} ?: "Selecionar partida para exportar")}
            DropdownMenu(expanded=menu,onDismissRequest={menu=false}){sessions.forEach{s->DropdownMenuItem(text={Text(s.humanDeck.name+" × "+s.botDeckDisplayName+" • turno "+s.state.turn.number)},onClick={selected=s.state.id;menu=false})}}
        }
        Button(enabled=!busy && !working && selected!=null,onClick={
            val session=sessions.firstOrNull{it.state.id==selected} ?: return@Button
            scope.launch{working=true;error=null;try{export=withContext(Dispatchers.Default){SessionTransfer.encode(session)};create.launch("solo-trainer-partida.stsession")}catch(e:Exception){error=e.message}finally{working=false}}
        }){Text("Salvar partida em arquivo")}
        if(working)LinearProgressIndicator(Modifier.fillMaxWidth())
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    }
    preview?.let{s->AlertDialog(onDismissRequest={preview=null},title={Text("Importar partida?")},text={Text(s.humanDeck.name+" × "+s.botDeckDisplayName+"\nTurno ${s.state.turn.number}. Uma revisão diferente de partida existente será rejeitada; nenhum histórico será substituído.")},confirmButton={Button(enabled=!busy,onClick={model.importPortableSession(s);preview=null}){Text("Confirmar importação")}},dismissButton={TextButton(onClick={preview=null}){Text("Cancelar")}})}
}
private fun java.io.InputStream.readBytesLimited(limit:Int):ByteArray {
    val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
    while(true){val count=read(buffer);if(count<0)break;require(out.size()+count<=limit){"Arquivo excede 16 MB."};out.write(buffer,0,count)}
    return out.toByteArray()
}
