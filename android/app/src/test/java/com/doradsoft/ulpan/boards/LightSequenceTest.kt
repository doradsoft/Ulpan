package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class LightSequenceTest {
    private fun game(level: Difficulty, seed: Int = 149) =
        lightSequenceRounds(level, Random(seed)).single() as LightSequenceRound

    @Test
    fun levelsChangeTheBoardStartingLengthAndCadence() {
        val rules = mapOf(Difficulty.LITTLE to Triple(3, 2, 600L),
            Difficulty.BIG to Triple(4, 3, 450L), Difficulty.TEEN to Triple(6, 4, 330L))
        assertEquals(rules.keys, Game.LIGHT_SEQUENCE.levels)
        for ((level, expected) in rules) {
            val run = game(level)
            assertEquals(expected, Triple(run.pattern.buttons, run.sequence.size, run.pattern.flashMillis))
            assertEquals(180L, run.pattern.gapMillis)
            assertEquals("זכרו את סדר האורות", run.question.text)
            assertEquals(run.sequence, game(level).sequence)
            assertTrue((0..10).map { game(level, it).sequence }.distinct().size > 1)
        }
    }

    @Test
    fun playExtendsTheSamePrefixAndOnlyCountsCompletedSequences() {
        for (level in Game.LIGHT_SEQUENCE.levels) {
            val run = game(level)
            assertNull(run.finish())
            assertNull(run.onNumber(run.sequence.first()))
            run.start()
            repeat(20) {
                val previous = run.sequence
                val score = run.recalled
                assertEquals(LightPhase.SHOWING, run.phase)
                previous.forEach { assertNull(run.onNumber(it)) }
                assertEquals(0, run.entered)
                run.demonstrationEnded(run.cue!!)
                assertEquals(LightPhase.RECALL, run.phase)
                assertNull(run.onNumber(-1))
                assertNull(run.onNumber(run.pattern.buttons))
                previous.forEachIndexed { index, light ->
                    assertEquals(score, run.recalled)
                    assertEquals(index, run.entered)
                    assertNull(run.onNumber(light))
                }
                assertEquals(previous.size, run.recalled)
                assertEquals(previous, run.sequence.dropLast(1))
                assertTrue(run.sequence.last() in 0 until run.pattern.buttons)
            }
            assertEquals(true, run.finish())
            assertNull(run.finish())
            assertEquals(LightPhase.FINISHED, run.phase)
        }
    }

    @Test
    fun replayAndInterruptionDiscardPartialInputAndRejectStaleTimers() {
        val run = game(Difficulty.TEEN)
        val original = run.sequence
        run.start()
        for (reset in listOf(run::replay, run::interrupt)) {
            val stale = run.cue!!
            run.demonstrationEnded(stale)
            run.onNumber(original.first())
            assertEquals(1, run.entered)
            reset()
            run.demonstrationEnded(stale)
            assertEquals(LightPhase.SHOWING, run.phase)
            assertEquals(0, run.entered)
            assertEquals(original, run.sequence)
        }
        val pending = run.cue!!
        assertEquals(true, run.finish())
        run.demonstrationEnded(pending)
        run.replay()
        assertEquals(LightPhase.FINISHED, run.phase)
    }

    @Test
    fun repeatedLightsNeedDistinctTapsAndAnErrorOffersANewRunWithoutCompleting() {
        val run = LightSequenceRound(Difficulty.LITTLE, object : Random() {
            override fun nextBits(bitCount: Int) = 0
        })
        run.start()
        run.demonstrationEnded(run.cue!!)
        assertEquals(listOf(0, 0), run.sequence)
        run.onNumber(0)
        val firstTap = run.cue
        run.onNumber(0)
        assertNotSame(firstTap, run.cue)
        run.demonstrationEnded(run.cue!!)
        run.onNumber(0)
        assertEquals(false, run.onNumber(1))
        assertEquals(LightPhase.MISSED, run.phase)
        assertEquals(2, run.recalled)
        assertNull(run.onNumber(1))
        run.interrupt()
        assertNull(run.cue)
        run.replay()
        assertEquals(LightPhase.MISSED, run.phase)
        run.start()
        assertEquals(LightPhase.SHOWING, run.phase)
        assertEquals(0, run.recalled)
        assertEquals(0, run.entered)
        assertNotEquals(listOf(0, 0), run.sequence)
    }
}
