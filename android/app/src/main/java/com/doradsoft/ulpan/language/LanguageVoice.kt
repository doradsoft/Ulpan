package com.doradsoft.ulpan.language

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.doradsoft.ulpan.LocalGameOptions
import com.doradsoft.ulpan.speech.FAST_SPEED
import java.util.Locale

internal fun installedVoice(locale: Locale, voices: Set<Voice>): Voice? = voices.filter {
    it.locale.language == locale.language && !it.isNetworkConnectionRequired &&
        TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
}.maxWithOrNull(compareBy({ it.locale == locale }, { it.quality }))

/** Speech is restricted to installed voices. Never fall through to the engine's default voice. */
internal class LanguageVoice(private val locale: Locale) {
    private var engine: TextToSpeech? = null
    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var pending: String? = null
    private var utterance = 0
    private var prompt: String? = null
    private var heard = 0
    var unavailable by mutableStateOf(false)
        private set

    fun start(context: Context) {
        engine = runCatching {
            TextToSpeech(context) { status ->
                // Some implementations call onInit synchronously before the constructor returns.
                main.post {
                    val tts = engine ?: return@post
                    ready = status == TextToSpeech.SUCCESS && runCatching { configure(tts) }.getOrDefault(false)
                    unavailable = !ready
                    if (ready) pending?.let { play(it) }
                    pending = null
                }
            }
        }.getOrNull()
        unavailable = engine == null
    }

    private fun configure(tts: TextToSpeech): Boolean {
        val voice = installedVoice(locale, tts.voices.orEmpty()) ?: return false
        if (tts.setVoice(voice) != TextToSpeech.SUCCESS || tts.voice?.name != voice.name) return false
        tts.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) = Unit
            @Deprecated("Required by UtteranceProgressListener")
            override fun onError(id: String?) {
                main.post { if (id == utterance.toString()) unavailable = true }
            }
        })
        return true
    }

    /** Every further [replay] of a prompt changes between regular speed and [FAST_SPEED]. */
    fun recite(text: String, replay: Boolean) {
        if (!replay || text != prompt) heard = 0
        prompt = text
        play(text, if (heard % 2 == 1) FAST_SPEED else 1f)
        if (pending == null && !unavailable) heard++
    }

    fun play(text: String, speed: Float = 1f) {
        val tts = engine ?: return
        if (!ready) {
            if (!unavailable) pending = text
            return
        }
        tts.setSpeechRate(.85f * speed)
        val id = (++utterance).toString()
        unavailable = runCatching { tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS }
            .getOrDefault(true)
    }

    fun stop() {
        pending = null
        utterance++
        engine?.stop()
    }

    fun close() {
        stop()
        engine?.shutdown()
        engine = null
    }
}

@Composable
internal fun rememberLanguageVoice(locale: String): LanguageVoice {
    val context = LocalContext.current.applicationContext
    val sound = LocalGameOptions.current.soundOn
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val voice = remember(locale, sound, lifecycle) { LanguageVoice(Locale.forLanguageTag(locale)) }
    DisposableEffect(voice) {
        if (sound) voice.start(context)
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) voice.stop() }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            voice.close()
        }
    }
    return voice
}
