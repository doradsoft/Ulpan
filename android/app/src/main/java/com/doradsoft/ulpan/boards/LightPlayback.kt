package com.doradsoft.ulpan.boards

import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Applause
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/** One short effect can sound at a time. Loading never holds up a silent demonstration. */
private class LightSounds(assets: AssetManager, buttons: Int) : AutoCloseable {
    private val pool = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val samples = IntArray(buttons)
    private var stream = 0
    val ready = CompletableDeferred<Unit>()

    init {
        var pending = buttons
        fun loaded() { if (--pending == 0) ready.complete(Unit) }
        pool.setOnLoadCompleteListener { _, _, _ -> loaded() }
        for (index in samples.indices) {
            try {
                samples[index] = assets.openFd("light_$index.wav").use { pool.load(it, 1) }
            } catch (error: IOException) {
                Log.w("Ulpan", "Could not load light $index", error)
            }
            if (samples[index] == 0) loaded()
        }
    }

    fun play(index: Int) {
        if (samples[index] != 0) stream = pool.play(samples[index], 1f, 1f, 1, 0, 1f)
    }

    fun stop() {
        if (stream != 0) pool.stop(stream)
        stream = 0
    }

    override fun close() {
        pool.setOnLoadCompleteListener(null)
        pool.release()
    }
}

@Composable
internal fun LightSequenceRound.playingLight(reader: BoardReader<Reading>): Int? {
    var glowing by remember { mutableStateOf<Int?>(null) }
    val assets = LocalContext.current.assets
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(this, lifecycle, focused, reader) {
        if (!focused) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val sounds = LightSounds(assets, pattern.buttons)
            val mute = launch { snapshotFlow { reader.soundOn }.collect { if (!it) sounds.stop() } }
            try {
                suspend fun flash(button: Int, duration: Long) {
                    glowing = button
                    if (reader.soundOn) sounds.play(button)
                    delay(duration)
                    glowing = null
                }
                snapshotFlow { cue }.collectLatest { event ->
                    sounds.stop()
                    glowing = null
                    if (event == null) return@collectLatest
                    event.tap?.let { flash(it, 170L) }
                    if (phase != LightPhase.SHOWING || cue !== event) return@collectLatest
                    if (event.tap != null) reader.read(null, applause = Applause.STAGE)
                    else reader.stop()
                    delay(if (event.tap == null) 320L else 850L)
                    if (reader.soundOn) withTimeoutOrNull(1000L) { sounds.ready.await() }
                    for (index in sequence) {
                        flash(index, pattern.flashMillis)
                        // A dark interval separates even two consecutive flashes of the same lantern.
                        delay(pattern.gapMillis)
                    }
                    demonstrationEnded(event)
                }
            } finally {
                mute.cancel()
                sounds.close()
                glowing = null
                // The player may have missed flashes while away. Never resume halfway through a turn.
                interrupt()
            }
        }
    }
    return glowing
}
