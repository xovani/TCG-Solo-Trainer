package br.com.solotrainer.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.solotrainer.R
import br.com.solotrainer.domain.GameResult
import br.com.solotrainer.domain.PlayerId

/** Draws/interruptions without a winner do not count as a defeat, except explicit abandonment. */
internal enum class MatchOutcomeCue { VICTORY, DEFEAT }

internal fun outcomeCue(result: GameResult?): MatchOutcomeCue? = when {
    result == null -> null
    result.abandoned -> MatchOutcomeCue.DEFEAT
    result.winner == PlayerId.HUMAN -> MatchOutcomeCue.VICTORY
    result.winner == PlayerId.BOT -> MatchOutcomeCue.DEFEAT
    else -> null
}

/**
 * Sound effects play once when an in-progress match becomes final. Reopening an
 * already completed session from history does not replay a victory/defeat sound.
 * This is independent of the optional background music setting.
 */
@Composable
internal fun MatchOutcomeSound(sessionId: String?, result: GameResult?, inMatch: Boolean) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var previousResult by remember(sessionId) { mutableStateOf(result) }
    var cue by remember(sessionId) { mutableStateOf<MatchOutcomeCue?>(null) }

    LaunchedEffect(sessionId, result, inMatch) {
        if (inMatch && previousResult == null && result != null) cue = outcomeCue(result)
        previousResult = result
    }

    DisposableEffect(context, lifecycle, cue, inMatch) {
        val current = if (inMatch) cue else null
        if (current == null || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            onDispose { }
        } else {
            val resource = if (current == MatchOutcomeCue.VICTORY) R.raw.som_vitoria else R.raw.som_derrota
            val attributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_GAME)
                .build()
            val player: MediaPlayer? = try {
                MediaPlayer.create(context, resource, attributes, 0)?.apply {
                    isLooping = false
                    setVolume(1f, 1f)
                    setOnCompletionListener { cue = null }
                    setOnErrorListener { _, what, extra ->
                        Log.w("SoloTrainerOutcome", "Audio error $what/$extra")
                        cue = null
                        true
                    }
                    start()
                }
            } catch (error: Exception) {
                Log.w("SoloTrainerOutcome", "Cannot play match outcome", error)
                null
            }
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) cue = null
            }
            lifecycle.addObserver(observer)
            onDispose {
                lifecycle.removeObserver(observer)
                player?.setOnCompletionListener(null)
                player?.setOnErrorListener(null)
                player?.release()
            }
        }
    }
}
