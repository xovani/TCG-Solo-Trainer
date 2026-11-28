package br.com.solotrainer.domain

import kotlinx.serialization.Serializable

@Serializable data class TurnDuration(val number:Int,val player:PlayerId,val millis:Long,val simulated:Boolean=false)
/** Training clock only; never decides legality, victory or BOT strategy. */
@Serializable data class MatchClock(
    val turnNumber:Int,val turnPlayer:PlayerId,
    val completedMillis:Long=0,val turnRealMillis:Long=0,val turnSimulatedMillis:Long=0,
    val previousTurn:TurnDuration?=null,val limitMillis:Long=50*60*1000L
) {
    val turnMillis get()=maxOf(turnRealMillis,turnSimulatedMillis)
    val elapsedMillis get()=completedMillis+turnMillis
    val remainingMillis get()=(limitMillis-elapsedMillis).coerceAtLeast(0)
    val estimated get()=turnSimulatedMillis>turnRealMillis
    fun valid()=turnNumber>0 && completedMillis in 0..365L*24*60*60*1000 && turnRealMillis in 0..365L*24*60*60*1000 && turnSimulatedMillis in 0..365L*24*60*60*1000 &&
        limitMillis in listOf(30*60*1000L,50*60*1000L) && elapsedMillis in 0..365L*24*60*60*1000 &&
        (previousTurn==null || previousTurn.number>0 && previousTurn.millis>=0)
    companion object {
        fun start(s:GameState)=MatchClock(s.turn.number,s.turn.actor)
        fun format(ms:Long):String {val seconds=(ms.coerceAtLeast(0)/1000);return "${seconds/60}:"+(seconds%60).toString().padStart(2,'0')}
    }
}

/** Monotonic foreground intervals. No wall-clock/overnight charge or per-second database writes. */
class MatchClockRuntime(private val nanos:()->Long=System::nanoTime) {
    private var id:String?=null
    private var anchor:Long?=null
    private var pendingNanos=0L
    private fun accumulate(){val now=nanos();anchor?.let{pendingNanos+=(now-it).coerceAtLeast(0)};anchor=anchor?.let{now}}
    fun active(session:TrainingSession,enabled:Boolean) {
        if(id!=session.state.id){id=session.state.id;pendingNanos=0;anchor=null}
        accumulate();anchor=if(enabled && session.state.result==null && session.botAcknowledgement==null)nanos() else null
    }
    fun preview(session:TrainingSession):MatchClock {
        val base=session.matchClock ?: MatchClock.start(session.state)
        val live=if(id==session.state.id)pendingNanos+(anchor?.let{(nanos()-it).coerceAtLeast(0)} ?: 0) else 0
        return base.copy(turnRealMillis=base.turnRealMillis+live/1_000_000)
    }
    fun checkpoint(before:TrainingSession,next:TrainingSession):TrainingSession {
        if(before.state.id!=next.state.id)return next
        val running=preview(before)
        if(id==before.state.id){pendingNanos=0;anchor=anchor?.let{nanos()}}
        val records=next.state.botDecisionHistory
        val old=before.state.botDecisionHistory
        val overlap=(0..minOf(old.size,records.size)).lastOrNull{old.takeLast(it)==records.take(it)} ?: 0
        val extra=if(before.botVirtual && before.state.turn.actor==PlayerId.BOT)
            records.drop(overlap).sumOf{estimatedActionMillis(it.kind)} else 0L
        var clock=running.copy(turnSimulatedMillis=running.turnSimulatedMillis+extra)
        if(next.state.turn.number!=clock.turnNumber || next.state.turn.actor!=clock.turnPlayer) {
            val forward=next.state.turn.number>before.state.turn.number
            clock=MatchClock(next.state.turn.number,next.state.turn.actor,completedMillis=clock.elapsedMillis,
                previousTurn=if(forward)TurnDuration(clock.turnNumber,clock.turnPlayer,clock.turnMillis,clock.estimated)
                    else clock.previousTurn?.takeUnless{it.number==next.state.turn.number},limitMillis=clock.limitMillis)
        }
        return next.copy(matchClock=clock)
    }
    companion object {
        // Explicit estimates, not official tournament timings or a claim of measured human play.
        fun estimatedActionMillis(kind:String):Long=when(kind){
            "basic"->6_000;"evolve"->8_000;"energy"->6_000;"trainer"->18_000
            "ability"->10_000;"attack"->12_000;"retreat"->8_000;"effect"->2_000;else->1_000
        }
        fun previousLabel(clock:MatchClock)=clock.previousTurn?.let{
            "Anterior: ${if(it.player==PlayerId.BOT)"BOT" else "JOGADOR"} ${MatchClock.format(it.millis)}${if(it.simulated)" (estimado)" else ""}"
        } ?: "Anterior: —"
    }
}
