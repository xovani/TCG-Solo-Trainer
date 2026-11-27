package br.com.solotrainer.desktop

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Only groups the counter choices that the current rule engine actually enumerates. */
internal data class DesktopCounterChoice(val targetId:String,val options:Map<Int,LegalAction>,val repeatable:Boolean,val remaining:Int) {
    val quantities:List<Int> get()=if(repeatable)(1..remaining).toList() else options.keys.sorted()
    val ids get()=options.values.map{it.id}.toSet()
}
internal fun desktopCounterChoices(state:GameState,actions:List<LegalAction>):List<DesktopCounterChoice> {
    val step=state.effects.firstOrNull() ?: return emptyList()
    if(step.kind !in setOf("training-adrena-target","counters"))return emptyList()
    val repeatable=step.kind=="counters"
    if(repeatable && step.count !in 1..60)return emptyList()
    return actions.filter{(it.action as? GameAction.ResolveEffect)?.let{a->a.targetId!=null && a.cardId==null &&
        (if(repeatable)a.option=="pick" else a.option.toIntOrNull()?.let{it in 1..3}==true)}==true}
        .groupBy{(it.action as GameAction.ResolveEffect).targetId!!}.map{(target,choices)->
            DesktopCounterChoice(target,choices.associateBy{if(repeatable)1 else (it.action as GameAction.ResolveEffect).option.toInt()},repeatable,step.count)
        }
}
internal fun adjustedCounterQuantity(choice:DesktopCounterChoice,current:Int,direction:Int):Int {
    val allowed=choice.quantities
    require(current in allowed)
    val index=(allowed.indexOf(current)+direction.coerceIn(-1,1)).coerceIn(0,allowed.lastIndex)
    return allowed[index]
}
internal fun counterChoiceTitle(state:GameState,choice:DesktopCounterChoice,quantity:Int,name:(CardId)->String):String {
    require(quantity in choice.quantities)
    val target=desktopActionTarget(state,choice.targetId,name) ?: "Pokémon"
    return "${if(choice.repeatable)"Colocar" else "Mover"} $quantity ${if(quantity==1)"marcador" else "marcadores"} (${quantity*10} de dano) ${if(choice.repeatable)"em" else "para"} $target"
}
/** Draft only: changing quantities never executes a rule action. */
internal fun counterDistributionLimit(choices:List<DesktopCounterChoice>):Int =
    if(choices.first().repeatable)choices.first().remaining else choices.maxOf{it.quantities.max()}

internal fun adjustCounterDistribution(choices:List<DesktopCounterChoice>,amounts:Map<String,Int>,targetId:String,direction:Int):Map<String,Int> {
    val choice=choices.singleOrNull{it.targetId==targetId} ?: return amounts
    val current=amounts[targetId] ?: 0
    val allowed=listOf(0)+choice.quantities
    val index=allowed.indexOf(current)
    if(index<0)return amounts
    val value=allowed[(index+direction.coerceIn(-1,1)).coerceIn(0,allowed.lastIndex)]
    val result=(amounts+(targetId to value)).filterValues{it>0}
    if(result.values.sum()>counterDistributionLimit(choices) || !choice.repeatable && result.size>1)return amounts
    return result
}
internal fun validCounterDistribution(choices:List<DesktopCounterChoice>,amounts:Map<String,Int>):Boolean {
    if(choices.isEmpty() || amounts.isEmpty() || amounts.any{(id,n)->choices.none{it.targetId==id && n in it.quantities}})return false
    return if(choices.first().repeatable)amounts.values.sum()==counterDistributionLimit(choices)
        else amounts.size==1
}

@Composable internal fun ColumnScope.DesktopCounterDistribution(state:GameState,choices:List<DesktopCounterChoice>,enabled:Boolean,
    targetName:(String)->String?,canFinishEmpty:Boolean,confirm:(Map<String,Int>)->Unit) {
    var amounts by remember(state){mutableStateOf<Map<String,Int>>(emptyMap())}
    val total=counterDistributionLimit(choices)
    Text("DISTRIBUIÇÃO DE MARCADORES",color=tablePurple,style=MaterialTheme.typography.titleMedium)
    Text("Selecionados: ${amounts.values.sum()}/$total marcadores • ${amounts.values.sum()*10} de dano")
    Text(if(choices.first().repeatable)"Distribua todos os marcadores entre os alvos e confirme uma única vez."
        else "Mova até $total marcadores para um único Pokémon. Para trocar o alvo, zere a escolha anterior.",style=MaterialTheme.typography.labelSmall)
    if(canFinishEmpty)Text("Sem marcadores selecionados, confirmar conclui sem usar o efeito.",style=MaterialTheme.typography.labelSmall)
    androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        items(choices.size,key={choices[it].targetId}) {index->
            val choice=choices[index]
            val quantity=amounts[choice.targetId] ?: 0
            Column {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text(targetName(choice.targetId) ?: "Pokémon",modifier=Modifier.weight(1f))
                    IconButton(onClick={amounts=adjustCounterDistribution(choices,amounts,choice.targetId,-1)},
                        enabled=enabled && adjustCounterDistribution(choices,amounts,choice.targetId,-1)!=amounts,
                        modifier=Modifier.semantics{contentDescription="Diminuir marcadores de ${targetName(choice.targetId)}"}){Text("−")}
                    Text("$quantity",style=MaterialTheme.typography.titleMedium)
                    IconButton(onClick={amounts=adjustCounterDistribution(choices,amounts,choice.targetId,1)},
                        enabled=enabled && adjustCounterDistribution(choices,amounts,choice.targetId,1)!=amounts,
                        modifier=Modifier.semantics{contentDescription="Aumentar marcadores de ${targetName(choice.targetId)}"}){Text("+")}
                }
                if(quantity>0)Text("$quantity ${if(quantity==1)"marcador" else "marcadores"} • ${quantity*10} de dano",style=MaterialTheme.typography.labelSmall,color=tablePurple)
                val step=state.effects.first()
                val target=RulesSupport.inPlay(state.otherBoard(step.player)).firstOrNull{it.instanceId==choice.targetId}
                if(target!=null && RulesSupport.protectedFromCounters(state,step.player.opponent(),target,attack=choice.repeatable))
                    Text("A proteção impede os marcadores deste efeito.",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
                HorizontalDivider()
            }
        }
    }
    TextButton(onClick={amounts=emptyMap()},enabled=enabled && amounts.isNotEmpty()){Text("Limpar distribuição")}
    Button(onClick={confirm(amounts.toMap())},enabled=enabled && (validCounterDistribution(choices,amounts) || canFinishEmpty && amounts.isEmpty()),modifier=Modifier.fillMaxWidth()) {
        Text("Confirmar distribuição")
    }
}
