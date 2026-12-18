package com.doradsoft.ulpan.pictures

import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class PictureRoundTest {
    private val noach = HebrewDay(HebrewCalendar.HESHVAN, 4, setOf(Parasha.NOACH))

    @Test
    fun everyPictureHasDistinctVisibleTargetsAndNoFalseDifferences() {
        for (level in Difficulty.entries) for (game in listOf(Game.HIDDEN, Game.DIFFERENCE)) {
            repeat(20) { seed ->
                val rounds = pictureRounds(game, level, Random(seed), noach)
                assertEquals(3, rounds.distinctBy { it.scene }.size)
                assertTrue(rounds.first().scene.matches(noach))
                for (round in rounds) {
                    val all = round.targets + round.decoration
                    assertEquals(2 + level.ordinal, round.targets.size)
                    assertEquals(all.size, all.distinctBy { it.figure }.size)
                    assertTrue(round.decoration.all { it.side == null })
                    if (game == Game.DIFFERENCE) {
                        assertEquals(setOf(0, 1), round.targets.map { it.side }.toSet())
                        assertTrue(round.targets.all { it.onSide(0) != it.onSide(1) })
                        assertEquals((level.ordinal - 1).coerceAtLeast(0), round.targets.count { it.replacement != null })
                    } else assertTrue(round.targets.all { it.onSide(0) == it.figure })
                    val radius = round.size / 2
                    for ((i, detail) in all.withIndex()) {
                        val x = detail.spot.x / 100f
                        val y = detail.spot.y / 100f
                        val margin = radius * round.scene.aspect
                        assertTrue(x in radius..1 - radius && y in margin..1 - margin)
                        assertEquals(i.takeIf { i < round.targets.size }, round.hit(x, y, .08f))
                        for (other in all.drop(i + 1)) assertTrue(round.distance(other.spot, x, y) > round.size)
                    }
                    assertNull(round.hit(0f, 0f, .08f))
                }
            }
        }
    }

    @Test
    fun matchingOccasionOrReadingLeadsAndReplayVariesCluesAndLocations() {
        val dates = mapOf(
            HebrewDay(HebrewCalendar.NISAN, 15) to PictureScene.CAMP,
            HebrewDay(HebrewCalendar.TISHRI, 16) to PictureScene.HARVEST,
            HebrewDay(HebrewCalendar.TEVET, 4, setOf(Parasha.VAYIGASH)) to PictureScene.GIFTS,
        )
        for ((date, expected) in dates) {
            fun deal(seed: Int) = pictureRounds(Game.HIDDEN, Difficulty.BIG, Random(seed), date).first()
            val first = deal(0)
            assertEquals(expected, first.scene)
            assertEquals(first.targets, deal(0).targets)
            assertNotEquals(first.targets, deal(1).targets)
        }
    }

    @Test
    fun everyGenesisPortionHasItsOwnBibleOnSiteIllustration() {
        val backgrounds = Parasha.entries.takeWhile { it != Parasha.SHEMOT }.map { reading ->
            val scene = PictureScene.entries.single { reading in it.readings && it.aspect == 16f / 9f }
            val date = HebrewDay(HebrewCalendar.HESHVAN, 4, setOf(reading))
            val deals = (1..12).map { pictureRounds(Game.HIDDEN, Difficulty.BIG, Random(it), date)
                .single { round -> round.scene == scene } }
            assertTrue(deals.distinctBy { it.targets.map { t -> t.spot } }.size > 1)
            assertTrue(deals.distinctBy { it.targets.map { t -> t.figure }.toSet() }.size > 1)
            scene.background
        }
        assertEquals(12, backgrounds.distinct().size)
    }
}
