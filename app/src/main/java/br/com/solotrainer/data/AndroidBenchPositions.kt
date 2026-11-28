package br.com.solotrainer.data

import br.com.solotrainer.domain.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.security.MessageDigest

/** Android presentation metadata; no placeholders or changes to the motor's compact lists. */
@Serializable data class AndroidBenchLayout(val human:Map<String,Int> = emptyMap(),val bot:Map<String,Int> = emptyMap()) {
    fun side(p:PlayerId)=if(p==PlayerId.HUMAN)human else bot
    fun slots(s:GameState,p:PlayerId):List<PokemonInPlay?> {
        val positions=side(p);val occupied=s.board(p).bench.associateBy{positions[it.instanceId] ?: s.board(p).bench.indexOf(it)}
        return List(maxOf(RulesSupport.benchLimit(s,p),(occupied.keys.maxOrNull() ?: -1)+1)){occupied[it]}
    }
    fun position(s:GameState,p:PlayerId,id:String):String=if(s.board(p).active?.instanceId==id)"Ativo" else "Banco ${((side(p)[id] ?: s.board(p).bench.indexOfFirst{it.instanceId==id})+1)}"
    fun valid(s:GameState)=PlayerId.entries.all{p->val slots=side(p);slots.keys==s.board(p).bench.map{it.instanceId}.toSet() && slots.values.all{it in 0..59} && slots.values.distinct().size==slots.size}
    companion object {
        fun initial(s:GameState)=AndroidBenchLayout(s.human.bench.mapIndexed{i,p->p.instanceId to i}.toMap(),s.bot.bench.mapIndexed{i,p->p.instanceId to i}.toMap())
    }
}
fun nextAndroidBenchLayout(before:GameState,after:GameState,layout:AndroidBenchLayout):AndroidBenchLayout {
    fun side(p:PlayerId):Map<String,Int> {
        val old=before.board(p);val board=after.board(p);val slots=layout.side(p)
        val ids=board.bench.map{it.instanceId}.toSet();val result=slots.filterKeys{it in ids}.toMutableMap()
        old.active?.instanceId?.takeIf{it in ids && it !in result}?.let{id->board.active?.instanceId?.let{slots[it]}?.let{result[id]=it}}
        board.bench.forEach{if(it.instanceId !in result)result[it.instanceId]=generateSequence(0){n->n+1}.first{n->n !in result.values}}
        return result
    }
    return AndroidBenchLayout(side(PlayerId.HUMAN),side(PlayerId.BOT))
}
/** Kept in the same Room session row so state and layout are committed atomically. No schema change. */
internal object AndroidBenchPersistence {
    const val KEY="androidBenchPositionsV1"
    private val json=Json{ignoreUnknownKeys=true}
    fun key(s:GameState)=MessageDigest.getInstance("SHA-256").digest(json.encodeToString(listOf(s.id,s.events.lastOrNull()?.id.orEmpty(),s.turn.number.toString())+PlayerId.entries.flatMap{p->listOf(s.board(p).active?.instanceId.orEmpty())+s.board(p).bench.map{it.instanceId}}).toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
    fun read(raw:String):Map<String,AndroidBenchLayout> {
        val element=json.parseToJsonElement(raw).jsonObject[KEY] ?: return emptyMap()
        return json.decodeFromJsonElement(element)
    }
    fun layouts(session:TrainingSession,previous:TrainingSession?,known:Map<String,AndroidBenchLayout>):Map<String,AndroidBenchLayout> {
        val result=linkedMapOf<String,AndroidBenchLayout>();var before:GameState?=null;var layout:AndroidBenchLayout?=null
        val priorStates=previous?.let{it.undo+it.state}.orEmpty()
        (session.undo+session.state).forEach{s->
            val digest=key(s)
            // Undo keeps the audit trail: match the restored snapshot without comparing event text.
            val restored=if(digest !in known)priorStates.asReversed().firstOrNull{it.copy(events=emptyList())==s.copy(events=emptyList())}?.let{known[key(it)]} else null
            val current=known[digest]?.takeIf{it.valid(s)} ?: restored?.takeIf{it.valid(s)} ?:
                if(before!=null && layout!=null)nextAndroidBenchLayout(before!!,s,layout!!) else AndroidBenchLayout.initial(s)
            check(current.valid(s)){"Posições do Banco inconsistentes; partida preservada."}
            result[digest]=current;before=s;layout=current
        }
        return result
    }
    fun encode(session:TrainingSession,layouts:Map<String,AndroidBenchLayout>):String {
        val root=json.encodeToJsonElement(session).jsonObject
        return JsonObject(root+ (KEY to json.encodeToJsonElement(layouts))).toString()
    }
}
