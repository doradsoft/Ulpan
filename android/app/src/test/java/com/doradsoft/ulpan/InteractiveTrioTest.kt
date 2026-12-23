package com.doradsoft.ulpan

import com.doradsoft.ulpan.anatomy.FacePart
import com.doradsoft.ulpan.anatomy.faceHitPart
import com.doradsoft.ulpan.anatomy.facePartRounds
import com.doradsoft.ulpan.patterns.DirectionPose
import com.doradsoft.ulpan.patterns.directionOddRounds
import com.doradsoft.ulpan.writing.cipherRounds
import org.junit.Assert.*
import org.junit.Test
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
    fun directionOddUsesSingleUniqueDirectionDifferencePerRound() {
        val expectedCounts = mapOf(
            Difficulty.BABY to 3,
            Difficulty.LITTLE to 4,
            Difficulty.BIG to 5,
            Difficulty.TEEN to 6,
        )
        for ((level, count) in expectedCounts) {
            val rounds = directionOddRounds(level, Random(level.ordinal + 10))
            assertEquals(5, rounds.size)
            assertEquals(5, rounds.map { it.puzzle.icon }.toSet().size)
            for (round in rounds) {
                val p = round.puzzle
                assertEquals(count, p.poses.size)
                val grouped = p.poses.groupingBy { it }.eachCount()
                assertEquals(2, grouped.size)
                assertEquals(1, grouped[p.poses[p.oddIndex]])
                val basePose: DirectionPose = p.poses.first { it != p.poses[p.oddIndex] }
                assertEquals(count - 1, grouped[basePose])
                assertTrue(round.onNumber(p.oddIndex) == true)
                val wrongIdx = (p.oddIndex + 1) % count
                assertTrue(round.onNumber(wrongIdx) == false)
                assertNull(round.onNumber(count))
            }
        }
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
