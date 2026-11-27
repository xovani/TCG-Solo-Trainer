package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.solotrainer.data.TrainerPreferences
import kotlin.math.roundToInt

/** Settings are persisted through DataStore; the MP3 files ship inside the APK. */
@Composable
internal fun MusicSettings(
    preferences: TrainerPreferences,
    enabledChanged: (Boolean) -> Unit,
    volumeChanged: (Int) -> Unit
) {
    HorizontalDivider()
    Text("Música da partida", style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary)
    Text("Trilha sonora offline incluída no aplicativo. Durante a partida, as duas músicas tocam em sequência e recomeçam automaticamente.",
        style = MaterialTheme.typography.bodySmall)
    SwitchPreferenceRow("Ativar música durante o jogo", preferences.musicEnabled, enabledChanged)
    var sliderValue by remember(preferences.musicVolume) { mutableFloatStateOf(preferences.musicVolume.toFloat()) }
    Text("Volume da música: " + sliderValue.roundToInt() + "%", style = MaterialTheme.typography.bodyMedium)
    Slider(
        value = sliderValue,
        onValueChange = { sliderValue = it },
        onValueChangeFinished = { volumeChanged(sliderValue.roundToInt()) },
        valueRange = 0f..100f,
        steps = 19,
        modifier = Modifier.fillMaxWidth().testTag("music-volume"),
    )
    Text("Volume inicial: 40%. Pode aumentar ou diminuir de 0% a 100%. A narração do BOT utiliza o volume do TTS do Android.",
        style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun SwitchPreferenceRow(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp),
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = change, modifier = Modifier.testTag("music-enabled"))
    }
}
