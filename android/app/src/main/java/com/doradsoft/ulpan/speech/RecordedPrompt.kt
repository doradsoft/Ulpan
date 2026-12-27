package com.doradsoft.ulpan.speech

import android.content.res.AssetManager
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.nio.ByteOrder

// Noa takes stressed IPA including the leading boundary and final punctuation.
// Match that exact input, then apply the current reading's syllable boundaries.
internal class RecordedPrompts(private val assets: AssetManager) {
    private val index by lazy {
        assets.open("prompts/index.json").bufferedReader().use { JSONObject(it.readText()) }
    }

    suspend fun load(reading: Reading): SpeechClip? {
        // This archive contains recordings of the Hebrew speaker only.
        if (reading.speaker != "noa" || "___" in reading.text) return null
        return try {
            val entry = index.optJSONArray(NoaInput(reading).text) ?: return null
            val cue = reading.cue?.let { assets.readPcm(it) }
            val offset = cue?.size ?: 0
            val spans = reading.sounds.map {
                offset + entry.getInt(1 + it.first) until offset + entry.getInt(1 + it.last + 1)
            }
            val speech = assets.openFd("prompts/${entry.getInt(0)}.ogg").use { file ->
                val source = MediaExtractor()
                try {
                    source.setDataSource(file.fileDescriptor, file.startOffset, file.length)
                    decodePrompt(source)
                } finally {
                    source.release()
                }
            }
            val pcm = if (cue == null) speech else cue + speech
            check(spans.all { !it.isEmpty() && it.first >= 0 && it.last < pcm.size })
            SpeechClip(pcm, spans)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Log.w("Ulpan", "Falling back to live speech", e)
            null
        }
    }
}

// Decode only this board's short prompts. Use the usual AudioTrack playback
// clock for both live and recorded speech, including replay and cancellation.
private suspend fun decodePrompt(source: MediaExtractor): ShortArray {
    source.selectTrack(0)
    val format = source.getTrackFormat(0)
    check(format.getInteger(MediaFormat.KEY_SAMPLE_RATE) == sampleRate)
    check(format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) == 1)
    val codec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_AUDIO_VORBIS)
    try {
        codec.configure(format, null, null, 0)
        codec.start()
        // The pack generator limits each clip to eight seconds.
        val samples = ShortArray(sampleRate * 8)
        var count = 0
        var ended = false
        val info = MediaCodec.BufferInfo()
        val deadline = SystemClock.elapsedRealtime() + 2000
        while (SystemClock.elapsedRealtime() < deadline) {
            currentCoroutineContext().ensureActive()
            val input = if (ended) -1 else codec.dequeueInputBuffer(1000)
            if (input >= 0) {
                val length = source.readSampleData(checkNotNull(codec.getInputBuffer(input)), 0)
                ended = length < 0
                if (ended) {
                    codec.queueInputBuffer(input, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                } else {
                    codec.queueInputBuffer(input, 0, length, source.sampleTime, 0)
                    source.advance()
                }
            }
            val output = codec.dequeueOutputBuffer(info, if (ended) 10000 else 0)
            if (output == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val actual = codec.outputFormat
                check(actual.getInteger(MediaFormat.KEY_CHANNEL_COUNT) == 1)
                check(actual.getInteger(MediaFormat.KEY_SAMPLE_RATE) == sampleRate)
                if (actual.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                    check(actual.getInteger(MediaFormat.KEY_PCM_ENCODING) == android.media.AudioFormat.ENCODING_PCM_16BIT)
                }
            }
            if (output >= 0) {
                if (info.size > 0) {
                    val buffer = checkNotNull(codec.getOutputBuffer(output)).order(ByteOrder.nativeOrder())
                    buffer.asShortBuffer().get(samples, count, info.size / 2)
                    count += info.size / 2
                }
                codec.releaseOutputBuffer(output, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return samples.copyOf(count)
            }
        }
        error("Timed out decoding prompt")
    } finally {
        codec.release()
    }
}
