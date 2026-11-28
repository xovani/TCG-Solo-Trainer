package br.com.solotrainer.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun <T> Choice(label:String,options:List<T>,value:T?,enabled:Boolean=true,name:(T)->String,onChange:(T)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label,style=MaterialTheme.typography.labelLarge)
        OutlinedButton(enabled=enabled && options.isNotEmpty(),onClick={expanded=true},modifier=Modifier.fillMaxWidth()){Text(value?.let(name) ?: "Selecionar")}
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false},modifier=Modifier.heightIn(max=340.dp).widthIn(max=480.dp)) {
            options.forEach { option->DropdownMenuItem(text={Text(name(option))},onClick={expanded=false;onChange(option)}) }
        }
    }
}
internal fun Difficulty.portuguese()=when(this){Difficulty.APPRENTICE->"Aprendiz";Difficulty.INTERMEDIATE->"Intermediário";Difficulty.COMPETITIVE->"Competitivo"}

@Composable internal fun DesktopSetup(m:DesktopMatch,decks:List<Deck>,enabled:Boolean,continuation:TrainingSession?=null,
    start:(Deck,Deck,Difficulty,PlayerId,CardId,List<CardId>,VirtualSessionSetup.Opening?,TrainingMode,Set<Int>,Int,Int,CardId?,List<CardId>,List<CardId>,Boolean,MatchFormat)->Unit) {
    var mode by remember(continuation?.state?.id) {mutableStateOf(if(continuation?.state?.physicalBot!=null)TrainingMode.SOLO_GUIDED else if(continuation?.botVirtual==true)TrainingMode.VIRTUAL else TrainingMode.AUTONOMOUS)}
    var format by remember(continuation?.state?.id){mutableStateOf(continuation?.matchSeries?.format ?: MatchFormat.MD1)}
    var human by remember(continuation?.state?.id) {mutableStateOf(continuation?.humanDeck ?: decks.first())};var bot by remember(continuation?.state?.id) {mutableStateOf(continuation?.botDeck ?: decks.first())}
    val randomOption=remember{Deck(RandomOpponent.OPTION_ID,"Aleatório • surpresa",emptyList())}
    var randomBot by remember{mutableStateOf(false)}
    var level by remember(continuation?.state?.id) {mutableStateOf(continuation?.difficulty ?: Difficulty.INTERMEDIATE)};var first by remember(continuation?.state?.id) {mutableStateOf(continuation?.state?.result?.winner?.opponent() ?: PlayerId.HUMAN)}
    var active by remember(human){mutableStateOf<CardId?>(null)}
    var bench by remember(human){mutableStateOf<List<CardId>>(emptyList())}
    var botActive by remember(bot){mutableStateOf<CardId?>(null)};var botBench by remember(bot){mutableStateOf<List<CardId>>(emptyList())}
    var botHand by remember(bot){mutableStateOf<List<CardId>>(emptyList())}
    var opening by remember(bot,mode){mutableStateOf<VirtualSessionSetup.Opening?>(null)}
    var preparing by remember {mutableStateOf(false)};var seed by remember{mutableStateOf<Long?>(null)}
    var error by remember {mutableStateOf<String?>(null)}
    var mulligans by remember{mutableStateOf("0")};var extra by remember{mutableStateOf("0")}
    val checklist=if(mode==TrainingMode.SOLO_GUIDED)SoloGuidedTraining.checklist else listOf(
        if(randomBot)"O adversário surpresa está preparado; usarei apenas meu deck físico." else if(mode==TrainingMode.VIRTUAL)"Conferi a mesa virtual do BOT; usarei apenas meu deck físico." else VirtualSessionSetup.checklist[0],
        VirtualSessionSetup.checklist[1],if(randomBot)"Verei os Pokémon iniciais ao começar a partida." else if(mode==TrainingMode.VIRTUAL)"Conferi os Pokémon iniciais mostrados pelo aplicativo." else VirtualSessionSetup.checklist[2],VirtualSessionSetup.checklist[3])
    var checked by remember(mode,human,bot,active,bench,opening,botActive,botHand,botBench,first,mulligans,extra){mutableStateOf<Set<Int>>(emptySet())}
    LaunchedEffect(seed) { val number=seed ?: return@LaunchedEffect;preparing=true;error=null
        try {opening=withContext(Dispatchers.Default){m.opening(bot,number)}}catch(e:Exception){error=e.message}finally{preparing=false} }
    Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text("PREPARAR PARTIDA",style=MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){TrainingMode.entries.forEach{option->FilterChip(selected=mode==option,enabled=enabled && continuation==null,onClick={mode=option;if(option!=TrainingMode.VIRTUAL)randomBot=false},label={Text(option.label)})}}
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){MatchFormat.entries.forEach{option->
                FilterChip(selected=format==option,enabled=enabled && continuation==null,onClick={format=option},label={Text(option.label)})}}
            continuation?.let{Text("Próxima partida da MD3 · ${it.matchSeries!!.score}. Decks e dificuldade mantidos.")}
            Choice("Dificuldade",Difficulty.entries,level,enabled && continuation==null,{it.portuguese()}){level=it}
            Choice("Seu deck",decks,human,enabled && continuation==null,{it.name}){human=it}
            Choice("Deck do BOT",if(mode==TrainingMode.SOLO_GUIDED)decks else listOf(randomOption)+decks,if(randomBot)randomOption else bot,enabled && !preparing && continuation==null,{it.name}){choice->
                if(choice.id==RandomOpponent.OPTION_ID){
                    runCatching{RandomOpponent.choose(decks,kotlin.random.Random.nextLong(),m::ready)}.onSuccess{selected->
                        randomBot=true;mode=TrainingMode.VIRTUAL;bot=selected;opening=null;seed=kotlin.random.Random.nextLong()
                    }.onFailure{error=it.message}
                }else{randomBot=false;bot=choice}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){PlayerId.entries.forEach{p->FilterChip(first==p,{first=p},enabled=enabled,label={Text(if(p==PlayerId.HUMAN)"Jogador começa" else "BOT começa")})}}
            val basics=human.entries.filter{it.card.basic}.map{it.card.id}
            Choice("Seu Pokémon Ativo",basics,active,enabled,m::name){active=it}
            BenchSetup("Seu Banco inicial",basics,bench,enabled,m::name){bench=it}
            if(mode!=TrainingMode.SOLO_GUIDED){
                OutlinedTextField(mulligans,{mulligans=it},label={Text("Seus mulligans")},singleLine=true)
                OutlinedTextField(extra,{extra=it},label={Text("Compras de compensação escolhidas")},singleLine=true)
                Text("Mulligans e compensações devem corresponder à preparação física. Não informe sua mão.")
            }else Text("Preparação guiada inicial sem compensações extras: confira 7 cartas e 6 Prêmios por lado. Sua mão permanece privada.")
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            if(mode!=TrainingMode.SOLO_GUIDED){
                Text("Baralho e Prêmios do BOT são geridos pelo aplicativo.")
                Button(enabled=enabled && !preparing && m.ready(bot),onClick={seed=kotlin.random.Random.nextLong()}){Text(if(preparing)"Preparando…" else "Preparar baralho do BOT")}
                opening?.takeIf{randomBot}?.let{o->Text("Adversário surpresa preparado. Campo revelado ao iniciar. Mulligans: ${o.zones.mulligans}.")}
                opening?.takeUnless{randomBot}?.let{o->Text("Mulligans do BOT: ${o.zones.mulligans}");Text("Ativo: "+m.name(o.active));Artwork(o.active,110){};Text("Banco: "+o.bench.joinToString {m.name(it)});Text("Mão e identidades dos Prêmios do BOT ficam ocultas.")}
            }else{
                val botBasics=bot.entries.filter{it.card.basic}.map{it.card.id}
                Choice("Ativo físico do BOT",botBasics,botActive,enabled,m::name){botActive=it}
                BenchSetup("Banco físico do BOT",botBasics,botBench,enabled,m::name){botBench=it}
                Text("Mão restante do BOT: ${botHand.size}/${6-botBench.size}")
                var picked by remember(bot){mutableStateOf<CardId?>(null)}
                Choice("Carta na mão física do BOT",bot.entries.map{it.card.id},picked,enabled,m::name){picked=it}
                Button(enabled=enabled && picked!=null && botHand.size<6-botBench.size,onClick={botHand=botHand+picked!!}){Text("Adicionar à mão do BOT")}
                botHand.forEachIndexed {i,id->TextButton(onClick={botHand=botHand.filterIndexed{j,_->i!=j}}){Text(m.name(id)+" • remover")}}
            }
            error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
            HorizontalDivider()
            checklist.forEachIndexed{i,line->Row {Checkbox(i in checked,{checked=if(it)checked+i else checked-i},enabled=enabled);Text(line,modifier=Modifier.padding(top=10.dp))}}
            val ready=if(mode==TrainingMode.SOLO_GUIDED)botActive!=null && botHand.size==6-botBench.size else opening!=null && m.ready(human) && m.ready(bot)
            Button(enabled=enabled && !preparing && active!=null && ready && checked.size==checklist.size,onClick={
                val hm=mulligans.toIntOrNull();val ex=extra.toIntOrNull()
                if(mode!=TrainingMode.SOLO_GUIDED && (hm==null || ex==null))error="Informe quantidades inteiras de mulligans e compensação."
                else start(human,bot,level,first,active!!,bench,opening,mode,checked,hm ?: 0,ex ?: 0,botActive,botHand,botBench,randomBot,format)
            },modifier=Modifier.fillMaxWidth()){Text("Iniciar partida")}
        }
    }
}
@Composable private fun BenchSetup(label:String,basics:List<CardId>,bench:List<CardId>,enabled:Boolean,name:(CardId)->String,update:(List<CardId>)->Unit) {
    var chosen by remember(basics){mutableStateOf<CardId?>(null)}
    Choice(label,basics,chosen,enabled,name){chosen=it}
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        TextButton(enabled=enabled && chosen!=null && bench.size<5,onClick={update(bench+chosen!!)}){Text("Baixar no Banco")}
        TextButton(enabled=enabled && bench.isNotEmpty(),onClick={update(bench.dropLast(1))}){Text("Remover último")}
    }
    Text(bench.mapIndexed{i,id->"${i+1}: ${name(id)}"}.joinToString("\n").ifEmpty{"Banco vazio"})
}
