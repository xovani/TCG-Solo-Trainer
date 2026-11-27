package br.com.solotrainer.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Physical reconciliation only; no virtual hidden zones can be edited. */
@Composable internal fun PhysicalBoardEditor(m:DesktopMatch,s:TrainingSession,enabled:Boolean,dismiss:()->Unit,save:(PlayerId,PlayerBoard,List<CardId>?)->Unit) {
    var side by remember {mutableStateOf(PlayerId.HUMAN)}
    var board by remember(side){mutableStateOf(s.state.board(side))}
    var hand by remember(side){mutableStateOf(s.state.botPrivateHand)}
    var handCount by remember(side){mutableStateOf(board.handCount.toString())};var deckCount by remember(side){mutableStateOf(board.knownDeckCount.toString())};var prizes by remember(side){mutableStateOf(board.prizesRemaining.toString())}
    var error by remember {mutableStateOf<String?>(null)}
    val entries=if(side==PlayerId.HUMAN)s.humanDeck.entries else s.botDeck.entries
    val pokemon=entries.filter{it.card.category==CardCategory.POKEMON}.map{it.card.id}
    val all=entries.map{it.card.id}
    fun changeSlot(index:Int,p:PokemonInPlay?) { board=if(index<0)board.copy(active=p) else board.copy(bench=board.bench.mapIndexedNotNull{i,old->if(i==index)p else old}) }
    AlertDialog(onDismissRequest=dismiss,modifier=Modifier.width(740.dp),title={Text("Conferir mesa física")},text={Column(Modifier.heightIn(max=600.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Choice("Lado da mesa",PlayerId.entries,side,enabled,{if(it==PlayerId.HUMAN)"Jogador" else "BOT"}){side=it}
        Text("A correção precisa manter 60 cartas. Informe a contagem real e todos os anexos; não é execução automática de efeitos.")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(handCount,{handCount=it},label={Text("Mão")},modifier=Modifier.weight(1f));OutlinedTextField(deckCount,{deckCount=it},label={Text("Baralho")},modifier=Modifier.weight(1f));OutlinedTextField(prizes,{prizes=it},label={Text("Prêmios")},modifier=Modifier.weight(1f))}
        (listOf(-1 to board.active)+board.bench.mapIndexed{i,p->i to p}).forEach{(index,p)->
            Text(if(index<0)"Ativo" else "Banco ${nextBenchLayout(s.state,s.state.withBoard(side,board),m.benchLayout(s.state)).side(side).getValue(p!!.instanceId)+1}")
            Choice("Pokémon",pokemon,p?.cardId,enabled,m::name){id->val c=entries.first{catalogKey(it.card.id)==catalogKey(id)}.card
                val next=if(p==null)PokemonInPlay(java.util.UUID.randomUUID().toString(),id,s.state.turn.number) else p.copy(cardId=id,evolutionStack=if(c.evolvesFrom==s.state.cardLookup.find(p.cardId)?.identityName)p.evolutionStack+p.cardId else p.evolutionStack)
                changeSlot(index,next)
            }
            if(p!=null){
                var damage by remember(p.instanceId,p.damage){mutableStateOf(p.damage.toString())}
                OutlinedTextField(damage,{damage=it;it.toIntOrNull()?.takeIf{n->n in 0..10000}?.let{n->changeSlot(index,p.copy(damage=n))}},label={Text("Dano")})
                Text("Evoluções abaixo: "+p.evolutionStack.joinToString{m.name(it)})
                AttachmentEditor("Energias",entries.filter{it.card.energyType!=null}.map{it.card.id},p.energies.map{it.cardId},m,enabled){cards->changeSlot(index,p.copy(energies=cards.mapIndexed{i,id->AttachedEnergy(p.instanceId+"-energy-$i",id)}))}
                Choice("Ferramenta",listOf<CardId?>(null)+entries.filter{it.card.trainerKind=="Tool"}.map{it.card.id},p.tool,enabled,{it?.let(m::name) ?: "Nenhuma"}){changeSlot(index,p.copy(tool=it))}
                SpecialCondition.entries.forEach{condition->Row{Checkbox(condition in p.conditions,{on->val rotations=setOf(SpecialCondition.ASLEEP,SpecialCondition.CONFUSED,SpecialCondition.PARALYZED);val set=if(on)(if(condition in rotations)p.conditions-rotations else p.conditions)+condition else p.conditions-condition;changeSlot(index,p.copy(conditions=set))},enabled=enabled);Text(RulesSupport.conditionName(condition))}}
                TextButton(onClick={changeSlot(index,null)}){Text("Remover desta posição • confira o destino nas contagens")}
            }
            HorizontalDivider()
        }
        Button(enabled=enabled && board.bench.size<5,onClick={val id=pokemon.firstOrNull() ?: return@Button;board=board.copy(bench=board.bench+PokemonInPlay(java.util.UUID.randomUUID().toString(),id,s.state.turn.number))}){Text("Adicionar posição no Banco")}
        AttachmentEditor("Descarte",all,board.discard,m,enabled){board=board.copy(discard=it)}
        AttachmentEditor("Zona Perdida",all,board.lostZone,m,enabled){board=board.copy(lostZone=it)}
        if(side==PlayerId.BOT)AttachmentEditor("Mão do BOT",all,hand,m,enabled){hand=it;handCount=it.size.toString()}
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    }},confirmButton={Button(enabled=enabled,onClick={try {
        val corrected=board.copy(handCount=handCount.toInt(),knownDeckCount=deckCount.toInt(),prizesRemaining=prizes.toInt())
        val next=PhysicalTraining.updateBoard(s.state,side,corrected,hand.takeIf{side==PlayerId.BOT})
        PlayerId.entries.forEach{CardAccounting.requireComplete(next,it)}
        save(side,corrected,hand.takeIf{side==PlayerId.BOT})
    }catch(e:Exception){error=e.message ?: "Quantidades inválidas."}}){Text("Confirmar correção")}},dismissButton={TextButton(onClick=dismiss){Text("Cancelar")}})
}
@Composable private fun AttachmentEditor(label:String,options:List<CardId>,cards:List<CardId>,m:DesktopMatch,enabled:Boolean,update:(List<CardId>)->Unit) {
    var chosen by remember(options){mutableStateOf<CardId?>(null)}
    Choice("$label • ${cards.size}",options,chosen,enabled,m::name){chosen=it}
    TextButton(enabled=enabled && chosen!=null && cards.size<60,onClick={update(cards+chosen!!)}){Text("Adicionar em $label")}
    cards.forEachIndexed{i,id->TextButton(enabled=enabled,onClick={update(cards.filterIndexed{j,_->i!=j})}){Text(m.name(id)+" • remover")}}
}
