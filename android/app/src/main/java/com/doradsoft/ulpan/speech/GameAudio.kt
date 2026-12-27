package com.doradsoft.ulpan.speech

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The faster of the two speeds that a repeated language prompt alternates between. */
internal const val FAST_SPEED = 1.75f

// Board changes replace readers, but AudioFlinger counts tracks by app. A
// released static track can still occupy a slot while the mixer drains it.
internal val gameAudio by lazy { GameAudio() }

private class DeadOutput : IllegalStateException("Audio device disconnected")

private typealias WriteSamples = (AudioTrack, ShortArray, Int) -> Int

internal class GameAudio(
    private val create: (Int) -> AudioTrack = ::newGameTrack,
    private val idleMillis: Long = 15_000,
    private val writeSamples: WriteSamples = { track, pcm, offset ->
        track.write(pcm, offset, pcm.size - offset, AudioTrack.WRITE_NON_BLOCKING)
    },
) {
    private class Output(val track: AudioTrack, var readyAt: Long = 0, var speed: Float = 1f)
    private val owner = Mutex()
    private val main = Handler(Looper.getMainLooper())
    private val outputs = mutableMapOf<Int, Output>()
    private val retire = Runnable { releaseIfIdle() }

    // Called on the main thread, like the playback and highlight callbacks.
    fun releaseIfIdle() {
        if (owner.isLocked) return
        main.removeCallbacks(retire)
        outputs.values.forEach { it.track.release() }
        outputs.clear()
    }

    suspend fun play(
        clip: SpeechClip,
        contentType: Int = AudioAttributes.CONTENT_TYPE_SPEECH,
        speed: Float = 1f,
        highlight: (Int?) -> Unit,
    ) = withContext(Dispatchers.Main.immediate) {
        require(contentType == AudioAttributes.CONTENT_TYPE_SPEECH ||
            contentType == AudioAttributes.CONTENT_TYPE_SONIFICATION)
        owner.withLock {
            ensureActive()
            main.removeCallbacks(retire)
            try {
                try {
                    playOnce(clip, contentType, speed, highlight)
                } catch (_: DeadOutput) {
                    // Only ERROR_DEAD_OBJECT warrants retrying the current clip.
                    // Discard the invalid track first and retry at most once.
                    ensureActive()
                    playOnce(clip, contentType, speed, highlight)
                }
            } finally {
                main.postDelayed(retire, idleMillis)
            }
        }
    }

    private suspend fun playOnce(clip: SpeechClip, type: Int, speed: Float, highlight: (Int?) -> Unit) {
        val output = outputs.getOrPut(type) { Output(create(type)) }
        val track = output.track
        // flush() publishes a new buffer position to the mixer asynchronously.
        // Give it a mixing period before refilling. More taps during this gap
        // cancel the waiting job without touching the track.
        delay(output.readyAt - SystemClock.uptimeMillis())
        if (output.speed != speed) try {
            // The pitch stays the same. The playback head keeps counting the clip's own samples.
            track.playbackParams = PlaybackParams().setSpeed(speed).setPitch(1f)
            output.speed = speed
        } catch (e: IllegalArgumentException) {
            Log.w("Ulpan", "This device can't change the speech speed", e)
        }
        val completed = try {
            withTimeoutOrNull(1500L + clip.pcm.size * 1000L / sampleRate) {
                try {
                    track.stream(clip, highlight, writeSamples)
                } finally {
                    track.pause()
                    track.flush()
                    output.readyAt = SystemClock.uptimeMillis() + 24
                }
            }
        } catch (e: CancellationException) {
            // CancellationException also extends IllegalStateException.
            throw e
        } catch (e: IllegalStateException) {
            outputs.remove(type)?.track?.release()
            throw e
        }
        // Keep the slot on a stalled clock rather than repeatedly allocating.
        check(completed != null) { "Audio output stalled" }
    }
}

internal fun newGameTrack(contentType: Int): AudioTrack {
    val mono = AudioFormat.CHANNEL_OUT_MONO
    val encoding = AudioFormat.ENCODING_PCM_16BIT
    val minimum = AudioTrack.getMinBufferSize(sampleRate, mono, encoding)
    check(minimum > 0) { "Unsupported audio output: $minimum" }
    return AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(contentType).build())
        .setAudioFormat(AudioFormat.Builder().setEncoding(encoding)
            .setChannelMask(mono).setSampleRate(sampleRate).build())
        .setTransferMode(AudioTrack.MODE_STREAM)
        // Faster speech drains the buffer sooner, and a track refuses a speed that its buffer can't sustain.
        .setBufferSizeInBytes(maxOf(2 * minimum, sampleRate / 8 * Short.SIZE_BYTES))
        .build()
}

private suspend fun AudioTrack.stream(clip: SpeechClip, highlight: (Int?) -> Unit, writeSamples: WriteSamples) {
    // A short letter can be shorter than the device's start threshold. Prime
    // one full buffer, but measure completion against the original PCM only.
    val pcm = if (clip.pcm.size < bufferCapacityInFrames) clip.pcm.copyOf(bufferCapacityInFrames) else clip.pcm
    var offset = 0
    while (true) {
        val starting = offset == 0
        if (offset < pcm.size) {
            val written = writeSamples(this, pcm, offset)
            if (written == AudioTrack.ERROR_DEAD_OBJECT) throw DeadOutput()
            check(written >= 0) { "Audio output write failed: $written" }
            if (starting && written > 0) play()
            offset += written
        }
        // The PC mixer can consume an entire burst inside play(). Start at
        // frame zero, then follow the device clock for the rest of the clip.
        val sample = if (starting) 0 else playbackHeadPosition
        if (sample >= clip.pcm.size) return
        if (offset > 0) highlight(clip.syllableAt(sample))
        delay(16)
    }
}
