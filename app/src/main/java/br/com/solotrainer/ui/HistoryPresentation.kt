package br.com.solotrainer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import br.com.solotrainer.domain.*
import br.com.solotrainer.presentation.EventHistory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable internal fun historyHeading(state:GameState,event:GameEvent):String {
    val format=remember{SimpleDateFormat("dd/MM HH:mm:ss",Locale("pt","BR"))}
    return EventHistory.heading(event,state.turn.startingPlayer,format.format(Date(event.timestampMillis)))
}
