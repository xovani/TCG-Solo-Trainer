package br.com.solotrainer.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import br.com.solotrainer.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.skia.Image as SkiaImage
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

private val black=Color(0xFF0C0A10)
private val surface=Color(0xFF21192E)
private val purple=Color(0xFFBE94FF)

fun main(args:Array<String>) {
    args.firstOrNull{it.startsWith("--check-piper=")}?.let{argument->
        val destination=Path.of(argument.substringAfter('='))
        val started=System.currentTimeMillis()
        try {
            PiperModel().use { model->
                val audio=checkNotNull(model.generate("Sua vez de jogar."){false})
                check(audio.frames>0)
                val wave=destination.resolveSibling(destination.fileName.toString()+".wav")
                Files.move(audio.file,wave,java.nio.file.StandardCopyOption.REPLACE_EXISTING)
                atomicExport(destination,kotlinx.serialization.json.buildJsonObject {
                    put("voice",kotlinx.serialization.json.JsonPrimitive("Faber"))
                    put("engine",kotlinx.serialization.json.JsonPrimitive("Piper 1.8.0"))
                    put("sampleRate",kotlinx.serialization.json.JsonPrimitive(audio.sampleRate))
                    put("samples",kotlinx.serialization.json.JsonPrimitive(audio.frames))
                    put("synthesisMs",kotlinx.serialization.json.JsonPrimitive(audio.synthesisMs))
                    put("modelLoadMs",kotlinx.serialization.json.JsonPrimitive(model.loadMs))
                    put("elapsedMs",kotlinx.serialization.json.JsonPrimitive(System.currentTimeMillis()-started))
                    put("modelDirectory",kotlinx.serialization.json.JsonPrimitive(PiperModel.locate().toString()))
                }.toString())
            }
        }catch(e:Throwable){atomicExport(destination,kotlinx.serialization.json.buildJsonObject { put("error",kotlinx.serialization.json.JsonPrimitive(e.toString())) }.toString());kotlin.system.exitProcess(1)}
        return
    }
    if("--check-data" in args) { println(DesktopGameData.verify());return }
    if("--smoke-session" in args) { println(DesktopSmoke.run());return }
    val uiSmoke=if("--ui-smoke" in args)DesktopUiSmoke.prepare() else null
    val testPage=args.firstOrNull{it.startsWith("--ui-page=")}?.substringAfter('=')?.takeIf{it in setOf("mesa","biblioteca","historico","audio")} ?: "mesa"
    application {
        Window(onCloseRequest=::exitApplication,title="Pokémon TCG Solo Trainer Desktop · 0.2.21",
            state=rememberWindowState(width=1440.dp,height=940.dp)) {
            window.minimumSize=java.awt.Dimension(1050,700)
            MaterialTheme(colorScheme=darkColorScheme(primary=purple,background=black,surface=surface,onSurface=Color.White)) {
                Surface(Modifier.fillMaxSize(),color=black,contentColor=Color.White) {
                    DesktopWorkspace(uiSmoke?.database,if(uiSmoke!=null)testPage else "biblioteca",uiSmoke?.sessionId,if(uiSmoke!=null && "--ui-card" in args)CardId("MEG","77") else null)
                }
                if(uiSmoke!=null)LaunchedEffect(Unit){DesktopUiSmoke.capture(window,Path.of(System.getProperty("user.dir"),"artifacts","validation","desktop-ui"))}
            }
        }
    }
}

/** Native file selection. All IO and decoding happen outside the Compose dispatcher. */
internal fun chooseFile(save:Boolean,extension:String,title:String):Path? {
    var result:Path?=null
    SwingUtilities.invokeAndWait {
        val chooser=JFileChooser().apply { dialogTitle=title;fileFilter=FileNameExtensionFilter(extension,extension);if(save)selectedFile=java.io.File("solo-trainer.$extension") }
        if((if(save)chooser.showSaveDialog(null) else chooser.showOpenDialog(null))==JFileChooser.APPROVE_OPTION) {
            var file=chooser.selectedFile.toPath()
            if(save && !file.fileName.toString().endsWith(".$extension",true))file=file.resolveSibling(file.fileName.toString()+".$extension")
            if(!save || !Files.exists(file) || javax.swing.JOptionPane.showConfirmDialog(null,"Substituir o arquivo selecionado?","Confirmar",javax.swing.JOptionPane.YES_NO_OPTION)==javax.swing.JOptionPane.YES_OPTION)result=file
        }
    }
    return result
}
internal fun readBounded(path:Path):String {
    require(Files.size(path)<=SessionTransfer.MAX_BYTES) { "Arquivo excede 16 MB." }
    return Files.newInputStream(path).use { input -> val bytes=input.readNBytes(SessionTransfer.MAX_BYTES+1);require(bytes.size<=SessionTransfer.MAX_BYTES);bytes.toString(Charsets.UTF_8) }
}

@Composable
fun DesktopWorkspace(database:Path?=null,initialPage:String="biblioteca",initialSessionId:String?=null,initialCard:CardId?=null) {
    val scope=rememberCoroutineScope();val mutex=remember { Mutex() }
    var store by remember { mutableStateOf<DesktopStore?>(null) }
    var match by remember { mutableStateOf<DesktopMatch?>(null) }
    var session by remember { mutableStateOf<TrainingSession?>(null) }
    var seriesContinuation by remember {mutableStateOf<TrainingSession?>(null)}
    var sessions by remember { mutableStateOf<List<TrainingSession>>(emptyList()) }
    var custom by remember { mutableStateOf<List<Deck>>(emptyList()) }
    var busy by remember { mutableStateOf(true) };var error by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableStateOf(initialPage) };var selected by remember { mutableStateOf(initialCard) }
    var importPreview by remember { mutableStateOf<Pair<String,TrainingSession>?>(null) }
    var finish by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf<TrainingSession?>(null) }
    var audio by remember { mutableStateOf<DesktopAudio?>(null) }
    fun work(block:suspend ()->Unit) { scope.launch { mutex.withLock { busy=true;error=null;try { block() }catch(e:Exception) { if(e is CancellationException)throw e;error=e.message ?: "Não foi possível concluir a operação." }finally { busy=false } } } }
    fun change(operation:suspend (DesktopMatch,TrainingSession)->TrainingSession) {
        val model=match ?: return
        work { val before=session ?: return@work;val after=try{withContext(Dispatchers.IO) { operation(model,before) }}catch(e:Exception){session=withContext(Dispatchers.IO){model.reload(before.state.id)};sessions=withContext(Dispatchers.IO){store!!.sessions()};throw e};session=after;sessions=withContext(Dispatchers.IO){store!!.sessions()}
            val message=after.botAcknowledgement?.takeIf{it!=before.botAcknowledgement}.orEmpty()
            audio?.update(page=="mesa" && after.state.result==null,if(before.state.result==null)after.state.result else null,model.text(message))
        }
    }
    LaunchedEffect(Unit) {
        try {
            val opened=withContext(Dispatchers.IO) { DesktopStore(database ?: DesktopStore.defaultPath()) }
            store=opened;val model=withContext(Dispatchers.IO) { DesktopMatch(opened) };match=model
            sessions=withContext(Dispatchers.IO){opened.sessions()};session=sessions.firstOrNull{it.state.id==initialSessionId};custom=withContext(Dispatchers.IO){opened.decks()}
            audio=withContext(Dispatchers.IO){DesktopAudio(opened)}
            if(database!=null)DesktopUiSmoke.ready.complete(Unit)
        }catch(e:Exception) { error="Falha ao abrir dados locais. Nenhum dado foi apagado: "+e.message }finally{busy=false}
    }
    val closingSession by rememberUpdatedState(session)
    val closingMatch by rememberUpdatedState(match)
    val closingStore by rememberUpdatedState(store)
    val closingAudio by rememberUpdatedState(audio)
    DisposableEffect(Unit) { onDispose { closingSession?.let{s->runCatching{closingMatch?.clockVisible(s,false)}};closingAudio?.close();closingStore?.close() } }
    val model=match
    val windowFocused=androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(page,model,session?.state?.id,windowFocused) {
        if(model!=null && session!=null)change{m,s->m.clockVisible(s,page=="mesa" && windowFocused)}
    }
    LaunchedEffect(audio,page,session?.state?.id,session?.state?.result){audio?.setActive(page=="mesa" && session!=null && session?.state?.result==null)}
    var automaticAttempt by remember{mutableStateOf<String?>(null)}
    LaunchedEffect(page,session,busy,windowFocused){
        val current=session
        if(page=="mesa" && windowFocused && !busy && model!=null && current!=null && model.shouldRun(current)) {
            val key="${current.state.id}:${current.updatedAt}:${current.state.events.lastOrNull()?.id}:${current.pendingBotChoice?.actionId}"
            if(automaticAttempt!=key){automaticAttempt=key;change{m,s->m.runBotSegment(s)}}
        }
    }
    Column(Modifier.fillMaxSize().background(black).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("SOLO TRAINER",color=purple,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
            listOf("biblioteca" to "Meus decks","preparar" to "Nova partida","mesa" to "Mesa","historico" to "Partidas","audio" to "Áudio").forEach { (key,label) ->
                TextButton(enabled=!busy && (key!="mesa" || session!=null),onClick={if(key=="preparar")seriesContinuation=null;page=key}) { Text(label) }
            }
            Spacer(Modifier.weight(1f))
            if(page=="mesa" && session!=null && model!=null)DesktopMatchClock(session!!,model){change{m,s->m.checkMatchTime(s)}}
            Spacer(Modifier.weight(1f));Text("Windows 0.2.24",color=purple)
        }
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
        if(model!=null) when(page) {
            "biblioteca"->DesktopLibrary(model,custom,!busy,{selected=it},onKnowledge={page="conhecimento"},onImport={
                work { val path=withContext(Dispatchers.IO){chooseFile(false,"txt","Importar deck Pokémon TCG Live")} ?: return@work
                    val deck=withContext(Dispatchers.IO){ val parsed=DeckImporter.parse(readBounded(path));require(parsed.issues.isEmpty()){parsed.issues.joinToString()};DesktopGameData.resolve(Deck(java.util.UUID.randomUUID().toString(),path.fileName.toString().substringBeforeLast('.'),parsed.entries)) }
                    val validation=DeckValidator.validate(deck,model.identities)
                    require(validation.errors.isEmpty()){validation.errors.joinToString("\n")}
                    withContext(Dispatchers.IO){if((model.library.decks+custom).none { DeckLibrary.fingerprint(it)==DeckLibrary.fingerprint(deck) })store!!.saveDeck(deck)}
                    custom=withContext(Dispatchers.IO){store!!.decks()}
                }
            })
            "preparar"->DesktopSetup(model,availableDecks(model.library.decks,custom),!busy,seriesContinuation) { human,bot,level,first,active,bench,opening,mode,checked,mulligans,extra,guidedActive,guidedHand,guidedBench,hidden,format ->
                work { val created=withContext(Dispatchers.IO) { if(mode==TrainingMode.SOLO_GUIDED)model.createGuided(human,bot,level,first,active,requireNotNull(guidedActive),guidedHand,bench,guidedBench,checked,format,seriesContinuation) else model.create(human,bot,level,first,active,bench,requireNotNull(opening),mode,checked,mulligans,extra,hidden,format,seriesContinuation) }
                    session=created;seriesContinuation=null;sessions=withContext(Dispatchers.IO){store!!.sessions()};page="mesa";audio?.update(true)
                }
            }
            "mesa"->session?.let { current ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                val compact=maxWidth<1350.dp
                Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.width(if(compact)145.dp else 160.dp).fillMaxHeight().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("TURNO ${current.state.turn.number}",color=purple,fontWeight=FontWeight.Bold)
                        Text(if(current.state.actingPlayer==PlayerId.HUMAN)"Sua vez" else "Vez do BOT")
                        Text(when {current.state.physicalBot!=null->"Solo Guiado";current.botVirtual->"BOT Virtual";else->"BOT Autônomo"})
                        Text("Seu deck",color=purple,fontWeight=FontWeight.Bold)
                        Text(current.humanDeck.name)
                        Text("Deck do BOT",color=purple,fontWeight=FontWeight.Bold)
                        Text(current.botDeckDisplayName)
                        OutlinedButton(enabled=!busy && current.undo.isNotEmpty(),onClick={change { m,s->m.undo(s) }}) {Text("Desfazer")}
                        OutlinedButton(enabled=!busy && current.state.result==null,onClick={change {m,s->m.randomEvent(s,false)}}){Text("Dado D6")}
                        OutlinedButton(enabled=!busy && current.state.result==null,onClick={change {m,s->m.randomEvent(s,true)}}){Text(if(current.state.effects.firstOrNull()?.kind=="coin")"Resolver moeda do efeito" else "Jogar moeda")}
                        OutlinedButton(enabled=!busy,onClick={work { val path=withContext(Dispatchers.IO){chooseFile(true,"stsession","Exportar partida — inclui zonas privadas do BOT")} ?: return@work;withContext(Dispatchers.IO){atomicExport(path,SessionTransfer.encode(current))} }}){Text("Exportar partida")}
                        OutlinedButton(enabled=!busy && current.state.result==null,onClick={finish=true}){Text("Finalizar partida")}
                        current.state.result?.let { Text("Partida encerrada: "+(when(it.winner){PlayerId.HUMAN->"vitória do jogador";PlayerId.BOT->"vitória do BOT";null->"sem vencedor"})+". "+it.reason,color=purple) }
                        if(current.state.result!=null && current.matchSeries!=null) {
                            Text(MatchSeriesRules.resultLabel(current),color=purple)
                            if(MatchSeriesRules.canContinue(current))Button(enabled=!busy,onClick={seriesContinuation=current;page="preparar"}){Text("Preparar próxima partida da MD3")}
                            current.matchSeries?.nextSessionId?.let{id->Button(enabled=!busy,onClick={work{session=withContext(Dispatchers.IO){model.reload(id)}}}){Text("Abrir próxima partida da MD3")}}
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        TableBoard(current.state,PlayerId.BOT,model,compact,{selected=it},Modifier.weight(1f))
                        HorizontalDivider(color=purple)
                        TableBoard(current.state,PlayerId.HUMAN,model,compact,{selected=it},Modifier.weight(1f))
                    }
                    Box(Modifier.width(if(compact)145.dp else 180.dp).fillMaxHeight()){TrainerLane(current,model){selected=it}}
                    Surface(color=surface,shape=RoundedCornerShape(12.dp),modifier=Modifier.width(if(compact)300.dp else 350.dp).fillMaxHeight()) {
                        DesktopActions(model,current,!busy,{action->change {m,s->m.executeHuman(s,action)}},
                            {change {m,s->m.propose(s)}},{change {m,s->m.confirm(s)}},{audio?.stopSpeech();change {m,s->m.acknowledge(s)}},
                            {change {m,s->m.resolveCheckup(s)}},
                            {selected=it},{audio?.speak(it,force=true)},
                            {op->change(op)},narrationStatus={audio?.let{PiperSpeechStatus(it)}})
                    }
                }
                }
            }
            "historico"->Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Button(enabled=!busy,onClick={work { val path=withContext(Dispatchers.IO){chooseFile(false,"stsession","Importar partida")} ?: return@work
                    val raw=withContext(Dispatchers.IO){readBounded(path)};val loaded=withContext(Dispatchers.Default){SessionTransfer.decode(raw)};importPreview=raw to loaded
                }}){Text("Importar partida de outro dispositivo")}
                Text("Arquivos de partida incluem a mão e as zonas privadas do BOT. Compartilhe somente quando desejar transferir o treino.")
                LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) { items(sessions,key={it.state.id}) { saved ->
                    Surface(color=surface,shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)){Text(saved.humanDeck.name+" × "+saved.botDeckDisplayName,fontWeight=FontWeight.Bold);Text("Turno ${saved.state.turn.number} • "+if(saved.state.result!=null)"Encerrada" else "Em andamento",color=purple)}
                            Button(enabled=!busy,onClick={session=saved;page="mesa"}){Text("Abrir")}
                            OutlinedButton(enabled=!busy,onClick={delete=saved}){Text("Excluir")}
                        }
                    }
                } }
            }
            "audio"->audio?.let { AudioPanel(it,!busy) }
            "conhecimento"->DesktopKnowledgePanel(model.knowledgeLibrary,!busy) { task->work{withContext(Dispatchers.IO){task()}} }
        }
    }
    if(finish)AlertDialog(onDismissRequest={finish=false},title={Text("Finalizar esta partida?")},text={Text("O histórico será preservado. Você poderá desfazer o encerramento.")},confirmButton={Button(onClick={finish=false;change {m,s->m.finish(s)}}){Text("Finalizar")}},dismissButton={TextButton(onClick={finish=false}){Text("Cancelar")}})
    importPreview?.let { (raw,preview)->AlertDialog(onDismissRequest={importPreview=null},title={Text("Importar partida")},text={Text(preview.humanDeck.name+" × "+preview.botDeckDisplayName+"\nTurno "+preview.state.turn.number+". Partidas existentes não serão substituídas silenciosamente.")},confirmButton={Button(enabled=!busy,onClick={work { withContext(Dispatchers.IO){store!!.importSession(raw)};sessions=withContext(Dispatchers.IO){store!!.sessions()};importPreview=null }}){Text("Confirmar importação")}},dismissButton={TextButton(onClick={importPreview=null}){Text("Cancelar")}}) }
    selected?.let { id->if(model!=null)CardDetailsPopup(model,id){selected=null} }
    delete?.let { target->AlertDialog(onDismissRequest={delete=null},title={Text("Excluir esta partida?")},text={Text(target.humanDeck.name+" × "+target.botDeckDisplayName+"\nA partida e seu histórico serão removidos. Decks, efeitos e outras partidas serão preservados.")},confirmButton={Button(enabled=!busy,onClick={work { withContext(Dispatchers.IO){store!!.deleteSession(target)};sessions=withContext(Dispatchers.IO){store!!.sessions()};if(session?.state?.id==target.state.id){session=null;page="historico"};delete=null }}){Text("Excluir partida")}},dismissButton={TextButton(onClick={delete=null}){Text("Cancelar")}}) }

}

internal fun atomicExport(path:Path,text:String) {
    val temp=Files.createTempFile(path.toAbsolutePath().parent,".solo-trainer-",".tmp")
    try {Files.writeString(temp,text);try{Files.move(temp,path,java.nio.file.StandardCopyOption.ATOMIC_MOVE,java.nio.file.StandardCopyOption.REPLACE_EXISTING)}catch(e:java.nio.file.AtomicMoveNotSupportedException){Files.move(temp,path,java.nio.file.StandardCopyOption.REPLACE_EXISTING)}}finally{Files.deleteIfExists(temp)}
}

@Composable internal fun Artwork(id:CardId,height:Int=95,onClick:()->Unit) {
    val path=remember(id){DesktopGameData.artworkPath(id)}
    var picture by remember(path){mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)}
    LaunchedEffect(path){picture=withContext(Dispatchers.IO){path?.let{runCatching{DesktopGameData.stream(it).use { input->SkiaImage.makeFromEncoded(input.readBytes()).toComposeImageBitmap() }}.getOrNull()}}}
    picture?.let { Image(it,contentDescription="Carta em português ${id.setCode} ${id.number}",filterQuality=androidx.compose.ui.graphics.FilterQuality.High,modifier=Modifier.height(height.dp).clickable(onClick=onClick)) }
}

