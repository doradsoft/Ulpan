package com.doradsoft.ulpan

import com.doradsoft.ulpan.anatomy.FacePart
import com.doradsoft.ulpan.anatomy.faceHitPart
import com.doradsoft.ulpan.anatomy.facePartRounds
import com.doradsoft.ulpan.patterns.STEER_STEP
import com.doradsoft.ulpan.patterns.directionOddRounds
import com.doradsoft.ulpan.patterns.flockPlans
import com.doradsoft.ulpan.patterns.rollHeading
import com.doradsoft.ulpan.writing.CodeRound
import com.doradsoft.ulpan.writing.WheelRound
import com.doradsoft.ulpan.writing.cipherAnimals
import com.doradsoft.ulpan.writing.cipherRounds
import com.doradsoft.ulpan.writing.codeSayings
import com.doradsoft.ulpan.writing.wheelSayings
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

        assertEquals(setOf(Difficulty.BABY), Game.FACE_PARTS.levels)
        val rounds = (0..20).flatMap { facePartRounds(Difficulty.BABY, Random(it)) }
        assertEquals(FacePart.entries.toSet(), rounds.map { it.target }.toSet())

        // Every feature's own zones hit itself, including both left and right sides for bilateral parts.
        for (part in FacePart.entries) {
            for (zone in part.zones) {
                assertEquals(part, faceHitPart(zone.cx, zone.cy, part))
            }
            val round = rounds.first { it.target == part }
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
    fun cipherSayingsSpellEveryLetterWithTheirFinalForms() {
        assertEquals(22, cipherAnimals.map { it.first }.toSet().size)
        for (saying in wheelSayings + codeSayings) {
            val spelled = saying.letters.mapIndexed { slot, letter -> saying.shown(letter, slot) }.joinToString("")
            assertEquals(saying.text.replace(" ", ""), spelled)
            assertEquals(saying.words.size, saying.slots.size)
            assertTrue(saying.text, saying.source.startsWith("אבות "))
        }
    }

    @Test
    fun cipherWheelOpensOnlyWithTheRightKeyForEachPart() {
        for (seed in 0 until 20) {
            val rounds = cipherRounds(Difficulty.BIG, Random(seed)).map { it as WheelRound }
            assertEquals(listOf(1, 1, 2, 2), rounds.map { it.keys.size })
            assertEquals(4, rounds.map { it.saying }.toSet().size)
            for (round in rounds) {
                for (index in round.parts.indices) {
                    val part = round.parts[index]
                    assertTrue(part.count() >= 5)
                    assertNotEquals("The message must start scrambled", round.keys[index], round.turn)
                    val right = (0 until 22).filter {
                        round.rotate(1)
                        part.all { slot -> round.letter(slot) == round.saying.letters[slot] }
                    }
                    assertEquals("One key reads the message", 1, right.size)
                    assertEquals(false, round.open())
                    round.parts.drop(index + 1).forEach { assertNull(round.letter(it.first)) }
                    round.rotate(round.keys[index] - round.turn)
                    assertEquals(if (index == round.parts.lastIndex) true else null, round.open())
                }
                assertNull(round.open())
            }
        }
    }

    @Test
    fun codeAcceptsWrongGuessesUntilTheWholeMessageIsRight() {
        assertEquals(setOf(Difficulty.BIG, Difficulty.TEEN), Game.CIPHER.levels)
        for (seed in 0 until 20) {
            val rounds = cipherRounds(Difficulty.TEEN, Random(seed)).map { it as CodeRound }
            assertEquals(listOf(4, 3, 3, 2), rounds.map { it.given.size })
            for (round in rounds) {
                assertEquals(22, round.animals.toSet().size)
                assertNull("A given letter is taken", round.guess(round.given.first()))
                val missing = round.saying.letters.distinct().filter { it !in round.given }
                assertTrue("Most of the code is left to break", missing.size >= 6)
                // Swap the first two letters, fill in the rest and then repair the swap.
                val swap = mapOf(missing[0] to missing[1], missing[1] to missing[0])
                fun write(letter: Int, read: Int): Boolean? {
                    round.select(round.saying.letters.indexOf(letter))
                    return round.guess(read)
                }
                val results = missing.map { write(it, swap[it] ?: it) }
                assertEquals(List(missing.size - 1) { null } + false, results)
                assertNull("Moving a letter frees its other animal", write(missing[0], missing[0]))
                assertEquals(missing[1], round.selected)
                assertEquals(true, round.guess(missing[1]))
                assertNull(round.guess(missing[1]))
            }
        }
    }
}
