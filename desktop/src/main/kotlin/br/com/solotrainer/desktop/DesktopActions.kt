package br.com.solotrainer.desktop

import br.com.solotrainer.presentation.BotTurnNarrative
import br.com.solotrainer.presentation.PendingResolutionExplanation

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*
import br.com.solotrainer.presentation.EventHistory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun actionGroup(a:GameAction):String=when(a){is GameAction.Attack->"Ataques";is GameAction.UseAbility->"Habilidades";is GameAction.PlayTrainer->"Treinadores";is GameAction.AttachEnergy,is GameAction.ReportEnergy->"Energias";is GameAction.PlayBasic,is GameAction.ReportPlayBasic,is GameAction.Evolve->"Pokémon";is GameAction.ResolveEffect,is GameAction.RecordPeek->"Resolver";else->"Outras"}
internal fun desktopActionTarget(s:GameState,id:String,name:(CardId)->String,layout:DesktopBenchLayout=DesktopBenchLayout.initial(s)):String? = PlayerId.entries.firstNotNullOfOrNull { side->
        val board=s.board(side)
        RulesSupport.inPlay(board).firstOrNull{it.instanceId==id}?.let{pokemon->
            val position=if(board.active?.instanceId==id)"Ativo" else "Banco ${layout.side(side).getValue(id)+1}"
            val owner=if(side==s.actingPlayer)"" else if(side==PlayerId.BOT)"BOT • " else "Jogador • "
            "${name(pokemon.cardId)} - $owner$position"
        }
    }

internal fun actionTitle(s:GameState,a:LegalAction,m:DesktopMatch):String {
    val action=a.action
    fun target(id:String)=m.target(s,id)
    fun poke(id:String)=target(id) ?: "Pokémon"
    return when(action){
        is GameAction.PlayTrainer->"Jogar "+m.name(requireNotNull(action.cardId))+action.targetId?.let{target(it)?.let{label->" em $label"}}.orEmpty()
        is GameAction.ReportPlayBasic->"Baixar "+m.name(action.revealedCard)
        is GameAction.ReportEnergy->"Ligar ${m.name(action.cardId)} a ${poke(action.pokemonId)}"
        is GameAction.AttachEnergy->"Ligar ${s.botPrivateHand.getOrNull(action.handInstanceId.toIntOrNull() ?: -1)?.let(m::name) ?: "Energia"} a ${poke(action.pokemonId)}"
        is GameAction.Promote->"Promover "+poke(action.pokemonId)+" para Ativo"
        is GameAction.Retreat->"Recuar para "+poke(action.pokemonId)
        is GameAction.Evolve->"Evoluir ${poke(action.pokemonId)} para ${m.name(action.cardId)}"
        is GameAction.UseAbility->"Usar habilidade de "+poke(action.pokemonId)
        is GameAction.Attack->"Atacar com "+poke(action.pokemonId)+" • "+m.text(s.cardLookup.find(s.board(s.actingPlayer).active!!.cardId)?.attacks?.firstOrNull{it.id==action.attackId}?.name ?: action.attackId)
        is GameAction.ResolveEffect->when {
            s.effects.firstOrNull()?.kind=="training-adrena-source" && action.targetId!=null->"Retirar marcadores de "+poke(requireNotNull(action.targetId))
            s.effects.firstOrNull()?.kind in setOf("training-adrena-target","counters") && action.targetId!=null && action.option!="finish"-> {
                val amount=if(s.effects.first().kind=="counters")1 else action.option.toIntOrNull()
                if(amount==null)m.text(a.instruction) else "${if(s.effects.first().kind=="counters")"Colocar" else "Mover"} $amount ${if(amount==1)"marcador" else "marcadores"} (${amount*10} de dano) em ${poke(requireNotNull(action.targetId))}"
            }
            s.effects.firstOrNull()?.kind=="coin"->"Jogar moeda do efeito"
            action.option=="finish"->"Concluir escolhas do efeito"
            action.cardId!=null->(if(s.effects.firstOrNull()?.kind=="discard")"Descartar " else "Escolher ")+m.name(requireNotNull(action.cardId))+action.targetId?.let{target(it)?.let{label->" em $label"}}.orEmpty()
            action.targetId!=null->"Escolher "+poke(requireNotNull(action.targetId))
            else->m.text(a.instruction)
        }
        else->m.text(a.instruction)
    }
}

internal fun toolTargets(state:GameState, selected:LegalAction, actions:List<LegalAction>):List<LegalAction> {
    val play=selected.action as? GameAction.PlayTrainer ?: return emptyList()
    if(play.cardId?.let{state.cardLookup.find(it)?.trainerKind}!="Tool")return emptyList()
    return actions.filter { candidate->
        val action=candidate.action as? GameAction.PlayTrainer
        action!=null && action.cardId==play.cardId && action.handIndex==play.handIndex && action.targetId!=null
    }
}
internal fun actionChoices(state:GameState,actions:List<LegalAction>):List<LegalAction> = actions.distinctBy { candidate->
    val play=candidate.action as? GameAction.PlayTrainer
    if(play?.cardId?.let{state.cardLookup.find(it)?.trainerKind}=="Tool")"tool:${play.cardId}:${play.handIndex}" else candidate.id
}

/** Presentation filters must never hide the next mandatory resolution. */
internal fun desktopResolutionPending(state:GameState):Boolean =
    state.effects.isNotEmpty() || state.pendingManualEffect!=null || state.prizesDue>0 ||
    state.turn.drawPending || state.pendingEffectDraws>0 || !state.humanHandCountKnown ||
    state.board(state.actingPlayer).active==null || state.betweenTurns && state.checkupPending

internal fun desktopVisibleActions(state:GameState,actions:List<LegalAction>,group:String,query:String,
    title:(LegalAction)->String):List<LegalAction> {
    val resolving=desktopResolutionPending(state)
    return actionChoices(state,actions).filter{resolving ||
        (group=="Todas" || actionGroup(it.action)==group) && title(it).contains(query,true)}
}

@Composable internal fun DesktopActions(m:DesktopMatch,s:TrainingSession,enabled:Boolean,human:(String)->Unit,propose:()->Unit,confirm:()->Unit,ack:()->Unit,checkup:()->Unit,
    onCard:(CardId)->Unit,onSpeak:(String)->Unit,
    change:(suspend (DesktopMatch,TrainingSession)->TrainingSession)->Unit,narrationStatus:@Composable ()->Unit={}) {
    var history by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row {TextButton(onClick={history=false}){Text("Ações")};TextButton(onClick={history=true}){Text("Histórico")}}
        if(history){val time=remember{SimpleDateFormat("dd/MM HH:mm:ss",Locale("pt","BR"))};LazyColumn{items(s.state.events.asReversed(),key={it.id}){event->Text(EventHistory.heading(event,s.state.turn.startingPlayer,time.format(Date(event.timestampMillis)))+"\n"+m.text(event.description),modifier=Modifier.padding(vertical=8.dp));HorizontalDivider()}};return}
        s.botAcknowledgement?.let{message->
            Text("RESUMO DO BOT",color=tablePurple,style=MaterialTheme.typography.titleMedium)
            narrationStatus()
            var detailed by remember(message) { mutableStateOf(false) }
            TextButton(onClick={detailed=!detailed}){Text(if(detailed) "Voltar ao resumo" else "Detalhes do registro")}
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){Text(if(detailed) m.text(message) else BotTurnNarrative.format(m.text(message)))}
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(enabled=enabled,onClick={onSpeak(m.text(message))}){Text("Ouvir novamente")};Button(enabled=enabled,onClick=ack,modifier=Modifier.weight(1f)){Text("Ciente")}}
            return
        }
        if(s.state.result!=null){Text("Partida encerrada. Consulte o histórico ou inicie outro treino.");return}
        if(s.state.physicalBot!=null){GuidedActions(m,s,enabled,change);return}
        PendingResolutionExplanation.text(s,m::name)?.let{Text(it,color=tablePurple,style=MaterialTheme.typography.bodyMedium)}
        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Switch(checked=!s.botStepByStep,onCheckedChange={flow->change{model,current->model.setFlow(current,flow)}},enabled=enabled);Text("Turno fluido do BOT",modifier=Modifier.padding(start=8.dp))}
        if(s.botAutopilotPaused)Button(enabled=enabled,onClick={change{model,current->model.setFlow(current,true)}}){Text("Retomar condução do BOT")}
        if(m.checkup(s)){Text("Resolva o Checape Pokémon; moedas necessárias serão sorteadas pelo aplicativo.");Button(enabled=enabled,onClick=checkup){Text("Resolver Checape")};return}
        val reports=m.humanReports(s)
        if(s.state.actingPlayer==PlayerId.BOT && reports.isEmpty()) {
            val pending=s.pendingBotChoice
            if(pending==null){Text("O BOT avalia somente suas cartas e as informações públicas.");Button(enabled=enabled && m.actions(s).isNotEmpty(),onClick=propose,modifier=Modifier.fillMaxWidth()){Text("Próxima decisão do BOT")}}
            else {
                val action=m.actions(s).singleOrNull{it.id==pending.actionId}
                Text(action?.let{actionTitle(s.state,it,m)} ?: "Decisão desatualizada")
                HorizontalDivider(color=MaterialTheme.colorScheme.primary)
                Text(action?.instruction?.let(m::text).orEmpty())
                Button(enabled=enabled && action!=null,onClick=confirm,modifier=Modifier.fillMaxWidth()){Text("Executar jogada do BOT")}
                var explain by remember(pending){mutableStateOf(false)}
                TextButton(onClick={explain=!explain}){Text(if(explain)"Ocultar justificativa" else "Por que esta jogada?")}
                if(explain)Text(m.text(pending.explanation.reason))
            }
            if(m.actions(s).isEmpty())Text("Sem decisão disponível: confira as pendências da mesa e o histórico. Nenhuma regra será inventada.")
            return
        }
        val actions=(m.actions(s)+reports).distinctBy{it.id}.filterNot{it.action==GameAction.EndTurn}
            .distinctBy{if(s.state.effects.firstOrNull()?.kind=="coin")"coin" else it.id}
        val counterChoices=desktopCounterChoices(s.state,actions)
        if(counterChoices.isNotEmpty()) {
            DesktopCounterDistribution(s.state,counterChoices,enabled,{m.target(s.state,it)},actions.any{it.action==GameAction.ResolveEffect(option="finish")}){amounts->
                change{model,current->model.distributeCounters(current,amounts)}
            }
            return
        }
        var group by remember(s.state.id){mutableStateOf("Todas")};var query by remember{mutableStateOf("")}
        var selection by remember(s.state){mutableStateOf<LegalAction?>(null)}
        val resolving=desktopResolutionPending(s.state)
        val visibleActions=desktopVisibleActions(s.state,actions,group,query){actionTitle(s.state,it,m)}
        val targets=selection?.let{toolTargets(s.state,it,actions)}.orEmpty()
        var targetMenu by remember(s.state){mutableStateOf(false)}
        Text("MINHA JOGADA",style=MaterialTheme.typography.titleMedium)
        OutlinedTextField(if(resolving)"" else query,{query=it},enabled=enabled && !resolving,label={Text("Buscar ação ou carta")},singleLine=true,modifier=Modifier.fillMaxWidth())
        if(resolving)Text("Resolução pendente: todas as opções disponíveis estão visíveis. Os filtros voltam ao concluir.",style=MaterialTheme.typography.bodySmall)
        val categories=listOf("Todas","Pokémon","Energias","Treinadores","Habilidades","Ataques","Resolver","Outras")
        val available=actions.map{actionGroup(it.action)}.toSet()
        LaunchedEffect(available){if(group!="Todas" && group !in available)group="Todas"}
        Text("CATEGORIAS",color=tablePurple,style=MaterialTheme.typography.labelLarge)
        categories.chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            row.forEach{category->FilterChip(selected=(if(resolving)"Todas" else group)==category,onClick={group=category;selection=null},enabled=enabled && !resolving && (category=="Todas" || category in available),label={Text(category)},modifier=Modifier.weight(1f))}
        }}
        Text("AÇÕES DISPONÍVEIS",color=tablePurple,style=MaterialTheme.typography.labelLarge)
        selection?.let{chosen->
            Text("Jogar "+m.name(requireNotNull((chosen.action as GameAction.PlayTrainer).cardId)),style=MaterialTheme.typography.titleMedium)
            Text("Aplicar Ferramenta em",style=MaterialTheme.typography.labelLarge,color=tablePurple)
            Box {
                OutlinedButton(enabled=enabled,onClick={targetMenu=true},modifier=Modifier.fillMaxWidth()){Text("Escolher Pokémon")}
                DropdownMenu(expanded=targetMenu,onDismissRequest={targetMenu=false},modifier=Modifier.heightIn(max=240.dp)) {
                    targets.forEach{candidate->DropdownMenuItem(enabled=enabled,text={Text(actionTitle(s.state,candidate,m).substringAfter(" em "))},onClick={targetMenu=false;selection=null;human(candidate.id)})}
                }
            }
            TextButton(enabled=enabled,onClick={selection=null;targetMenu=false}){Text("Voltar às ações")}
        }
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            if(selection==null) {
                items(visibleActions,key={it.id}){a->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                        OutlinedButton(enabled=enabled,onClick={
                            if(toolTargets(s.state,a,actions).isNotEmpty()){selection=a;targetMenu=true}
                            else human(a.id)
                        },modifier=Modifier.weight(1f)) {
                            Text(if(toolTargets(s.state,a,actions).isNotEmpty())"Jogar "+m.name(requireNotNull((a.action as GameAction.PlayTrainer).cardId)) else actionTitle(s.state,a,m))
                        }
                        effectCard(s.state,a.action)?.let{id->TextButton(enabled=enabled,onClick={onCard(id)}){Text("Detalhes")}}
                    }
                }
            }
            else item{effectCard(s.state,selection!!.action)?.let{id->OutlinedButton(onClick={onCard(id)},modifier=Modifier.fillMaxWidth()){Text("Ver carta e detalhes")}}}
        }
        val end=m.actions(s).firstOrNull{it.action==GameAction.EndTurn}
        if(end!=null)Button(enabled=enabled,onClick={human(end.id)},modifier=Modifier.fillMaxWidth()){Text("Encerrar turno")}
        Text("O clique executa a ação. Use Desfazer para corrigir um engano.",style=MaterialTheme.typography.labelSmall)
    }
}
private fun effectCard(s:GameState,a:GameAction):CardId?=when(a){is GameAction.PlayTrainer->a.cardId;is GameAction.ReportEnergy->a.cardId;is GameAction.Evolve->a.cardId;is GameAction.ReportPlayBasic->a.revealedCard;is GameAction.ResolveEffect->a.cardId;is GameAction.UseAbility->RulesSupport.inPlay(s.human).firstOrNull{it.instanceId==a.pokemonId}?.cardId;else->null}

@Composable private fun ColumnScope.GuidedActions(m:DesktopMatch,s:TrainingSession,enabled:Boolean,change:(suspend (DesktopMatch,TrainingSession)->TrainingSession)->Unit) {
    val progress=s.state.physicalBot!!
    var editor by remember{mutableStateOf(false)}
    OutlinedButton(enabled=enabled,onClick={editor=true}){Text("Atualizar mesa e contagens físicas")}
    if(editor)PhysicalBoardEditor(m,s,enabled,{editor=false}){p,b,h->change{model,current->model.guidedBoard(current,p,b,h)};editor=false}
    if(progress.pendingResolution!=null){Text(m.text(requireNotNull(progress.pendingResolution)));Text("Execute fisicamente o efeito e atualize a mesa/contagens antes de confirmar.");Button(enabled=enabled,onClick={change{model,current->model.guidedAcknowledge(current)}}){Text("Fiz os movimentos e conferi")};return}
    if(progress.phase==PhysicalPhase.DRAW){
        if(s.state.turn.actor==PlayerId.HUMAN)Button(enabled=enabled,onClick={change{model,current->model.guidedDraw(current,null)}}){Text("Comprei minha carta física")}
        else{var id by remember(s.state){mutableStateOf<CardId?>(null)};Choice("Carta física comprada pelo BOT",s.botDeck.entries.map{it.card.id},id,enabled,m::name){id=it};Button(enabled=enabled && id!=null,onClick={change{model,current->model.guidedDraw(current,id)}}){Text("Registrar compra")}}
        return
    }
    if(progress.phase==PhysicalPhase.CHECKUP){Text("Resolva condições, nocautes e Prêmios fisicamente e confira a mesa.");Button(enabled=enabled,onClick={change{model,current->model.guidedNext(current)}}){Text("Checape concluído • próximo turno")};return}
    if(s.state.turn.actor==PlayerId.HUMAN){Text("Execute sua vez fisicamente e mantenha a mesa atualizada.");Button(enabled=enabled,onClick={change{model,current->model.guidedEnd(current)}}){Text("Encerrar meu turno físico")};return}
    progress.proposal?.let{p->Text(m.text(p.instruction));Text(m.text(p.reason));Button(enabled=enabled,onClick={change{model,current->model.guidedConfirm(current)}}){Text("Confirmar proposta física")};return}
    var approved by remember(s.state){mutableStateOf<Set<String>>(emptySet())};var obvious by remember(s.state){mutableStateOf<Set<String>>(emptySet())}
    Text("Marque somente opções possíveis nas cartas físicas; Útil dispensa a moeda.")
    LazyColumn(Modifier.weight(1f)){items(m.physicalCandidates(s),key={it.id}){p->Column {Row{Checkbox(p.id in approved,{approved=if(it)approved+p.id else approved-p.id;obvious=obvious.intersect(approved)},enabled=enabled);Text(m.text(p.instruction),modifier=Modifier.weight(1f))};Row{Checkbox(p.id in obvious,{obvious=if(it)obvious+p.id else obvious-p.id},enabled=enabled && p.id in approved);Text("Útil e evidente")}}}}
    Button(enabled=enabled,onClick={change{model,current->model.guidedPropose(current,approved,obvious)}}){Text("Sortear decisão guiada")}
}
