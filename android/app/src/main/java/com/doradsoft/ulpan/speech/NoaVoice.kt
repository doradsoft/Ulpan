package com.doradsoft.ulpan.speech

import android.content.res.AssetManager
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.json.JSONObject
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.abs

// Game sounds use signed 16-bit mono at the voice's sample rate.
internal fun AssetManager.readPcm(path: String): ShortArray {
    val bytes = open(path).use { it.readBytes() }
    val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    return ShortArray(buffer.remaining()).also { buffer.get(it) }
}

// Give the first consonant the same boundary as an internal word. Without it Noa
// can turn the /k/ of קמץ into /χ/. The model interleaves a blank after each symbol.
internal class NoaInput(reading: Reading) {
    private val boundary = " "
    val text = boundary + reading.ipa + if (reading.text.endsWith('?')) "?" else "."
    fun frameIndex(ipaOffset: Int) = 2 * (boundary.length + ipaOffset)
}

/** One offline inference session. The model can be released once the board is ready. */
class NoaVoice(private val assets: AssetManager) : Closeable {
    private val env = OrtEnvironment.getEnvironment()
    private val config = assets.open("noa.json").bufferedReader().use { JSONObject(it.readText()) }
    private val ids = config.getJSONObject("phoneme_id_map")
    private val hop = config.getInt("hop_length")
    private val session = assets.openFd("noa.onnx").use { file ->
        file.createInputStream().use { input ->
            val model = input.channel.map(FileChannel.MapMode.READ_ONLY, file.startOffset, file.length)
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(2)
                options.setInterOpNumThreads(1)
                env.createSession(model, options)
            }
        }
    }

    fun synthesize(reading: Reading): SpeechClip {
        // The Noa vocabulary uses a single token per IPA character and an interleaved blank.
        fun token(c: Char) = ids.getJSONArray(c.toString()).getLong(0)
        val input = NoaInput(reading)
        val text = input.text
        val tokens = LongArray(text.length * 2 + 2) { token('_') }
        tokens[0] = token('^')
        text.forEachIndexed { index, char -> tokens[index * 2 + 1] = token(char) }
        tokens[tokens.lastIndex] = token('$')

        val inputs = mutableMapOf<String, OnnxTensor>()
        try {
            inputs["input"] = OnnxTensor.createTensor(env, arrayOf(tokens))
            inputs["input_lengths"] = OnnxTensor.createTensor(env, longArrayOf(tokens.size.toLong()))
            inputs["sid"] = OnnxTensor.createTensor(env, longArrayOf(0))
            // Acoustic variation, duration multiplier for learners, duration variation.
            inputs["scales"] = OnnxTensor.createTensor(env, floatArrayOf(0.45f, 1.5f, 0.35f))
            session.run(inputs).use { output ->
                val audio = (output.get("output").get() as OnnxTensor).floatBuffer
                val ends = (output.get("frame_ends").get() as OnnxTensor).floatBuffer
                check(ends.remaining() == tokens.size && ends[tokens.lastIndex].toInt() * hop == audio.remaining())
                val peak = (0 until audio.remaining()).maxOf { abs(audio[it]) }
                check(peak.isFinite() && peak > 0f)
                val cue = reading.cue?.let { assets.readPcm(it) }
                val offset = cue?.size ?: 0
                val pcm = ShortArray(offset + audio.remaining())
                cue?.copyInto(pcm)
                for (i in 0 until audio.remaining()) {
                    pcm[offset + i] = (audio[i] * (29_500f / peak)).toInt().toShort()
                }
                val spans = reading.sounds.map { sounds ->
                    val start = ends[input.frameIndex(sounds.first)].toInt() * hop
                    val end = ends[input.frameIndex(sounds.last + 1)].toInt() * hop
                    offset + start until offset + end
                }
                return SpeechClip(pcm, spans)
            }
        } finally {
            inputs.values.forEach { it.close() }
        }
    }

    override fun close() = session.close()
}
