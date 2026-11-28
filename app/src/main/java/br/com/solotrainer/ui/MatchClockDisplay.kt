package br.com.solotrainer.ui

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
@Composable internal fun MatchClockDisplay(session:TrainingSession,preview:()->MatchClock) {
    var tick by remember(session.state.id){mutableLongStateOf(0L)}
    LaunchedEffect(session.state.id){while(true){delay(1000);tick++}}
    @Suppress("UNUSED_VARIABLE") val refresh=tick
    val time=preview()
    var explanation by remember{mutableStateOf(false)}
    TextButton(onClick={explanation=true},modifier=Modifier.testTag("match-clock")) {
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Text(if(time.remainingMillis==0L)"Tempo esgotado" else "⏱ "+MatchClock.format(time.remainingMillis),
                style=MaterialTheme.typography.titleSmall,color=if(time.remainingMillis==0L)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            Text(MatchClockRuntime.previousLabel(time),style=MaterialTheme.typography.labelSmall,maxLines=2)
        }
    }
    if(explanation)AlertDialog(onDismissRequest={explanation=false},title={Text("Cronômetro do treino")},
        text={Text("""50 minutos de treino. Pausa ao sair da mesa ou colocar o app em segundo plano. Ao zerar, a partida continua.

BOT Virtual: soma estimativas por jogada, sem atrasar o aplicativo. Por turno é contado o maior valor entre tempo real e estimado, sem somá-los duas vezes.

A leitura do resumo com Ciente fica pausada. Desfazer não devolve tempo. Partidas antigas começam a contar ao abrir nesta versão.""")},
        confirmButton={TextButton(onClick={explanation=false}){Text("Entendi")}})
}
