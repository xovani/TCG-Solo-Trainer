package br.com.solotrainer.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.solotrainer.R

/** Music is ducked while the Android TTS is narrating a BOT turn. */
internal object MusicDucking { var voiceIsSpeaking by mutableStateOf(false) }

/** Plays two bundled tracks in sequence, forever, while an active match is on screen. */
@Composable
internal fun MatchBackgroundMusic(active: Boolean, enabled: Boolean, volumePercent: Int) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var playback by remember { mutableStateOf<MatchMusicPlayback?>(null) }

    DisposableEffect(context, lifecycle, active, enabled) {
        if (!active || !enabled) {
            onDispose { }
        } else {
            val music = MatchMusicPlayback(context)
            playback = music
            music.setVolume(volumePercent, MusicDucking.voiceIsSpeaking)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) music.resume()
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> music.resume()
                    Lifecycle.Event.ON_STOP -> music.pause()
                    else -> Unit
                }
            }
            lifecycle.addObserver(observer)
            onDispose {
                lifecycle.removeObserver(observer)
                music.release()
                if (playback === music) playback = null
            }
        }
    }

    val narrationActive = MusicDucking.voiceIsSpeaking
    LaunchedEffect(playback, volumePercent, narrationActive) {
        playback?.setVolume(volumePercent, narrationActive)
    }
}

/** Releases the previous MediaPlayer before opening the next bundled track. */
internal class MatchMusicPlayback(private val context: Context) {
    private val playlist = intArrayOf(R.raw.pokemon_tcg_trainer_music, R.raw.pokemon_funk)
    private var player: MediaPlayer? = null
    private var index = 0
    private var volume = 0.4f
    private var foreground = false
    private var released = false

    fun setVolume(percent: Int, narrationActive: Boolean) {
        // Lower music to 12% of the user-selected music volume while the BOT speaks.
        volume = (percent.coerceIn(0, 100) / 100f) * (if (narrationActive) 0.12f else 1f)
        player?.setVolume(volume, volume)
    }

    fun resume() {
        if (released) return
        foreground = true
        if (player == null) openTrack()
        else try {
            if (player?.isPlaying == false) player?.start()
        } catch (error: IllegalStateException) {
            Log.w("SoloTrainerMusic", "Could not resume soundtrack", error)
        }
    }

    fun pause() {
        foreground = false
        try {
            if (player?.isPlaying == true) player?.pause()
        } catch (error: IllegalStateException) {
            Log.w("SoloTrainerMusic", "Could not pause soundtrack", error)
        }
    }

    private fun openTrack() {
        if (released || !foreground) return
        player?.release()
        player = null
        try {
            val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            val candidate = MediaPlayer.create(context, playlist[index], attributes, 0)
                ?: throw IllegalStateException("Bundled music resource could not be opened")
            candidate.isLooping = false
            candidate.setVolume(volume, volume)
            candidate.setOnCompletionListener {
                if (!released && foreground) {
                    index = (index + 1) % playlist.size
                    openTrack()
                }
            }
            candidate.setOnErrorListener { _, what, extra ->
                Log.w("SoloTrainerMusic", "Playback error: $what / $extra")
                player?.release()
                player = null
                // Avoid a busy restart loop if a resource cannot be decoded.
                foreground = false
                true
            }
            player = candidate
            if (foreground) candidate.start()
        } catch (error: Exception) {
            Log.w("SoloTrainerMusic", "Unable to play bundled soundtrack", error)
            player?.release()
            player = null
            foreground = false
        }
    }

    fun release() {
        released = true
        foreground = false
        player?.setOnCompletionListener(null)
        player?.setOnErrorListener(null)
        player?.release()
        player = null
    }
}
