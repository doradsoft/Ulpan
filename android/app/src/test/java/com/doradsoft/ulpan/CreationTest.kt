package com.doradsoft.ulpan

import com.doradsoft.ulpan.creation.Creation
import com.doradsoft.ulpan.creation.CreationRound
import com.doradsoft.ulpan.creation.creationRounds
import com.doradsoft.ulpan.creation.goodCounts
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class CreationTest {
    private fun deal(level: Difficulty, seed: Int) = creationRounds(level, Random(seed)).map { it as CreationRound }

    @Test
    fun sixDaysBuildOneWorldAndTheSeventhRests() {
        assertEquals(setOf(Difficulty.BABY, Difficulty.LITTLE, Difficulty.BIG), Game.CREATION.levels)
        val choices = Game.CREATION.levels.associateWith { level ->
            for (seed in 0 until 20) {
                val rounds = deal(level, seed)
                assertEquals((1..7).toList(), rounds.map { it.day })
                var world = emptyList<Creation>()
                for (round in rounds.dropLast(1)) {
                    assertEquals(world, round.world)
                    assertTrue(round.targets.isNotEmpty() && round.targets.all { it.day == round.day && it in round.tray })
                    assertTrue((round.tray - round.targets.toSet()).none { it.day == round.day || it in world })
                    assertTrue(round.tray.size > round.targets.size)
                    assertEquals("Every day offers the same number of choices", rounds[0].tray.size, round.tray.size)
                    world = world + round.targets
                }
                assertTrue("Plants need land", Creation.LAND in rounds[2].targets)
                assertTrue(Creation.ADAM in rounds[5].targets)
                assertEquals(world, rounds.last().world)
            }
            deal(level, 1).first().tray.size
        }
        assertEquals("Older players choose from more", listOf(2, 4, 6), choices.values.toList())
    }

    @Test
    fun wrongDayIsRejectedAndTheLastPieceFinishesTheDay() {
        for (round in deal(Difficulty.LITTLE, 3).dropLast(1)) {
            assertEquals(false, round.place(round.tray.first { it !in round.targets }))
            val results = round.targets.map(round::place)
            assertEquals(List(results.size - 1) { null } + true, results)
            assertNull(round.place(round.tray.first()))
        }
        val shabbat = deal(Difficulty.LITTLE, 3).last()
        assertNull(shabbat.place(Creation.SUN))
        assertEquals(true, shabbat.rest())
        assertNull("The day ends once", shabbat.rest())
    }

    @Test
    fun oldestLevelMeetsLookalikesAndStampsKiTovAsWritten() {
        // Genesis 1:4, 10, 12, 18, 21 and 25. The second day has none and the third has two.
        assertEquals(listOf(1, 0, 2, 1, 1, 1), goodCounts)
        for (seed in 0 until 20) {
            val rounds = deal(Difficulty.BIG, seed)
            assertTrue(Creation.SUN in rounds[0].tray)
            assertTrue(Creation.LIGHT !in rounds[3].tray)
            for (round in rounds.dropLast(1)) {
                round.targets.forEach { assertNull(round.place(it)) }
                assertTrue(round.stamping)
                repeat(if (goodCounts[round.day - 1] == 0) 1 else 0) { round.stamp() }
                assertEquals(false, round.finishStamps())
                assertEquals(0, round.seals)
                repeat(goodCounts[round.day - 1]) { round.stamp() }
                assertEquals(true, round.finishStamps())
            }
        }
    }
}
