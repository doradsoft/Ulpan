package com.doradsoft.ulpan.speech

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Board changes replace readers, but AudioFlinger counts tracks by app. A
// released static track can still occupy a slot while the mixer drains it.
internal val gameAudio by lazy { GameAudio() }

internal class GameAudio(
    private val create: (Int) -> AudioTrack = ::newGameTrack,
    private val idleMillis: Long = 15_000,
) {
    private val owner = Mutex()
    private val main = Handler(Looper.getMainLooper())
    private val outputs = mutableMapOf<Int, AudioTrack>()
    private val retire = Runnable { releaseIfIdle() }

    // Called on the main thread, like the playback and highlight callbacks.
    fun releaseIfIdle() {
        if (owner.isLocked) return
        main.removeCallbacks(retire)
        outputs.values.forEach { it.release() }
        outputs.clear()
    }

    suspend fun play(
        clip: SpeechClip,
        contentType: Int = AudioAttributes.CONTENT_TYPE_SPEECH,
        highlight: (Int?) -> Unit,
    ) = withContext(Dispatchers.Main.immediate) {
        require(contentType == AudioAttributes.CONTENT_TYPE_SPEECH ||
            contentType == AudioAttributes.CONTENT_TYPE_SONIFICATION)
        owner.withLock {
            ensureActive()
            main.removeCallbacks(retire)
            try {
                val track = outputs.getOrPut(contentType) { create(contentType) }
                val completed = try {
                    withTimeoutOrNull(1500L + clip.pcm.size * 1000L / sampleRate) {
                        try {
                            track.stream(clip, highlight)
                        } finally {
                            // Stop immediately, discard unread frames and reset the
                            // playback head before the next owner starts at frame 0.
                            track.pause()
                            track.flush()
                        }
                    }
                } catch (e: CancellationException) {
                    // CancellationException also extends IllegalStateException.
                    // A tap that interrupts playback leaves a reusable output.
                    throw e
                } catch (e: IllegalStateException) {
                    outputs.remove(contentType)?.release()
                    throw e
                }
                // Keep the same slot on a stalled clock. Reallocating on every
                // tap while output is stuck would consume the mixer quota again.
                check(completed != null) { "Audio output stalled" }
            } finally {
                main.postDelayed(retire, idleMillis)
            }
        }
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
        .setBufferSizeInBytes(maxOf(minimum, sampleRate / 8 * Short.SIZE_BYTES))
        .build()
}

private suspend fun AudioTrack.stream(clip: SpeechClip, highlight: (Int?) -> Unit) {
    // A short letter can be shorter than the device's start threshold. Prime
    // one full buffer, but measure completion against the original PCM only.
    val pcm = if (clip.pcm.size < bufferCapacityInFrames) clip.pcm.copyOf(bufferCapacityInFrames) else clip.pcm
    var offset = 0
    while (true) {
        val starting = offset == 0
        if (offset < pcm.size) {
            val written = write(pcm, offset, pcm.size - offset, AudioTrack.WRITE_NON_BLOCKING)
            check(written >= 0) { "Audio output write failed: $written" }
            if (starting && written > 0) play()
            offset += written
        }
        // The PC mixer can consume an entire burst inside play(). Start at
        // frame zero, then follow the device clock for the rest of the clip.
        val sample = if (starting) 0 else playbackHeadPosition
        if (sample >= clip.pcm.size) return
        highlight(clip.syllableAt(sample))
        delay(16)
    }
}
