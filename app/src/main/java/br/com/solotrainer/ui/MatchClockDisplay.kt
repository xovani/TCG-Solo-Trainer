package br.com.solotrainer.ui

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.solotrainer.domain.*
import kotlinx.coroutines.delay

@Composable internal fun MatchClockBinding(model:TrainerViewModel,id:String) {
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    DisposableEffect(model,id,lifecycle) {
        val observer=LifecycleEventObserver{_,event->
            if(event==Lifecycle.Event.ON_RESUME)model.setMatchClockVisible(true)
            if(event==Lifecycle.Event.ON_PAUSE)model.setMatchClockVisible(false)
        }
        lifecycle.addObserver(observer)
        model.setMatchClockVisible(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        onDispose{lifecycle.removeObserver(observer);model.setMatchClockVisible(false)}
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun MatchClockDisplay(session:TrainingSession,checkTime:()->Unit={},preview:()->MatchClock) {
    var tick by remember(session.state.id){mutableLongStateOf(0L)}
    LaunchedEffect(session.state.id){while(true){delay(1000);tick++}}
    @Suppress("UNUSED_VARIABLE") val refresh=tick
    val time=preview()
    LaunchedEffect(tick,session.matchSeries){if(MatchSeriesRules.deadlineReached(session,time))checkTime()}
    var explanation by remember{mutableStateOf(false)}
    TextButton(onClick={explanation=true},modifier=Modifier.testTag("match-clock")) {
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text(MatchSeriesRules.clockLabel(session,time),style=MaterialTheme.typography.titleSmall,
                    color=if(time.remainingMillis==0L)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                session.matchSeries?.let{series->Text(if(series.format==MatchFormat.MD3)series.score else "MD1 · 30 minutos",style=MaterialTheme.typography.labelSmall)}
            }
            Text(MatchClockRuntime.previousLabel(time),style=MaterialTheme.typography.labelSmall,maxLines=2)
        }
    }
    if(explanation)AlertDialog(onDismissRequest={explanation=false},title={Text("Cronômetro do treino")},
        text={Text("""${session.matchSeries?.format?.label ?: "Treino anterior · 50 minutos"}. O tempo pausa fora da mesa e no resumo Ciente.

MD1: ao zerar os 30 minutos, vence quem conquistou mais Prêmios; igualdade é empate. Não há prorrogação.

Somente na MD3: ao zerar, o turno em andamento é o turno 0. Seguem três turnos extras com limite de mais 10 minutos. Sem vencedor até lá, compara-se quem conquistou mais Prêmios na partida atual; igualdade é empate. MD3 compartilha os 50 minutos entre as partidas, até duas vitórias ou três partidas.

BOT Virtual mantém o tempo estimado, sem atrasar jogadas; desfazer não devolve tempo. Partidas antigas sem formato preservam o relógio anterior, apenas com aviso.""")},
        confirmButton={TextButton(onClick={explanation=false}){Text("Entendi")}})
}
