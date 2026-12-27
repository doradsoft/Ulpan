package com.doradsoft.ulpan

import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.fractions.fractionPrompts
import com.doradsoft.ulpan.geometry.triangleLessons
import com.doradsoft.ulpan.moving.ShelfMode
import com.doradsoft.ulpan.moving.shelfGames
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.RecordedPrompts
import com.doradsoft.ulpan.speech.readPcm
import com.doradsoft.ulpan.speech.retry
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RecordedPromptsTest {
    private val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
    private val recordings = RecordedPrompts(assets)

    @Test fun openingInstructionsAndShelfTargetsHaveAudibleTimedClips() = runBlocking {
        val counting = shelfGames(Difficulty.BIG, Random(3), ShelfMode.NUMBER).first()
        val targets = (1..12).map { Reading(it.toString(), numberReading(it).ipa.replace(' ', ',')) }
        val triangles = listOf(Difficulty.LITTLE, Difficulty.TEEN).map { triangleLessons(it, Random(3))[1].instruction }
        for (reading in listOf(fractionPrompts.instruction, counting.question, counting.prompt) + targets + triangles) {
            val clip = checkNotNull(recordings.load(reading)) { reading.text }
            assertEquals(reading.syllables.size, clip.spans.size)
            assertTrue(clip.pcm.any { it > 1000 })
            clip.spans.forEachIndexed { i, span ->
                assertTrue(span.first >= 0 && span.last < clip.pcm.size)
                assertEquals(i, clip.syllableAt((span.first + span.last) / 2))
            }
        }
    }

    @Test fun replayUsesExactPronunciationAndQuestionPunctuation() = runBlocking {
        val six = numberReading(6)
        assertNotNull(recordings.load(six))
        assertNull(recordings.load(Reading(six.text, six.ipa, speaker = "ljspeech")))
        assertNull(recordings.load(Reading(six.text, "ʃeʃ")))
        assertNull(recordings.load(Reading(six.text + "?", six.ipa)))
        assertNull(recordings.load(Reading("___", six.ipa)))
    }

    @Test fun retryPreservesTheCueAndShiftsAllHighlights() = runBlocking {
        val cue = assets.readPcm(checkNotNull(retry.cue))
        val clip = checkNotNull(recordings.load(retry))
        assertArrayEquals(cue, clip.pcm.copyOf(cue.size))
        assertTrue(clip.spans.first().first >= cue.size)
        assertTrue(clip.spans.last().last < clip.pcm.size)
    }
}
