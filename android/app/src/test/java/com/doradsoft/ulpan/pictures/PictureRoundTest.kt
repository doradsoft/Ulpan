package com.doradsoft.ulpan.pictures

import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.*
import kotlin.math.hypot
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class PictureRoundTest {
    @Test
    fun bibleOnSiteCaptionsKeepTheVowelsCantillationAndCommentary() {
        val scenes = PictureScene.entries.filter { it.caption != null }
        assertEquals(32, scenes.size)
        assertEquals(scenes.size, scenes.map { it.description }.distinct().size)
        assertEquals("אֶת־קַשְׁתִּ֕י נָתַ֖תִּי בֶּֽעָנָ֑ן", PictureScene.RAINBOW.caption)
        assertTrue(PictureScene.CAMELS.caption!!.endsWith("(רמב\"ן)"))
        assertTrue(PictureScene.DOE.caption!!.endsWith("וְתָשׁוּב לִמְעוֹנָהּ"))
        assertTrue(PictureScene.SINAI.caption!!.endsWith("מכילתא: רואין דבר של אש יוצא מפי הגבורה"))
    }

    @Test
    fun detailsAndSourceSamplesFitTheirPaintings() {
        for (scene in PictureScene.entries) {
            assertTrue(scene.details.count { it.change != null } >= 6)
            for ((i, d) in scene.details.withIndex()) {
                val message = "$scene / ${d.name.text}"
                fun fits(x: Int, y: Int) {
                    assertTrue(message, x in d.rx..(scene.width - d.rx))
                    assertTrue(message, y in d.ry..(scene.height - d.ry))
                }
                fits(d.x, d.y)
                when (val change = d.change) {
                    is Change.Copy -> fits(change.x, change.y)
                    is Change.Tint -> {
                        assertEquals(0, change.outline.size % 2)
                        for ((x, y) in change.outline.chunked(2)) {
                            assertTrue(message, x in d.x - d.rx..d.x + d.rx)
                            assertTrue(message, y in d.y - d.ry..d.y + d.ry)
                        }
                    }
                    else -> Unit
                }
                for (other in scene.details.drop(i + 1)) {
                    val distance = hypot((other.x - d.x).toFloat(), (other.y - d.y).toFloat())
                    assertTrue("$message and ${other.name.text}", distance >= 70)
                }
            }
        }
    }

    @Test
    fun bothGamesVaryTheActualDetailsAndKeepEveryTargetPlayableAtEveryAge() {
        for (scene in PictureScene.entries) for (level in Difficulty.entries) for (compare in listOf(false, true)) {
            fun deal(seed: Int) = PictureRound(scene, compare, level, Random(seed))
            val deals = (0..20).map(::deal)
            assertEquals(deals.first().targets, deal(0).targets)
            assertTrue(deals.distinctBy { it.targets.toSet() }.size > 1)
            if (compare) assertEquals(setOf(0, 1), deals.map { it.alteredSide }.toSet())
            for (round in deals) {
                assertEquals(compare, round.alteredSide != null)
                assertEquals(2 + level.ordinal, round.targets.distinct().size)
                if (compare) assertTrue(round.targets.all { it.change != null })
                else assertEquals(round.targets.map { it.name }, round.readings)
                for ((i, target) in round.targets.withIndex()) {
                    assertTrue(target in scene.details)
                    assertEquals(i, round.hit(target.x.toFloat() / scene.width, target.y.toFloat() / scene.height, .08f))
                }
            }
        }
    }

    @Test
    fun matchingOccasionOrReadingLeadsAndScenesDoNotRepeat() {
        val dates = mapOf(
            HebrewDay(HebrewCalendar.TISHRI, 16) to PictureScene.HARVEST,
            HebrewDay(HebrewCalendar.TEVET, 4, setOf(Parasha.VAYIGASH)) to PictureScene.GIFTS,
        )
        for ((date, expected) in dates) {
            val scenes = dealScenes(Random(0), date)
            assertEquals(expected, scenes.first())
            assertEquals(3, scenes.distinct().size)
        }
    }

    @Test
    fun exodusPaintingsRotateWithinTheirPortionAndHoliday() {
        val exodus = PictureScene.entries.filter { it.caption != null && " · שמות " in it.story }
        assertEquals(20, exodus.map { it.background }.distinct().size)
        assertTrue(exodus.all { it.aspect == 16f / 9f })
        val portions = mapOf(Parasha.SHEMOT to 5, Parasha.VAERA to 4, Parasha.BO to 3,
            Parasha.BESHALACH to 6, Parasha.YITRO to 3)
        for ((portion, count) in portions) {
            assertEquals(count, exodus.count { portion in it.readings })
        }
        assertEquals(setOf(Parasha.YITRO, Parasha.BESHALACH), PictureScene.EAGLE.readings)
        val pesach = HebrewDay(HebrewCalendar.NISAN, 15)
        val days = portions.keys.map { HebrewDay(HebrewCalendar.TEVET, 4, setOf(it)) } + pesach
        for (day in days) {
            val expected = PictureScene.entries.filter { it.matches(day) }.toSet()
            val deals = List(64) { dealScenes(Random(it), day) }
            assertTrue(deals.all { it.distinct().size == 3 })
            assertEquals(expected, deals.flatten().toSet())
        }
        assertTrue(PictureScene.CAMP.matches(pesach))
        assertTrue(PictureScene.SEA_CROSSING.matches(pesach))
    }

    @Test
    fun everyGenesisPortionHasItsOwnBibleOnSiteIllustration() {
        val backgrounds = Parasha.entries.takeWhile { it != Parasha.SHEMOT }.map { reading ->
            PictureScene.entries.single { reading in it.readings && it.aspect == 16f / 9f }.background
        }
        assertEquals(12, backgrounds.distinct().size)
    }
}
