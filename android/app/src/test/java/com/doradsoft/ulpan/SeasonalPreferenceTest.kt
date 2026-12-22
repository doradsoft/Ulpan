package com.doradsoft.ulpan

import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.blessings.Blessing
import com.doradsoft.ulpan.blessings.Food
import com.doradsoft.ulpan.blessings.foodBoards
import com.doradsoft.ulpan.colors.Paint
import com.doradsoft.ulpan.colors.colorBoards
import com.doradsoft.ulpan.counting.CountItem
import com.doradsoft.ulpan.counting.countingBoards
import com.doradsoft.ulpan.perception.Animal
import com.doradsoft.ulpan.perception.RoleClue
import com.doradsoft.ulpan.perception.TableSetting
import com.doradsoft.ulpan.perception.animalSilhouetteRounds
import com.doradsoft.ulpan.perception.arkRounds
import com.doradsoft.ulpan.perception.plateRounds
import com.doradsoft.ulpan.perception.rolesRounds
import com.doradsoft.ulpan.perception.sizeRounds
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class SeasonalPreferenceTest {
    private fun dayOf(month: Int, day: Int, vararg parashot: Parasha) =
        HebrewDay(month, day, parashot.toSet(), shortKislev = false)

    @Test
    fun numbersPreferOccasionAndParashaItemsWhilePreservingDistinctAmountsAndBackfill() {
        val hanukkah = HebrewDay.inYear(5786, HebrewCalendar.KISLEV, 25)
        val sukkot = HebrewDay.inYear(5786, HebrewCalendar.TISHRI, 15)
        for (level in Difficulty.entries) {
            for (seed in 0..20) {
                val boards = countingBoards(level, Random(seed), hanukkah)
                val first = boards.first()
                assertEquals(first.size, first.map { it.amount }.distinct().size)
                assertTrue("Expected a Chanukah-related count item on board 1 ($level)",
                    first.any { it.matches(hanukkah) })
                if (level == Difficulty.TEEN) {
                    assertEquals(1, first.count { it.amount >= 10 })
                    assertEquals(3, first.count { it.matches(hanukkah) })
                }
                val sukkotFirst = countingBoards(level, Random(seed), sukkot).first()
                assertTrue("Expected a Sukkot-related count item on board 1 ($level)",
                    sukkotFirst.any { it.matches(sukkot) })
            }
        }
        // Backfill works cleanly when no count items match the current week.
        val quiet = dayOf(HebrewCalendar.SHEVAT, 10, Parasha.BESHALACH)
        val quietBoards = countingBoards(Difficulty.BIG, Random(7), quiet)
        assertEquals(2, quietBoards.size)
        assertEquals(8, quietBoards.flatten().distinct().size)
    }

    @Test
    fun animalGamesPreferMatchingParashaAndHolidayAnimals() {
        val chayeiSara = dayOf(HebrewCalendar.HESHVAN, 20, Parasha.CHAYEI_SARA)
        val pesach = HebrewDay.inYear(5786, HebrewCalendar.NISAN, 15)
        for (seed in 0..20) {
            val silhouettes = animalSilhouetteRounds(Difficulty.BABY, Random(seed), chayeiSara)
            assertTrue(silhouettes.first().items.any { it.image == Animal.CAMEL.image })
            assertEquals(5, silhouettes.size)

            val ark = arkRounds(Difficulty.LITTLE, Random(seed), pesach)
            val firstArk = ark.first().pieces.toSet()
            assertTrue(Animal.SHEEP in firstArk && Animal.GOAT in firstArk)

            val sizes = sizeRounds(Difficulty.BIG, Random(seed), pesach)
            assertTrue(sizes.first().animals.any { it.matches(pesach) })
        }
    }

    @Test
    fun blessingsColorsRolesAndPlatesPreferMatchingSeasonalItems() {
        val highHolidays = HebrewDay.inYear(5786, HebrewCalendar.TISHRI, 1)
        val hanukkah = HebrewDay.inYear(5786, HebrewCalendar.KISLEV, 25)
        val pesach = HebrewDay.inYear(5786, HebrewCalendar.NISAN, 15)
        val naso = dayOf(HebrewCalendar.SIVAN, 10, Parasha.NASO)
        val vayera = dayOf(HebrewCalendar.HESHVAN, 15, Parasha.VAYERA)

        for (seed in 0..20) {
            val blessings = foodBoards(Difficulty.BIG, seed, highHolidays)
            assertTrue(blessings.first().any { it == Food.APPLE || it == Food.POMEGRANATE })
            assertEquals(4, blessings.first().map { it.blessing }.distinct().size)

            val colors = colorBoards(Difficulty.BABY, Random(seed), hanukkah)
            assertTrue(colors.first().any { it.paint == Paint.BLUE })

            val roles = rolesRounds(Difficulty.LITTLE, Random(seed), naso)
            val firstRoles = roles.first().pieces.toSet()
            assertTrue(RoleClue.BLESSING in firstRoles)
            assertTrue(RoleClue.CARRIER in firstRoles)

            val pesachPlates = plateRounds(Difficulty.BIG, Random(seed), pesach)
            assertEquals(TableSetting.EGG, pesachPlates.first().setting)
            assertTrue(pesachPlates.any { it.setting == TableSetting.BREAD })

            val vayeraPlates = plateRounds(Difficulty.BIG, Random(seed), vayera)
            assertTrue(vayeraPlates.first().setting in setOf(TableSetting.BREAD, TableSetting.CAKE))
        }
        // Verify variety stays intact among multiple matching items.
        val openingBlessingFoods = (0..30).map {
            foodBoards(Difficulty.LITTLE, it, highHolidays).first().first { f -> f.blessing == Blessing.TREE }
        }.toSet()
        assertEquals(setOf(Food.APPLE, Food.POMEGRANATE), openingBlessingFoods)
    }
}
