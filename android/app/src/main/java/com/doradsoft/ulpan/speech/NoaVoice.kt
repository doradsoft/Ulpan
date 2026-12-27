package com.doradsoft.ulpan.speech

import android.content.res.AssetManager
import android.os.Build
import android.os.Process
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
    val duration = if (reading.speaker == "ljspeech") 1.22f else 1.5f
    private val boundary = " "
    // Give the final consonant in a short English word (ball, cup) room before the pause.
    private val tail = if (reading.speaker == "ljspeech" && ' ' !in reading.ipa) boundary else ""
    val text = boundary + reading.ipa + tail + if (reading.text.endsWith('?')) "?" else "."
    fun frameIndex(ipaOffset: Int) = 2 * (boundary.length + ipaOffset)
}

// Boost only the quiet hum at a blank. Fade the gain back to unity over 10 ms
// at each edge so a transition cannot click or change the adjacent words.
internal fun Reading.boostHums(pcm: ShortArray, spans: List<IntRange>) {
    if ("___" !in text) return
    val fade = sampleRate / 100
    for (index in syllables.indices) {
        if ("___" !in text.substring(syllables[index])) continue
        val span = spans[index]
        val peak = span.maxOfOrNull { abs(pcm[it].toInt()) } ?: continue
        if (peak !in 1 until 29_500) continue
        val gain = minOf(2.55, 29_500.0 / peak)
        for (i in span) {
            val edge = minOf(i - span.first, span.last - i, fade)
            val scale = 1 + (gain - 1) * (edge.toDouble() / fade)
            pcm[i] = (pcm[i] * scale).toInt().toShort()
        }
    }
}

internal val isArm32: Boolean
    get() = !Process.is64Bit() && Build.SUPPORTED_32_BIT_ABIS.firstOrNull() == "armeabi-v7a"

/** One offline inference session. The model can be released once the board is ready. */
class NoaVoice(private val assets: AssetManager) : Closeable {
    private val env = OrtEnvironment.getEnvironment()
    private val config = assets.open("noa.json").bufferedReader().use { JSONObject(it.readText()) }
    private val ids = config.getJSONObject("phoneme_id_map")
    private val speakers = config.getJSONObject("speaker_id_map")
    private val hop = config.getInt("hop_length")
    private val session = assets.openFd("noa.onnx").use { file ->
        file.createInputStream().use { input ->
            val model = input.channel.map(FileChannel.MapMode.READ_ONLY, file.startOffset, file.length)
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(2)
                options.setInterOpNumThreads(1)
                // ONNX Runtime 1.23.2 faults with SIGBUS in this pass on ARMv7.
                // Keep constant folding enabled to unpack Noa's weights at load time.
                if (isArm32) {
                    options.addConfigEntry("optimization.disable_specified_optimizers", "CommonSubexpressionElimination")
                }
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
            inputs["sid"] = OnnxTensor.createTensor(env, longArrayOf(speakers.getLong(reading.speaker)))
            // Acoustic variation, duration multiplier for learners, duration variation.
            inputs["scales"] = OnnxTensor.createTensor(env, floatArrayOf(0.45f, input.duration, 0.35f))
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
                reading.boostHums(pcm, spans)
                return SpeechClip(pcm, spans)
            }
        } finally {
            inputs.values.forEach { it.close() }
        }
    }

    override fun close() = session.close()
}
