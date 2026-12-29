package com.doradsoft.ulpan.shofar

import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException

/** One breath at a time. It fades quickly instead of being cut when the finger lifts. */
internal class ShofarSound(assets: AssetManager, private val scope: CoroutineScope) : AutoCloseable {
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val sample = try {
        assets.openFd("shofar.wav").use { pool.load(it, 1) }
    } catch (error: IOException) {
        Log.w("Ulpan", "Could not load the shofar", error)
        0
    }
    private var stream = 0

    fun blow() {
        stop()
        if (sample != 0) stream = pool.play(sample, 1f, 1f, 1, 0, 1f)
    }

    fun stop() {
        val ending = stream
        stream = 0
        if (ending != 0) scope.launch {
            for (step in 4 downTo 1) {
                pool.setVolume(ending, step / 5f, step / 5f)
                delay(12)
            }
            pool.stop(ending)
        }
    }

    override fun close() = pool.release()
}
