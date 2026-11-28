package br.com.solotrainer.ui
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.com.solotrainer.domain.*
@Composable internal fun SeriesEndControls(s:TrainingSession,busy:Boolean,model:TrainerViewModel) {
 Text(MatchSeriesRules.resultLabel(s),style=MaterialTheme.typography.labelLarge)
 s.state.result?.let{Text(it.reason,style=MaterialTheme.typography.bodySmall)}
 LocalMatchWorkspace.current?.let{workspace->OutlinedButton(onClick=workspace::showTools){Text("Mais · histórico e controles")}}
 if(MatchSeriesRules.canContinue(s))Button(onClick=model::prepareNextSeriesGame,enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Preparar próxima partida da MD3")}
 s.matchSeries?.nextSessionId?.let{id->Button(onClick={model.openSession(id)},enabled=!busy){Text("Abrir próxima partida da MD3")}}
}
