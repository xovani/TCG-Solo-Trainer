package br.com.solotrainer.desktop
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import br.com.solotrainer.domain.*
import kotlinx.coroutines.delay

@Composable internal fun DesktopMatchClock(session:TrainingSession,model:DesktopMatch) {
    var tick by remember(session.state.id){mutableLongStateOf(0L)}
    LaunchedEffect(session.state.id){while(true){delay(1000);tick++}}
    @Suppress("UNUSED_VARIABLE") val refresh=tick
    val clock=model.clockPreview(session)
    var info by remember{mutableStateOf(false)}
    TextButton(onClick={info=true}){Column(horizontalAlignment=Alignment.CenterHorizontally){
        Text(if(clock.remainingMillis==0L)"Tempo esgotado" else "⏱ "+MatchClock.format(clock.remainingMillis),color=tablePurple)
        Text(MatchClockRuntime.previousLabel(clock),style=MaterialTheme.typography.labelSmall)
    }}
    if(info)AlertDialog(onDismissRequest={info=false},title={Text("Cronômetro do treino")},
        text={Text("50 minutos regressivos, sem encerrar automaticamente a partida. Pausa fora da mesa, ao perder o foco da janela e durante o resumo Ciente. BOT Virtual usa estimativas por ação; conta o maior tempo entre real e estimado por turno, sem atrasar as jogadas. Desfazer não devolve tempo. Partidas antigas começam ao abrir nesta versão.")},
        confirmButton={TextButton(onClick={info=false}){Text("Entendi")}})
}
