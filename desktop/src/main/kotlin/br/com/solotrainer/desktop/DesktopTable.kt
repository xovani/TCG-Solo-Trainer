package br.com.solotrainer.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.rememberDialogState
import br.com.solotrainer.domain.*

internal val tablePurple=Color(0xFFBE94FF)
internal val tableSurface=Color(0xFF21192E)

internal fun visibleTrainers(s:GameState,includePreviousBotTurn:Boolean=false):List<PublicItemPlay> {
    val entries=s.publicTrainerPlays+s.publicItemPlays+s.botDecisionHistory.filter{it.turn==s.turn.number && it.kind=="trainer"}.mapNotNull{record->
        record.cardId?.takeIf{id->s.cardLookup.find(id)?.let{it.category==CardCategory.TRAINER && (it.trainerKind ?: if(it.supporter)"Supporter" else "Item") in setOf("Item","Supporter")}==true}?.let{PublicItemPlay(PlayerId.BOT,s.turn.number,it)}
    }.groupBy{catalogKey(it.cardId)}.values.map{rows->rows.first().copy(quantity=rows.size)}
    return entries.filter{it.turn==s.turn.number || includePreviousBotTurn && it.player==PlayerId.BOT && it.turn==s.turn.number-1}.groupBy{it.player to catalogKey(it.cardId)}.values.map{rows->rows.first().copy(quantity=rows.maxOf{it.quantity})}
}

internal data class TableCardSizes(val active:Int,val bench:Int,val captions:Int,val reserved:Int)
/** Fit the two image rows to the allotted board, never to an unbounded scroll container. */
internal fun tableCardSizes(height:Int,width:Int,bench:List<PokemonInPlay>):TableCardSizes {
    val reserved=if(width>=570)76 else 92
    val captions=if(bench.isEmpty())18 else bench.maxOf{70+(if(it.evolutionStack.isNotEmpty())16 else 0)+(if(it.conditions.isNotEmpty())16 else 0)+(if(it.tool!=null)34 else 0)}
    val images=(height-reserved-captions).coerceAtLeast(0)
    if(bench.isEmpty())return TableCardSizes(images.coerceAtMost(300),0,captions,reserved)
    val active=(images*0.58).toInt().coerceAtMost(260)
    val reserve= (images-active).coerceAtMost(168)
    return TableCardSizes(active,reserve,captions,reserved)
}

@Composable internal fun TableBoard(state:GameState,side:PlayerId,m:DesktopMatch,compact:Boolean,onCard:(CardId)->Unit,modifier:Modifier=Modifier) {
    val board=state.board(side);val counts=CardAccounting.count(state,side)
    Surface(color=tableSurface,shape=RoundedCornerShape(16.dp),modifier=modifier.fillMaxWidth().fillMaxHeight()) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(8.dp)) {
            val sizes=tableCardSizes(maxHeight.value.toInt(),maxWidth.value.toInt(),board.bench)
            Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                    Text(if(side==PlayerId.HUMAN)"JOGADOR" else "BOT",color=tablePurple,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
                    Column(horizontalAlignment=Alignment.End){Text("Cartas na mão: ${counts.hand ?: "?"}",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelLarge);Text("Cartas na mesa: ${counts.table} • total ${counts.total ?: "?"}/60",style=MaterialTheme.typography.labelSmall,color=Color.LightGray)}
                }
                val active=board.active
                if(active!=null)ActiveTile(active,state,m,sizes.active,onCard) else Box(Modifier.height(sizes.active.dp).fillMaxWidth(),contentAlignment=Alignment.Center){Text("Sem Ativo — promoção pendente")}
                HorizontalDivider(color=tablePurple)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    m.benchSlots(state,side).forEachIndexed{index,pokemon->Box(Modifier.weight(1f),contentAlignment=Alignment.TopCenter){pokemon?.let{Column(horizontalAlignment=Alignment.CenterHorizontally){Text("Banco ${index+1}",color=tablePurple,style=MaterialTheme.typography.labelSmall);BenchTile(it,state,m,sizes.bench,onCard)}} ?: Text("Banco ${index+1} • vazio",color=Color.Gray,style=MaterialTheme.typography.labelSmall)}}
                }
                Spacer(Modifier.weight(1f))
                Text("Prêmios ${board.prizesRemaining} • Baralho ${board.knownDeckCount ?: "?"} • Descarte ${board.discard.size} • Zona Perdida ${board.lostZone.size}",style=MaterialTheme.typography.labelSmall,maxLines=2)
            }
        }
    }
}
@Composable private fun ActiveTile(p:PokemonInPlay,state:GameState,m:DesktopMatch,height:Int,onCard:(CardId)->Unit) {
    Row(Modifier.fillMaxWidth().height(height.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(m.name(p.cardId),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleSmall,maxLines=if(height<100)1 else 2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if(height>=100)EvolutionLine(p,m)
            if(height>=110)Text("Dano ${p.damage}",style=MaterialTheme.typography.labelMedium)
            else if(height>=64)Text("Dano ${p.damage}",style=MaterialTheme.typography.labelSmall)
            DesktopEnergyBadges(state,p,small=height<90,name=m::name,onCard=onCard)
        }
        Artwork(p.cardId,height){onCard(p.cardId)}
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.Start,verticalArrangement=Arrangement.spacedBy(4.dp)) {
            if(p.conditions.isNotEmpty())Text(p.conditions.joinToString{RulesSupport.conditionName(it)},color=tablePurple,style=MaterialTheme.typography.labelSmall,maxLines=if(height<120)1 else 2)
            p.tool?.let{id->Artwork(id,minOf(50,(height-if(p.conditions.isNotEmpty())20 else 0).coerceAtLeast(0))){onCard(id)};if(height>=140)Text(m.name(id),style=MaterialTheme.typography.labelSmall,maxLines=2)}
        }
    }
}
@Composable private fun EvolutionLine(p:PokemonInPlay,m:DesktopMatch) {
    if(p.evolutionStack.isNotEmpty())Text("← "+p.evolutionStack.reversed().joinToString{m.name(it)},color=Color.LightGray,style=MaterialTheme.typography.labelSmall,textDecoration=TextDecoration.LineThrough,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
}
@Composable private fun BenchTile(p:PokemonInPlay,state:GameState,m:DesktopMatch,height:Int,onCard:(CardId)->Unit) {
    Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.fillMaxWidth()) {
        Artwork(p.cardId,height){onCard(p.cardId)}
        Text(m.name(p.cardId),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        EvolutionLine(p,m)
        Text("Dano ${p.damage}",style=MaterialTheme.typography.labelSmall,maxLines=1)
        DesktopEnergyBadges(state,p,name=m::name,onCard=onCard)
        if(p.conditions.isNotEmpty())Text(p.conditions.joinToString{RulesSupport.conditionName(it)},color=tablePurple,style=MaterialTheme.typography.labelSmall,maxLines=1)
        p.tool?.let{id->Artwork(id,34){onCard(id)}}
    }
}

@Composable internal fun TrainerLane(session:TrainingSession,m:DesktopMatch,onCard:(CardId)->Unit) {
    val s=session.state
    Surface(color=Color(0xFF17121F),shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxHeight()) {
        Column(Modifier.padding(9.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Text("TREINADORES",color=tablePurple,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelLarge)
            s.stadium?.let{st->
                Text("ESTÁDIO",color=tablePurple,style=MaterialTheme.typography.labelMedium)
                listOfNotNull(st.cardId,st.otherHalf).forEach{id->Artwork(id,155){onCard(id)};Text(m.name(id),style=MaterialTheme.typography.labelMedium)}
                Text(if(st.owner==PlayerId.BOT)"Jogado pelo BOT" else "Jogado por você",style=MaterialTheme.typography.labelSmall)
                HorizontalDivider(color=tablePurple)
            }
            val recent=visibleTrainers(s,session.botAcknowledgement!=null)
            if(recent.isEmpty())Text("Itens e Apoiadores jogados aparecem aqui durante o turno.",style=MaterialTheme.typography.bodySmall,color=Color.LightGray)
            recent.forEach{row->val card=s.cardLookup.find(row.cardId);Text((if(row.player==PlayerId.BOT)"BOT" else "JOGADOR")+" • "+if(card?.supporter==true)"Apoiador" else "Item",color=tablePurple,style=MaterialTheme.typography.labelSmall);Artwork(row.cardId,155){onCard(row.cardId)};Text((if(row.quantity>1)"${row.quantity}× " else "")+m.name(row.cardId),style=MaterialTheme.typography.labelMedium)}
        }
    }
}

@Composable internal fun CardDetailsPopup(m:DesktopMatch,id:CardId,onClose:()->Unit) {
    DialogWindow(onCloseRequest=onClose,title=m.name(id),state=rememberDialogState(width=800.dp,height=900.dp)) {
        Surface(color=Color(0xFF100D16),contentColor=Color.White,modifier=Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(m.name(id),color=tablePurple,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){Artwork(id,580){}}
                    Text("${id.setCode} ${id.number}",modifier=Modifier.align(Alignment.CenterHorizontally),color=Color.LightGray)
                    HorizontalDivider(color=tablePurple)
                    Text(m.details(id),style=MaterialTheme.typography.bodyLarge)
                }
                Button(onClick=onClose,modifier=Modifier.align(Alignment.End)){Text("Fechar")}
            }
        }
    }
}
