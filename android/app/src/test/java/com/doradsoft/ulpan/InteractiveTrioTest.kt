package com.doradsoft.ulpan

import com.doradsoft.ulpan.anatomy.FacePart
import com.doradsoft.ulpan.anatomy.faceHitPart
import com.doradsoft.ulpan.anatomy.facePartRounds
import com.doradsoft.ulpan.patterns.directionOddRounds
import com.doradsoft.ulpan.patterns.directionPlan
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
    fun directionOddSheetsHaveOneOddPicturePerRowAndKeepProgress() {
        for (level in Difficulty.entries) {
            val plan = directionPlan(level)
            val rounds = directionOddRounds(level, Random(level.ordinal + 10))
            assertEquals(3, rounds.size)
            for (round in rounds) {
                assertEquals(plan.rows, round.rows.size)
                assertEquals(plan.rows, round.rows.map { it.icon }.toSet().size)
                for (row in round.rows) {
                    assertEquals(plan.columns, row.headings.size)
                    val odd = row.headings[row.oddIndex]
                    val others = row.headings.filterIndexed { i, _ -> i != row.oddIndex }.toSet()
                    assertEquals(1, others.size)
                    assertTrue(odd !in others)
                    if (row.icon.upright) assertTrue(row.headings.all { it == 0 || it == 180 })
                    else assertTrue((odd - others.single() + 360) % 360 in plan.turns)
                }
                // Mark the last row first, miss once, then finish with the number keys.
                val last = round.rows.lastIndex
                assertNull(round.mark(last, round.rows[last].oddIndex))
                assertNull("A marked row stays marked", round.mark(last, 0))
                assertEquals(false, round.onNumber((round.rows[0].oddIndex + 1) % plan.columns))
                assertNull(round.onNumber(plan.columns))
                assertEquals(1, round.progressValue)
                for (row in 0 until last) {
                    assertEquals(row, round.activeRow)
                    assertEquals(if (row == last - 1) true else null, round.onNumber(round.rows[row].oddIndex))
                }
            }
        }
        // Older players compare finer angles across more pictures.
        fun angle(level: Difficulty) = directionPlan(level).turns.minOf { minOf(it, 360 - it) }
        assertEquals(Difficulty.entries, Difficulty.entries.sortedByDescending(::angle))
        assertEquals(Difficulty.entries, Difficulty.entries.sortedBy { directionPlan(it).rows * directionPlan(it).columns })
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
