package com.doradsoft.ulpan.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplauseTest {
    @Test
    fun onlyNewlySolvedStagesEarnACueAndTheLastGetsTheFullRecording() {
        assertNull(Applause.forCompletion(newlySolved = false, last = false))
        assertNull(Applause.forCompletion(newlySolved = false, last = true))
        assertEquals(Applause.STAGE, Applause.forCompletion(newlySolved = true, last = false))
        assertEquals(Applause.GAME, Applause.forCompletion(newlySolved = true, last = true))
    }

    @Test
    fun briefApplauseFadesToSilenceWithoutChangingTheFullRecording() {
        val recording = ShortArray(sampleRate * 2) { 10_000 }
        val stage = Applause.STAGE.samples(recording)
        assertEquals(760, stage.size * 1000 / sampleRate)
        assertEquals(8_000, stage.first().toInt())
        assertTrue(stage[stage.size - sampleRate * 80 / 1000].toInt() in 3900..4100)
        assertEquals(0, stage.last().toInt())
        assertSame(recording, Applause.GAME.samples(recording))
        assertTrue(recording.all { it.toInt() == 10_000 })
    }
}
