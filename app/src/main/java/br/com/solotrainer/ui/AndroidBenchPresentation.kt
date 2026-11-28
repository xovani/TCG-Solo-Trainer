package br.com.solotrainer.ui

import androidx.compose.runtime.staticCompositionLocalOf
import br.com.solotrainer.data.AndroidBenchLayout
import br.com.solotrainer.domain.*

internal val LocalAndroidBenchLayout=staticCompositionLocalOf<AndroidBenchLayout?>{null}
internal fun effectiveBenchLayout(s:GameState,layout:AndroidBenchLayout?)=layout?.takeIf{it.valid(s)} ?: AndroidBenchLayout.initial(s)
internal fun physicalActionInstruction(s:GameState,a:GameAction,text:String,layout:AndroidBenchLayout?):String {
    val id=when(a){
        is GameAction.ReportEnergy->a.pokemonId;is GameAction.AttachEnergy->a.pokemonId
        is GameAction.ReportAttachEnergy->a.pokemonId;is GameAction.Evolve->a.pokemonId
        is GameAction.UseAbility->a.pokemonId;is GameAction.Promote->a.pokemonId
        is GameAction.Retreat->a.pokemonId;is GameAction.PlayTrainer->a.targetId
        is GameAction.ResolveEffect->a.targetId;else->null
    }
    return physicalTargetInstruction(s,id,text,layout)
}
internal fun physicalTargetInstruction(s:GameState,id:String?,text:String,layout:AndroidBenchLayout?):String {
    if(id==null)return text
    val owner=PlayerId.entries.firstOrNull{p->s.board(p).bench.any{it.instanceId==id}} ?: return text
    val index=s.board(owner).bench.indexOfFirst{it.instanceId==id}
    return text.replace(Regex("Banco "+(index+1)+"(?![0-9])"),effectiveBenchLayout(s,layout).position(s,owner,id))
}

internal fun physicalDecisionInstruction(pending:PendingDecision,layout:AndroidBenchLayout?):String {
    val s=pending.state
    if(pending.counterAllocation.isEmpty())return physicalActionInstruction(s,pending.action.action,pending.action.instruction,layout)
    val owner=s.effects.first().player.opponent()
    val positions=effectiveBenchLayout(s,layout)
    return "Distribua os marcadores: "+pending.counterAllocation.entries.joinToString{(id,amount)->
        val pokemon=s.board(owner).bench.first{it.instanceId==id}
        "$amount em ${s.cardLookup.label(pokemon.cardId)} (${positions.position(s,owner,id)})"
    }
}

/** UI-only intent. The selected basic is still validated by the rules engine. */
internal val LocalEmptyHumanBenchTap=staticCompositionLocalOf<((Int)->Unit)?>{null}
@androidx.compose.runtime.Composable
internal fun emptyBenchAction(player:PlayerId,state:GameState,slot:Int):(() -> Unit)? {
    val callback=LocalEmptyHumanBenchTap.current
    val enabled=player==PlayerId.HUMAN && state.actingPlayer==PlayerId.HUMAN && state.result==null &&
        slot in 0 until RulesSupport.benchLimit(state,player) && callback!=null
    return if(enabled) {{callback!!(slot)}} else null
}
