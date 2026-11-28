package br.com.solotrainer.desktop
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun DesktopMatchClock(session:TrainingSession,model:DesktopMatch,checkTime:()->Unit={}) {
    var tick by remember(session.state.id){mutableLongStateOf(0L)}
    LaunchedEffect(session.state.id){while(true){delay(1000);tick++}}
    @Suppress("UNUSED_VARIABLE") val refresh=tick
    val clock=model.clockPreview(session)
    LaunchedEffect(tick,session.matchSeries){if(MatchSeriesRules.deadlineReached(session,clock))checkTime()}
    var info by remember{mutableStateOf(false)}
    TextButton(onClick={info=true}){Column(horizontalAlignment=Alignment.CenterHorizontally){
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(MatchSeriesRules.clockLabel(session,clock),color=tablePurple)
            session.matchSeries?.let{series->Text(if(series.format==MatchFormat.MD3)series.score else "MD1 · 30 minutos",style=MaterialTheme.typography.labelSmall)}
        }
        Text(MatchClockRuntime.previousLabel(clock),style=MaterialTheme.typography.labelSmall)
    }}
    if(info)AlertDialog(onDismissRequest={info=false},title={Text("Cronômetro do treino")},
        text={Text("MD1:30 minutos; MD3:50 minutos para a série, até duas vitórias ou três partidas. MD1 encerra ao zerar, sem turnos extras. Somente MD3: ao zerar, turno atual0 e três extras, com limite de mais10min. Se continuar sem vencedor, ganha a partida quem conquistou mais Prêmios; igualdade é empate. Pausa fora da mesa, ao perder o foco da janela e durante o resumo Ciente. BOT Virtual usa estimativas por ação; conta o maior tempo entre real e estimado por turno, sem atrasar as jogadas. Desfazer não devolve tempo. Partidas antigas começam ao abrir nesta versão.")},
        confirmButton={TextButton(onClick={info=false}){Text("Entendi")}})
}
