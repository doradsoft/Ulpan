package com.doradsoft.ulpan

import com.doradsoft.ulpan.creation.Creation
import com.doradsoft.ulpan.creation.CreationRound
import com.doradsoft.ulpan.creation.creationRounds
import com.doradsoft.ulpan.creation.goodCounts
import com.doradsoft.ulpan.creation.twilightAdditions
import com.doradsoft.ulpan.creation.twilightGifts
import com.doradsoft.ulpan.creation.twilightQuestion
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
                assertEquals(if (level == Difficulty.BIG) listOf(6) else emptyList<Int>(),
                    rounds.filter { it.gifts.isNotEmpty() }.map { it.day })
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
                if (round.day == 6) {
                    assertNull(round.finishStamps())
                    assertTrue(round.twilight)
                } else assertEquals(true, round.finishStamps())
            }
        }
    }

    @Test
    fun twilightShufflesOnlyTheTenAndKeepsBothAdditionsSeparate() {
        assertEquals(listOf("פי הארץ", "פי הבאר", "פי האתון", "הקשת", "המן", "המטה", "השמיר", "הכתב", "המכתב", "הלוחות"),
            twilightGifts.map { it.name.text })
        assertEquals(10, twilightGifts.map { it.art }.distinct().size)
        assertEquals(2, twilightAdditions.size)
        assertTrue(twilightAdditions.all { it.text.startsWith("ויש אומרים") })
        val arrangements = (0..8).map { seed ->
            val sixth = deal(Difficulty.BIG, seed)[5]
            assertEquals(twilightGifts.toSet(), sixth.gifts.toSet())
            assertEquals(sixth.gifts, deal(Difficulty.BIG, seed)[5].gifts)
            assertTrue(sixth.readings.containsAll(twilightAdditions + twilightQuestion))
            assertTrue(sixth.gifts.all { it.name in sixth.readings && it.detail in sixth.readings })
            sixth.gifts
        }
        assertTrue(arrangements.distinct().size > 1)
    }

    @Test
    fun sixthDayWaitsForDistinctDiscoveriesAndAnExplicitChoiceToWelcomeShabbat() {
        val days = deal(Difficulty.BIG, 71)
        val sixth = days[5]
        sixth.targets.forEach { sixth.place(it) }
        assertNull(sixth.discover(3))
        assertEquals(false, sixth.finishStamps())
        assertFalse(sixth.twilight)
        sixth.stamp()
        assertNull(sixth.finishStamps())
        assertEquals(twilightQuestion, sixth.question)
        assertEquals("אבות ה׳, ו׳", sixth.source)
        assertNull(sixth.discover(10))
        for (index in sixth.gifts.indices) {
            assertFalse(sixth.allFound)
            assertNull(sixth.finishTwilight())
            sixth.hint!!.toggle()
            assertEquals(index, sixth.hintedLight)
            assertEquals(sixth.gifts[index], sixth.discover(index))
            assertNull(sixth.hintedLight)
            val progress = sixth.progressValue
            assertEquals(sixth.gifts[index], sixth.discover(index))
            assertEquals(progress, sixth.progressValue)
            assertEquals(index + 1, sixth.discoveries.size)
        }
        assertTrue(sixth.allFound)
        assertEquals(sixth.gifts.last(), sixth.selectedGift)
        assertEquals(sixth.gifts[1], sixth.discover(1))
        assertTrue(sixth.allFound)
        assertEquals(days.last().world, sixth.world + sixth.placed)
        assertEquals(true, sixth.finishTwilight())
        assertNull(sixth.finishTwilight())
        assertNull(sixth.discover(3))
        assertEquals(true, days.last().rest())
    }
}
