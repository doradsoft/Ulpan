package com.doradsoft.ulpan

import android.icu.util.HebrewCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameFilterTest {
    private val seasonal = GameFilter(seasonal = true)
    private val gateGames = listOf(Game.GATES, Game.TOUR, Game.TEMPLE)
    private val fractionGames = listOf(Game.FRACTIONS, Game.BASKET, Game.SCALES)
    private val tevetFast = HebrewDay(HebrewCalendar.TEVET, 10)

    @Test
    fun everySubcategoryBelongsToItsLabeledParent() {
        val hierarchy = mapOf(
            Category.MATH to setOf(Subcategory.ALGEBRA, Subcategory.GEOMETRY, Subcategory.FRACTIONS),
            Category.HEBREW to setOf(Subcategory.READING, Subcategory.WRITING),
            Category.TORAH to setOf(Subcategory.PARASHA, Subcategory.TANAKH, Subcategory.MISHNA, Subcategory.JERUSALEM),
            Category.LOGIC to setOf(Subcategory.PUZZLES),
            Category.SCIENCE to setOf(Subcategory.BIOLOGY, Subcategory.CHEMISTRY, Subcategory.PHYSICS),
        )
        assertEquals(hierarchy.keys, Category.entries.toSet())
        assertEquals(hierarchy.values.flatten().toSet(), Subcategory.entries.toSet())
        for ((parent, children) in hierarchy) {
            assertTrue(parent.label.isNotBlank())
            assertEquals(parent.name, children, parent.subcategories)
            for (child in children) {
                assertTrue(child.label.isNotBlank())
                assertEquals(child.name, parent, child.category)
            }
        }
    }

    @Test
    fun catalogDerivesCategoriesFromTheAssignedSubcategories() {
        val assignments = mapOf(
            Game.GATES to setOf(Subcategory.JERUSALEM, Subcategory.READING),
            Game.TOUR to setOf(Subcategory.JERUSALEM),
            Game.TEMPLE to setOf(Subcategory.JERUSALEM, Subcategory.MISHNA),
            Game.FRACTIONS to setOf(Subcategory.FRACTIONS),
            Game.BASKET to setOf(Subcategory.FRACTIONS),
            Game.SCALES to setOf(Subcategory.FRACTIONS),
        )
        assertEquals(assignments, Game.entries.associateWith { it.subcategories })
        for ((game, children) in assignments) {
            assertEquals(game.name, children.map { it.category }.toSet(), game.categories)
        }
    }

    @Test
    fun selectingAParentIncludesAllItsGamesWhileAChildExcludesItsSiblings() {
        val byParent = mapOf(
            Category.MATH to fractionGames,
            Category.HEBREW to listOf(Game.GATES),
            Category.TORAH to gateGames,
            Category.LOGIC to emptyList<Game>(),
            Category.SCIENCE to emptyList<Game>(),
        )
        val byChild = mapOf(
            Subcategory.FRACTIONS to fractionGames,
            Subcategory.READING to listOf(Game.GATES),
            Subcategory.JERUSALEM to gateGames,
            Subcategory.MISHNA to listOf(Game.TEMPLE),
        )
        for ((parent, games) in byParent) {
            val filter = GameFilter(selected = true, subcategories = parent.subcategories)
            assertEquals(parent.name, games, filter.games(tevetFast))
            for (child in parent.subcategories) {
                val narrowed = filter.copy(subcategories = setOf(child))
                assertEquals(child.name, byChild[child].orEmpty(), narrowed.games(tevetFast))
            }
        }
    }

    @Test
    fun sectionsFollowEnumOrderAndRepeatMultiTaggedGamesOnlyForDisplay() {
        val filter = GameFilter()
        val games = filter.games(tevetFast)
        val sections = filter.sections(games)
        assertEquals(listOf(Category.MATH, Category.HEBREW, Category.TORAH), sections.keys.toList())
        assertEquals(mapOf(Subcategory.FRACTIONS to fractionGames), sections[Category.MATH])
        assertEquals(mapOf(Subcategory.READING to listOf(Game.GATES)), sections[Category.HEBREW])
        val torah = sections.getValue(Category.TORAH)
        assertEquals(listOf(Subcategory.MISHNA, Subcategory.JERUSALEM), torah.keys.toList())
        assertEquals(listOf(Game.TEMPLE), torah[Subcategory.MISHNA])
        assertEquals(gateGames, torah[Subcategory.JERUSALEM])
        assertEquals(Game.entries, games)
    }

    @Test
    fun sectionsHideUnselectedRowsAndRowsEmptiedByAgeOrSeason() {
        val filter = GameFilter(
            selected = true, seasonal = true, ages = setOf(Difficulty.LITTLE),
            subcategories = setOf(Subcategory.READING, Subcategory.MISHNA, Subcategory.FRACTIONS),
        )
        assertEquals(
            mapOf(Category.HEBREW to mapOf(Subcategory.READING to listOf(Game.GATES))),
            filter.sections(filter.games(tevetFast)),
        )
        assertTrue(filter.sections(filter.games(tevetFast.copy(day = 11))).isEmpty())
    }

    @Test
    fun threeWeeksIncludeEveryDayFromSeventeenthOfTammuzThroughNinthOfAv() {
        val days = (17..29).map { HebrewDay(HebrewCalendar.TAMUZ, it) } +
            (1..9).map { HebrewDay(HebrewCalendar.AV, it) }
        for (date in days) {
            assertEquals(date.toString(), gateGames, seasonal.games(date))
        }
        assertEquals(emptyList<Game>(), seasonal.games(HebrewDay(HebrewCalendar.TAMUZ, 16)))
        assertEquals(emptyList<Game>(), seasonal.games(HebrewDay(HebrewCalendar.AV, 10)))
    }

    @Test
    fun singleDayOccasionsShowOnlyTheirOwnGames() {
        val occasions = mapOf(
            HebrewDay(HebrewCalendar.IYAR, 28) to listOf(Game.GATES, Game.TOUR),
            HebrewDay(HebrewCalendar.SIVAN, 6) to listOf(Game.FRACTIONS),
        )
        for ((date, games) in occasions) {
            assertEquals(date.toString(), games, seasonal.games(date))
            assertEquals(emptyList<Game>(), seasonal.games(date.copy(day = date.day - 1)))
            assertEquals(emptyList<Game>(), seasonal.games(date.copy(day = date.day + 1)))
        }
    }

    @Test
    fun tevetStartsAWeekEarlyAndIncludesTheFast() {
        for (day in 2..11) {
            val expected = if (day in 3..10) gateGames else emptyList()
            assertEquals("Tevet $day", expected, seasonal.games(tevetFast.copy(day = day)))
        }
    }

    @Test
    fun adarAndElulStartOnTheFirstDayOfRoshChodeshAndSpanMonthAndYearChanges() {
        fun on(month: Int, day: Int) = seasonal.games(HebrewDay(month, day))
        val adar = listOf(Game.BASKET)
        assertTrue(on(HebrewCalendar.SHEVAT, 29).isEmpty())
        assertEquals(adar, on(HebrewCalendar.SHEVAT, 30))
        assertEquals(adar, on(HebrewCalendar.ADAR_1, 1))
        assertEquals(adar, on(HebrewCalendar.ADAR_1, 30))
        assertEquals(adar, on(HebrewCalendar.ADAR, 1))
        assertEquals(adar, on(HebrewCalendar.ADAR, 29))
        assertTrue(on(HebrewCalendar.NISAN, 1).isEmpty())
        val highHolidays = listOf(Game.SCALES)
        assertTrue(on(HebrewCalendar.AV, 29).isEmpty())
        assertEquals(highHolidays, on(HebrewCalendar.AV, 30))
        assertEquals(highHolidays, on(HebrewCalendar.ELUL, 1))
        assertEquals(highHolidays, on(HebrewCalendar.ELUL, 29))
        assertEquals(highHolidays, on(HebrewCalendar.TISHRI, 1))
        assertEquals(highHolidays, on(HebrewCalendar.TISHRI, 10))
        assertTrue(on(HebrewCalendar.TISHRI, 11).isEmpty())
    }

    @Test
    fun eitherTheDateOrTheWeeklyReadingCanMatchAndOtherFiltersStillApply() {
        fun games(year: Int, month: Int, day: Int) = seasonal.games(HebrewDay.inYear(year, month, day))
        assertEquals(listOf(Game.FRACTIONS), games(5786, HebrewCalendar.HESHVAN, 11))
        assertEquals(listOf(Game.SCALES), games(5786, HebrewCalendar.IYAR, 8)) // second of a double portion
        assertTrue(games(5787, HebrewCalendar.IYAR, 8).isEmpty())
        assertEquals(listOf(Game.TEMPLE, Game.BASKET), games(5787, HebrewCalendar.ADAR_1, 6))
        val shoftim = HebrewDay.inYear(5786, HebrewCalendar.ELUL, 2)
        assertEquals(listOf(Game.GATES, Game.TOUR, Game.SCALES), seasonal.games(shoftim))
        val math = seasonal.copy(selected = true, subcategories = Category.MATH.subcategories)
        assertEquals(listOf(Game.SCALES), math.games(shoftim))
        assertTrue(math.copy(ages = setOf(Difficulty.BABY)).games(shoftim).isEmpty())
        assertEquals(listOf(Game.SCALES), seasonal.games(shoftim.copy(parashot = setOf(Parasha.KEDOSHIM))))
    }

    @Test
    fun emptyOrInactiveSelectionsLeaveAllGamesAndSupportedLevelsAvailable() {
        val inactive = GameFilter(subcategories = Category.MATH.subcategories, ages = setOf(Difficulty.BABY))
        val allSections = GameFilter().sections(Game.entries)
        for (filter in listOf(GameFilter(), GameFilter(selected = true), inactive)) {
            assertEquals(Game.entries, filter.games(tevetFast))
            assertEquals(allSections, filter.sections(Game.entries))
            for (game in Game.entries) assertEquals(game.levels, filter.levelsFor(game))
        }
        assertEquals(gateGames, inactive.copy(seasonal = true).games(tevetFast))
    }

    @Test
    fun eachAgeOffersOnlyGamesThatSupportIt() {
        val supported = mapOf(
            Difficulty.BABY to listOf(Game.GATES),
            Difficulty.LITTLE to listOf(Game.GATES, Game.TOUR) + fractionGames,
            Difficulty.BIG to Game.entries,
            Difficulty.TEEN to listOf(Game.TOUR, Game.TEMPLE) + fractionGames,
        )
        for ((level, games) in supported) {
            val filter = GameFilter(selected = true, ages = setOf(level))
            assertEquals(level.name, games, filter.games(tevetFast))
        }
    }

    @Test
    fun overlappingSubcategoriesAndLevelsMatchOnceInCatalogOrder() {
        val filter = GameFilter(
            selected = true,
            subcategories = setOf(Subcategory.MISHNA, Subcategory.READING, Subcategory.JERUSALEM),
            ages = setOf(Difficulty.TEEN, Difficulty.LITTLE),
        )
        assertEquals(gateGames, filter.games(tevetFast))
        assertEquals(setOf(Difficulty.LITTLE), filter.levelsFor(Game.GATES))
        assertEquals(setOf(Difficulty.LITTLE, Difficulty.TEEN), filter.levelsFor(Game.TOUR))
        assertEquals(setOf(Difficulty.TEEN), filter.levelsFor(Game.TEMPLE))
        assertEquals(setOf(Difficulty.LITTLE, Difficulty.TEEN), filter.levelsFor(Game.FRACTIONS))
    }

    @Test
    fun subcategoryAgeAndSeasonMustAllMatchEvenWhenThatLeavesNoGames() {
        val bySubcategory = GameFilter(
            selected = true,
            subcategories = setOf(Subcategory.FRACTIONS, Subcategory.MISHNA, Subcategory.READING),
        )
        assertEquals(listOf(Game.GATES, Game.TEMPLE) + fractionGames, bySubcategory.games(tevetFast))
        val younger = bySubcategory.copy(ages = setOf(Difficulty.BABY, Difficulty.LITTLE))
        assertEquals(listOf(Game.GATES) + fractionGames, younger.games(tevetFast))
        assertEquals(emptySet<Difficulty>(), younger.levelsFor(Game.TEMPLE))
        val combined = younger.copy(seasonal = true)
        assertEquals(listOf(Game.GATES), combined.games(tevetFast))
        val shavuot = HebrewDay(HebrewCalendar.SIVAN, 6)
        assertEquals(listOf(Game.FRACTIONS), combined.games(shavuot))
        assertEquals(emptyList<Game>(), combined.copy(ages = setOf(Difficulty.BABY)).games(shavuot))
    }
}
