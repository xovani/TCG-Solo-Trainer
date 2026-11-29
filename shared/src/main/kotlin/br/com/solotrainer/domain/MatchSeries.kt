package br.com.solotrainer.domain

import kotlinx.serialization.Serializable

@Serializable enum class MatchFormat(val label:String,val minutes:Int) { MD1("MD1 · 30 minutos",30), MD3("MD3 · 50 minutos",50) }
@Serializable data class SeriesGame(val sessionId:String,val winner:PlayerId?,val timedOut:Boolean=false)
@Serializable data class MatchSeries(val id:String,val format:MatchFormat,val gameNumber:Int=1,
    val games:List<SeriesGame> = emptyList(),val nextSessionId:String?=null,val timedOut:Boolean=false,
    val overtimeStartMillis:Long?=null,val overtimeStartTurn:Int?=null,val abandoned:Boolean=false) {
    val humanWins get()=games.count{it.winner==PlayerId.HUMAN}
    val botWins get()=games.count{it.winner==PlayerId.BOT}
    val complete get()=format==MatchFormat.MD1 && games.isNotEmpty() || humanWins>=2 || botWins>=2 || games.size>=3 || timedOut || abandoned
    val winner get()=if(!complete || abandoned || humanWins==botWins)null else if(humanWins>botWins)PlayerId.HUMAN else PlayerId.BOT
    val score get()="JOGADOR $humanWins X $botWins BOT"
    fun valid()=id.isNotBlank() && id.length<=160 && gameNumber in 1..(if(format==MatchFormat.MD1)1 else 3) &&
        games.size<=gameNumber && games.map{it.sessionId}.distinct().size==games.size && games.all{it.sessionId.isNotBlank() && it.sessionId.length<=160} &&
        (nextSessionId==null || nextSessionId.isNotBlank() && nextSessionId.length<=160) &&
        ((overtimeStartMillis==null && overtimeStartTurn==null) ||
            format==MatchFormat.MD3 && overtimeStartMillis==format.minutes*60_000L && overtimeStartTurn!=null && overtimeStartTurn in 1..100000)
}

/** Requested training format. Prize comparison is a local rule, not an official tournament claim. */
object MatchSeriesRules {
    fun configure(session:TrainingSession,format:MatchFormat)=session.copy(
        botPolicyVersion=2,matchSeries=MatchSeries(session.state.id,format),matchClock=MatchClock.start(session.state).copy(limitMillis=format.minutes*60_000L))
    fun canContinue(s:TrainingSession)=s.state.result!=null && s.botAcknowledgement==null && s.matchSeries?.let{it.format==MatchFormat.MD3 && !it.complete && it.nextSessionId==null}==true && (s.matchClock?.remainingMillis ?: 0)>0
    fun next(source:TrainingSession,fresh:TrainingSession):TrainingSession {
        require(canContinue(source)){"Esta série não permite outra partida."}
        require(source.state.id!=fresh.state.id)
        require(DeckLibrary.fingerprint(source.humanDeck)==DeckLibrary.fingerprint(fresh.humanDeck) && DeckLibrary.fingerprint(source.botDeck)==DeckLibrary.fingerprint(fresh.botDeck)){"Mantenha os mesmos decks durante a MD3."}
        val old=requireNotNull(source.matchSeries);val clock=requireNotNull(source.matchClock)
        return fresh.copy(matchSeries=old.copy(gameNumber=old.gameNumber+1,nextSessionId=null),
            matchClock=MatchClock(fresh.state.turn.number,fresh.state.turn.actor,completedMillis=clock.elapsedMillis,
                previousTurn=TurnDuration(clock.turnNumber,clock.turnPlayer,clock.turnMillis,clock.estimated),limitMillis=clock.limitMillis),
            botPolicyVersion=source.botPolicyVersion,difficulty=source.difficulty,botVirtual=source.botVirtual,botAutopilot=source.botAutopilot,
            botStrategy=source.botStrategy,botDeckHidden=source.botDeckHidden,botVoiceNarration=source.botVoiceNarration,botStepByStep=source.botStepByStep)
    }
    fun deadlineReached(session:TrainingSession,clock:MatchClock):Boolean {
        val series=session.matchSeries ?: return false
        if(session.state.result!=null)return false
        return if(series.overtimeStartMillis==null)clock.remainingMillis==0L
            else clock.elapsedMillis-series.overtimeStartMillis>=600_000L
    }
    fun extraTurn(session:TrainingSession)=session.matchSeries?.overtimeStartTurn?.let{(session.state.turn.number-it).coerceIn(0,3)}
    fun clockLabel(session:TrainingSession,clock:MatchClock):String {
        val series=session.matchSeries
        return if(series?.overtimeStartMillis!=null && session.state.result==null) {
            "Extra ${MatchClock.format((600_000L-(clock.elapsedMillis-series.overtimeStartMillis)).coerceAtLeast(0))} · Turno ${extraTurn(session)}/3"
        } else if(clock.remainingMillis==0L)"Tempo esgotado" else "⏱ "+MatchClock.format(clock.remainingMillis)
    }
    fun reconcile(session:TrainingSession,now:Long,priorTurn:Int=session.state.turn.number):TrainingSession {
        var series=session.matchSeries ?: return session
        var current=session
        val clock=current.matchClock
        if(current.state.result==null && clock?.remainingMillis==0L && series.format==MatchFormat.MD3 && series.overtimeStartMillis==null) {
            series=series.copy(overtimeStartMillis=clock.limitMillis,overtimeStartTurn=priorTurn)
            val event=GameEvent("extra-$now",current.state.turn.number,now,InformationOrigin.ENGINE_VERIFIED,
                "Tempo principal encerrado. Turno $priorTurn é o turno 0; seguem três turnos extras, limitados a mais 10 minutos.")
            current=current.copy(state=current.state.copy(events=current.state.events+event),matchSeries=series,updatedAt=now)
        }
        val endExtras=series.overtimeStartTurn?.let{current.state.turn.number>=it+4}==true
        val endExtraTime=series.overtimeStartMillis?.let{(clock?.elapsedMillis ?: 0)-it>=600_000L}==true
        val endMd1=series.format==MatchFormat.MD1 && clock?.remainingMillis==0L
        if(current.state.result==null && (endMd1 || endExtras || endExtraTime)) {
            val human=6-current.state.human.prizesRemaining
            val bot=6-current.state.bot.prizesRemaining
            val winner=if(human==bot)null else if(human>bot)PlayerId.HUMAN else PlayerId.BOT
            val reason=(if(endMd1)"Tempo de 30 minutos da MD1 encerrado." else if(endExtras)"Três turnos extras concluídos." else "Limite de 10 minutos da prorrogação atingido.")+
                " Prêmios conquistados: JOGADOR $human; BOT $bot. "+
                (if(winner==null)"Empate na partida." else "Vitória de ${if(winner==PlayerId.HUMAN)"JOGADOR" else "BOT"} por Prêmios.")
            val event=GameEvent("time-$now",current.state.turn.number,now,InformationOrigin.ENGINE_VERIFIED,reason)
            current=current.copy(state=current.state.copy(result=GameResult(winner,reason),events=current.state.events+event),
                updatedAt=now,pendingBotChoice=null,botAcknowledgement=null,botTurnNarration=emptyList(),botAutopilotPaused=true)
        }
        val result=current.state.result
        val other=series.games.filterNot{it.sessionId==current.state.id}
        val games=if(result==null)other else other+SeriesGame(current.state.id,result.winner,clock?.remainingMillis==0L)
        return current.copy(matchSeries=series.copy(games=games,timedOut=result!=null && clock?.remainingMillis==0L,
            abandoned=series.abandoned || result?.abandoned==true))
    }
    fun resultLabel(session:TrainingSession):String {
        val series=session.matchSeries ?: return session.state.result?.reason.orEmpty()
        return if(series.complete) {
            val outcome=if(series.abandoned)"Sem vencedor (encerramento manual)" else series.winner?.let{if(it==PlayerId.HUMAN)"JOGADOR venceu" else "BOT venceu"} ?: "Empate"
            "${series.format.name} encerrada · $outcome · ${series.score}"
        } else "Partida ${series.gameNumber} encerrada · ${series.score}"
    }
    fun validate(s:TrainingSession) {
        val series=s.matchSeries ?: return
        require(series.valid()){ "Dados da MD1/MD3 inválidos." }
        require(s.matchClock?.limitMillis==series.format.minutes*60_000L){"Tempo incompatível com o formato."}
        require(series.games.count{it.sessionId==s.state.id}==(if(s.state.result==null)0 else 1)){"Placar não corresponde ao resultado da partida."}
        require(series.games.size==series.gameNumber-(if(s.state.result==null)1 else 0)){"Histórico de partidas incompleto."}
        require(series.id==(series.games.firstOrNull()?.sessionId ?: s.state.id)){"Identificador da série incompatível."}
        require(series.nextSessionId==null || s.state.result!=null){"Continuação antes do término da partida."}
        s.state.result?.let{result->require(series.games.single{it.sessionId==s.state.id}.winner==result.winner){"Vencedor e placar incompatíveis."}}
    }
}
