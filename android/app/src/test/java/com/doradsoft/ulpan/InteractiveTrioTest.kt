package com.doradsoft.ulpan

import com.doradsoft.ulpan.anatomy.FacePart
import com.doradsoft.ulpan.anatomy.faceHitPart
import com.doradsoft.ulpan.anatomy.facePartRounds
import com.doradsoft.ulpan.patterns.STEER_STEP
import com.doradsoft.ulpan.patterns.directionOddRounds
import com.doradsoft.ulpan.patterns.flockPlans
import com.doradsoft.ulpan.patterns.rollHeading
import com.doradsoft.ulpan.writing.cipherRounds
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.absoluteValue
import kotlin.math.sign
import kotlin.random.Random

class InteractiveTrioTest {
    @Test
    fun facePartsCoversAllSevenFeaturesAndBilateralHitTesting() {
        assertEquals(
            setOf("אף", "אוזניים", "עיניים", "פה", "ריסים", "גבות", "לחיים"),
            FacePart.entries.map { it.label }.toSet(),
        )
        val baby = facePartRounds(Difficulty.BABY, Random(1))
        assertEquals(5, baby.size)
        assertEquals(5, baby.map { it.target }.toSet().size)

        val little = facePartRounds(Difficulty.LITTLE, Random(2))
        assertEquals(7, little.size)
        assertEquals(FacePart.entries.toSet(), little.map { it.target }.toSet())

        // Every feature's own zones hit itself, including both left and right sides for bilateral parts.
        for (part in FacePart.entries) {
            for (zone in part.zones) {
                assertEquals(part, faceHitPart(zone.cx, zone.cy, part))
            }
            val round = little.single { it.target == part }
            assertTrue(round.submit(part))
            val other = FacePart.entries.first { it != part }
            assertFalse(round.submit(other))
        }
        // Stray background tap outside the face returns null.
        assertNull(faceHitPart(5f, 5f, FacePart.NOSE))
    }

    @Test
    fun directionOddFlocksHaveOneStrayAndFlyOnceItIsBack() {
        // Spotting a direction is a beginner's skill, so the game stops at LITTLE (#124).
        assertEquals(setOf(Difficulty.BABY, Difficulty.LITTLE), Game.DIRECTION_ODD.levels)
        for (level in Game.DIRECTION_ODD.levels) {
            for (seed in 0 until 20) {
                val rounds = directionOddRounds(level, Random(seed))
                assertEquals(4, rounds.map { it.flyer }.toSet().size)
                for (round in rounds) {
                    val plan = round.plan
                    assertEquals(plan.waves, round.waves.size)
                    for (index in 0 until plan.waves) {
                        assertEquals(index, round.progressValue)
                        val wave = round.wave
                        if (plan.steering) assertNotEquals(90, wave.heading % 180)
                        val others = (0 until plan.size).filter { it != wave.stray }.map { round.angle(it) % 360 }.toSet()
                        assertEquals(1, others.size)
                        assertTrue((round.angle(wave.stray) + 360) % 360 !in others)
                        assertEquals(false, round.pick((wave.stray + 1) % plan.size))
                        assertNull(round.steer(1))
                        val end = if (index == plan.waves - 1) true else null
                        if (plan.steering) {
                            assertNull(round.pick(wave.stray))
                            assertTrue(round.steering)
                            val back = -wave.turn.sign
                            repeat(wave.turn.absoluteValue / STEER_STEP - 1) { assertNull(round.steer(back)) }
                            assertEquals(end, round.steer(back))
                        } else assertEquals(end, round.pick(wave.stray))
                    }
                    assertNull("The flock has left", round.pick(0))
                }
            }
        }
        // Later missions and the higher level search larger flocks for a smaller difference.
        val plans = Game.DIRECTION_ODD.levels.flatMap(::flockPlans)
        assertEquals(List(6) { false } + listOf(true, true), plans.map { it.steering })
        assertEquals(plans, plans.sortedBy { it.size })
        assertEquals(plans, plans.sortedByDescending { plan -> plan.turns.minOf { it.absoluteValue } })
    }

    @Test
    fun aSlightlyStrayAnimalRollsWithItsFlock() {
        assertEquals(90f, rollHeading(135f, 90f))
        assertEquals(720f, rollHeading(675f, 720f))
        assertEquals(350f, rollHeading(35f, 350f))
        assertEquals("A sharp turn stays upright", 180f, rollHeading(180f, 90f))
    }

    @Test
    fun cipherPreservesConsistentSymbolMappingWordSpacesAndRightToLeftFilling() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            val rounds = cipherRounds(level, Random(level.ordinal + 20))
            assertEquals(5, rounds.size)
            assertEquals(5, rounds.map { it.puzzle.sentence }.toSet().size)
            for (round in rounds) {
                val p = round.puzzle
                assertTrue("Word spaces preserved", p.words.size >= 2)
                assertEquals(p.mapping.size, p.mapping.values.toSet().size)
                assertEquals(p.mapping.keys, p.legend.map { it.first }.toSet())
                assertEquals(p.letterIndices.first(), round.activeSlot())
                // Wrong letter does not advance or lose progress.
                val firstTarget = p.sentence[p.letterIndices.first()]
                val wrongLetter = p.legend.first { it.first != firstTarget }.first
                assertEquals(false, round.pickLetter(wrongLetter))
                assertEquals(0, round.progressValue)
                // Decode every letter in RTL logical order until solved.
                var solved: Boolean? = null
                for (slot in p.letterIndices) {
                    assertEquals(slot, round.activeSlot())
                    solved = round.pickLetter(p.sentence[slot])
                    assertTrue(round.isFilled(slot))
                }
                assertEquals(true, solved)
                assertEquals(p.letterIndices.size, round.progressValue)
            }
        }
    }
}
