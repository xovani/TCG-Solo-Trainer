package br.com.solotrainer.ui

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

internal fun systemSpeechAudioAttributes():AudioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()

/** Ask Android to duck cooperating music apps. Never change global/stream volumes. API26+. */
internal class BotSpeechAudioFocus(private val manager:AudioManager) {
    private var current:AudioFocusRequest?=null
    val isHeld:Boolean @Synchronized get()=current!=null
    @Synchronized fun acquire(onLost:()->Unit):Boolean {
        release()
        lateinit var request:AudioFocusRequest
        val listener=AudioManager.OnAudioFocusChangeListener{change->
            synchronized(this) {
                if(current===request && change in setOf(AudioManager.AUDIOFOCUS_LOSS,
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)) {
                    release()
                    onLost()
                }
            }
        }
        request=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(systemSpeechAudioAttributes()).setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(true).setOnAudioFocusChangeListener(listener,Handler(Looper.getMainLooper())).build()
        current=request
        val granted=try {manager.requestAudioFocus(request)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED}
            catch(_:SecurityException){false}
        if(!granted)release()
        return granted && current===request
    }
    @Synchronized fun release() {
        val request=current ?: return
        current=null
        manager.abandonAudioFocusRequest(request)
    }
}
