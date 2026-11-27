package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Windows presentation metadata only: never passed to the engine or BOT. */
@Serializable internal data class DesktopBenchLayout(val human:Map<String,Int> = emptyMap(),val bot:Map<String,Int> = emptyMap()) {
    fun side(side:PlayerId)=if(side==PlayerId.HUMAN)human else bot
    companion object {
        fun initial(state:GameState)=DesktopBenchLayout(
            state.human.bench.mapIndexed{i,p->p.instanceId to i}.toMap(),
            state.bot.bench.mapIndexed{i,p->p.instanceId to i}.toMap())
    }
}
internal fun nextBenchLayout(before:GameState,after:GameState,layout:DesktopBenchLayout):DesktopBenchLayout {
    fun side(side:PlayerId):Map<String,Int> {
        val old=before.board(side);val next=after.board(side);val slots=layout.side(side)
        val ids=next.bench.map{it.instanceId}.toSet()
        val result=slots.filterKeys{it in ids}.toMutableMap()
        // On a swap, the departing Active takes exactly the promoted Pokémon's slot.
        old.active?.instanceId?.takeIf{it in ids && it !in result}?.let{outgoing->
            next.active?.instanceId?.let{slots[it]}?.let{result[outgoing]=it}
        }
        next.bench.forEach{p->if(p.instanceId !in result){
            result[p.instanceId]=generateSequence(0){it+1}.first{it !in result.values}
        }}
        return result
    }
    return DesktopBenchLayout(side(PlayerId.HUMAN),side(PlayerId.BOT))
}
internal class DesktopBenchPositions(private val store:DesktopStore) {
    private val json=Json
    private fun key(state:GameState)="windows-bench-v1:${state.id}:"+DesktopStore.digest(json.encodeToString(state))
    fun read(state:GameState):DesktopBenchLayout {
        val raw=store.preference(key(state),"")
        if(raw.isBlank())return DesktopBenchLayout.initial(state)
        val layout=json.decodeFromString<DesktopBenchLayout>(raw)
        PlayerId.entries.forEach{side->
            val slots=layout.side(side)
            check(slots.keys==state.board(side).bench.map{it.instanceId}.toSet() &&
                slots.values.all{it in 0..59} && slots.values.toSet().size==slots.size){"Posições do Banco inconsistentes; partida preservada."}
        }
        return layout
    }
    fun write(state:GameState,layout:DesktopBenchLayout)=store.preference(key(state),json.encodeToString(layout),true)
}
