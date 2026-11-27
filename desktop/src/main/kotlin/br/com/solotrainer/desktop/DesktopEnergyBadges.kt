package br.com.solotrainer.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.solotrainer.domain.*

/** Same presentation as Android EnergyTypeBadges; counts cards, never provided energy units. */
internal fun attachedEnergyCounts(state:GameState,pokemon:PokemonInPlay):Map<EnergyType?,Int> =
    pokemon.energies.groupingBy { state.cardLookup.find(it.cardId)?.energyType ?: RulesSupport.energyType(it,state.cardLookup) }
        .eachCount().toSortedMap(compareBy{it?.ordinal ?: Int.MAX_VALUE})

internal fun desktopEnergyBadge(type:EnergyType?):Triple<String,Color,String> = when(type) {
    EnergyType.GRASS -> Triple("♣",Color(0xFF2E7D32),"Planta")
    EnergyType.FIRE -> Triple("✦",Color(0xFFE65100),"Fogo")
    EnergyType.WATER -> Triple("≈",Color(0xFF1565C0),"Água")
    EnergyType.LIGHTNING -> Triple("ϟ",Color(0xFFFDD835),"Elétrica")
    EnergyType.PSYCHIC -> Triple("◉",Color(0xFF8E24AA),"Psíquica")
    EnergyType.FIGHTING -> Triple("✊",Color(0xFFA45E36),"Lutador")
    EnergyType.DARKNESS -> Triple("☾",Color(0xFF37474F),"Sombria")
    EnergyType.METAL -> Triple("⚙",Color(0xFF607D8B),"Metálica")
    EnergyType.FAIRY -> Triple("✿",Color(0xFFEC407A),"Fada")
    EnergyType.COLORLESS -> Triple("◇",Color(0xFFCFD8DC),"Incolor")
    EnergyType.DRAGON -> Triple("◈",Color(0xFF9E7A25),"Dragão")
    null -> Triple("?",Color(0xFF757575),"Especial / não identificada")
}

internal enum class EnergyMarkKind { BASIC, SPECIAL, UNKNOWN }
internal data class EnergyMark(val kind:EnergyMarkKind,val type:EnergyType?,val cardId:CardId?=null,val rocket:Boolean=false)

internal fun attachedEnergyMarks(state:GameState,pokemon:PokemonInPlay):Map<EnergyMark,Int> = pokemon.energies.groupingBy { attached ->
    val card=state.cardLookup.find(attached.cardId)
    when {
        card?.category!=CardCategory.ENERGY || card.copyLimit==null -> EnergyMark(EnergyMarkKind.UNKNOWN,null,attached.cardId)
        card.copyLimit==60 && card.energyType!=null -> EnergyMark(EnergyMarkKind.BASIC,card.energyType)
        card.copyLimit!=60 -> EnergyMark(EnergyMarkKind.SPECIAL,card.energyType,card.id,card.effect=="rocket-energy")
        else -> EnergyMark(EnergyMarkKind.UNKNOWN,null,attached.cardId)
    }
}.eachCount()

internal fun desktopEnergyMark(mark:EnergyMark):Triple<String,Color,String> = when(mark.kind) {
    EnergyMarkKind.BASIC -> desktopEnergyBadge(mark.type)
    EnergyMarkKind.SPECIAL -> if(mark.rocket)Triple("R",Color(0xFFB71C1C),"Energia especial da Equipe Rocket")
        else Triple("★",Color(0xFF7B1FA2),"Energia especial")
    EnergyMarkKind.UNKNOWN -> Triple("?",Color(0xFF757575),"Energia não identificada")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun DesktopEnergyBadges(state:GameState,pokemon:PokemonInPlay,small:Boolean=false,
    name:(CardId)->String={state.cardLookup.label(it)},onCard:((CardId)->Unit)?=null) {
    val rowHeight=if(small)16.dp else 22.dp
    val iconSize=if(small)13.dp else 17.dp
    val textStyle=MaterialTheme.typography.labelSmall.copy(fontSize=if(small)10.sp else 12.sp)
    Row(Modifier.fillMaxWidth().height(rowHeight).horizontalScroll(rememberScrollState()),
        horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically) {
        if(pokemon.energies.isEmpty())Text("Sem Energia",style=textStyle)
        attachedEnergyMarks(state,pokemon).forEach{(mark,count)->
            val(symbol,color,label)=desktopEnergyMark(mark)
            val description=label+mark.cardId?.let{" · "+name(it)+" · ${it.setCode} ${it.number}"}.orEmpty()+" · $count carta(s) anexada(s)"
            TooltipArea(tooltip={Surface(shape=MaterialTheme.shapes.small,tonalElevation=8.dp){
                Text(description,Modifier.padding(8.dp),style=MaterialTheme.typography.bodySmall)
            }}) {
                Row(Modifier.semantics(mergeDescendants=true){contentDescription=description}
                    .then(if(mark.cardId!=null && onCard!=null)Modifier.clickable(onClickLabel="Ver carta de Energia"){onCard(mark.cardId)} else Modifier),
                    verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(iconSize).background(color,if(mark.kind==EnergyMarkKind.SPECIAL)RoundedCornerShape(4.dp) else CircleShape),contentAlignment=Alignment.Center){
                        Text(symbol,style=textStyle,color=if(mark.kind==EnergyMarkKind.BASIC && (mark.type==EnergyType.LIGHTNING || mark.type==EnergyType.COLORLESS))Color.Black else Color.White)
                    }
                    Text(count.toString(),style=textStyle,fontWeight=FontWeight.Bold,modifier=Modifier.padding(start=2.dp))
                }
            }
        }
    }
}
