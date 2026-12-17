package com.doradsoft.ulpan

import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.gates.Gate
import com.doradsoft.ulpan.speech.NoaVoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoaVoiceTest {
    @Test
    fun everyGateProducesAudibleSpeechWithOrderedSyllableTimings() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val sampleRate = 22_050
        NoaVoice(assets).use { voice ->
            for (gate in Gate.entries) {
                val clip = voice.synthesize(gate.reading)
                assertTrue(gate.name, clip.pcm.size in sampleRate / 2..sampleRate * 8)
                assertTrue(gate.name, clip.pcm.any { it > 0 } && clip.pcm.any { it < 0 })
                assertEquals(gate.name, gate.reading.syllables.size, clip.spans.size)
                var next = 0
                for ((i, span) in clip.spans.withIndex()) {
                    assertTrue(gate.name, !span.isEmpty() && span.first >= next && span.last < clip.pcm.size)
                    if (span.first > next) assertNull(gate.name, clip.syllableAt(next))
                    assertEquals(gate.name, i, clip.syllableAt(span.first))
                    assertEquals(gate.name, i, clip.syllableAt(span.last))
                    next = span.last + 1
                }
                assertNull(gate.name, clip.syllableAt(next))
            }
        }
    }
}
