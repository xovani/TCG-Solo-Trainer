package br.com.solotrainer.presentation

import br.com.solotrainer.domain.*

/** Public event metadata only; never looks at hands, deck order or hidden Prizes. */
object EventHistory {
    fun actor(event:GameEvent,startingPlayer:PlayerId):PlayerId {
        event.actor?.let{return it}
        val text=event.description
        val prize=Regex("Prêmio[^\n]*registrado por (BOT|HUMAN|JOGADOR)",RegexOption.IGNORE_CASE).find(text)
        if(prize!=null)return if(prize.groupValues[1].equals("BOT",true))PlayerId.BOT else PlayerId.HUMAN
        if(text.startsWith("Última ação desfeita") || text.startsWith("Partida finalizada manualmente") || text.startsWith("Correção",true))return PlayerId.HUMAN
        if(text.startsWith("BOT virtual preparado"))return PlayerId.BOT
        return if((event.turn.coerceAtLeast(1)-1)%2==0)startingPlayer else startingPlayer.opponent()
    }
    fun label(event:GameEvent,startingPlayer:PlayerId)=if(actor(event,startingPlayer)==PlayerId.BOT)"BOT" else "JOGADOR"
    fun heading(event:GameEvent,startingPlayer:PlayerId,dateAndTime:String)="$dateAndTime · ${label(event,startingPlayer)} · T${event.turn}"
}
