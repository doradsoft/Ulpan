package com.doradsoft.ulpan.speech

enum class Applause {
    STAGE, GAME;

    companion object {
        fun forCompletion(newlySolved: Boolean, last: Boolean): Applause? = when {
            !newlySolved -> null
            last -> GAME
            else -> STAGE
        }
    }

    // Reuse the first few claps at a lower volume and fade out before the cut.
    internal fun samples(recording: ShortArray): ShortArray {
        if (this == GAME) return recording
        val size = minOf(recording.size, sampleRate * 760 / 1000)
        val fade = sampleRate * 160 / 1000
        return ShortArray(size) { i ->
            val gain = .8f * minOf(1f, (size - 1 - i).toFloat() / fade)
            (recording[i] * gain).toInt().toShort()
        }
    }
}
