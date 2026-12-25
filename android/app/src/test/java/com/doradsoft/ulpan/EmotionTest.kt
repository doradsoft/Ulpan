package com.doradsoft.ulpan

import com.doradsoft.ulpan.emotions.Emotion
import com.doradsoft.ulpan.emotions.FaceRound
import com.doradsoft.ulpan.emotions.HelpRound
import com.doradsoft.ulpan.emotions.Mouth
import com.doradsoft.ulpan.emotions.Part
import com.doradsoft.ulpan.emotions.emotionRounds
import com.doradsoft.ulpan.emotions.things
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmotionTest {
    @Test fun everyFaceCanBeShapedAndEveryFriendHelped() {
        for (level in listOf(Difficulty.BABY, Difficulty.LITTLE, Difficulty.BIG)) for (seed in 0..200) {
            for (round in emotionRounds(level, Random(seed))) {
                assertTrue((round.autoReadings + round.readings + listOfNotNull(round.completionReading)).all { it.ipa.isNotBlank() })
                if (round is FaceRound) {
                    assertFalse((round.body?.shows ?: listOf(round.emotion)).any { it.fits(round.face) })
                    if (round.cycle.isEmpty()) assertEquals(true, solve(round))
                    else assertEquals(true, (1..3).firstNotNullOfOrNull { round.turn(Part.EYES) })
                } else if (round is HelpRound) {
                    assertEquals(1, round.tray.count { it == round.trouble.help })
                    assertEquals(round.tray.size, round.tray.toSet().size)
                    assertFalse(round.trouble.alsoHelps in round.tray)
                    assertEquals(round.tray.map { it == round.trouble.help }, round.tray.map(round::give))
                }
            }
        }
    }

    /** Turns every part until it is right, and returns what the last turn said. */
    private fun solve(round: FaceRound): Boolean? {
        val emotion = round.emotion
        var last: Boolean? = null
        if (round.body != null) assertEquals(emotion, round.body.shows[0])
        while (last == null && round.face.brows !in emotion.brows) last = round.turn(Part.BROWS)
        while (last == null && round.face.eyes !in emotion.eyes) last = round.turn(Part.EYES)
        while (last == null && round.face.mouth !in emotion.mouth) last = round.turn(Part.MOUTH)
        return last
    }

    @Test fun everyEmotionHasAFaceOfItsOwn() {
        assertEquals(Emotion.entries.size, Emotion.entries.map { it.face }.toSet().size)
        for (emotion in Emotion.entries) assertTrue(emotion.fits(emotion.face))
        assertFalse(Emotion.SAD.fits(Emotion.SAD.face.copy(mouth = Mouth.SMILE)))
    }

    @Test fun picturesExist() {
        for (name in Emotion.entries.map { it.picture } + things.keys)
            assertTrue(name, File("src/main/assets/objects/object_$name.webp").exists())
    }

    @Test fun partsMoveBothWays() {
        val round = FaceRound(Emotion.HAPPY, 0, Emotion.SAD.face, emptyList())
        assertNull(round.turn(Part.MOUTH, 1))
        assertNull(round.turn(Part.MOUTH, -1))
        assertEquals(Emotion.SAD.face, round.face)
    }
}
