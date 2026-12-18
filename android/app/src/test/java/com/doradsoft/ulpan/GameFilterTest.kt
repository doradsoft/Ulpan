package com.doradsoft.ulpan

import android.icu.util.HebrewCalendar
import org.junit.Assert.assertEquals
import org.junit.Test

class GameFilterTest {
    private val seasonal = GameFilter(seasonal = true)
    private val gateGames = listOf(Game.GATES, Game.TOUR, Game.TEMPLE)
    private val tevetFast = HebrewDay(HebrewCalendar.TEVET, 10)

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
            tevetFast to gateGames,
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
    fun emptyOrInactiveSelectionsLeaveAllGamesAndSupportedLevelsAvailable() {
        val inactive = GameFilter(categories = setOf(Category.MATH), ages = setOf(Difficulty.BABY))
        for (filter in listOf(GameFilter(), GameFilter(selected = true), inactive)) {
            assertEquals(Game.entries, filter.games(tevetFast))
            for (game in Game.entries) assertEquals(game.levels, filter.levelsFor(game))
        }
        assertEquals(gateGames, inactive.copy(seasonal = true).games(tevetFast))
    }

    @Test
    fun eachAgeOffersOnlyGamesThatSupportIt() {
        val supported = mapOf(
            Difficulty.BABY to listOf(Game.GATES),
            Difficulty.LITTLE to listOf(Game.GATES, Game.TOUR, Game.FRACTIONS),
            Difficulty.BIG to Game.entries,
            Difficulty.TEEN to listOf(Game.TOUR, Game.TEMPLE, Game.FRACTIONS),
        )
        for ((level, games) in supported) {
            val filter = GameFilter(selected = true, ages = setOf(level))
            assertEquals(level.name, games, filter.games(tevetFast))
        }
    }

    @Test
    fun overlappingCategoriesAndLevelsMatchOnceInCatalogOrder() {
        val filter = GameFilter(
            selected = true,
            categories = setOf(Category.MISHNA, Category.READING, Category.JERUSALEM),
            ages = setOf(Difficulty.TEEN, Difficulty.LITTLE),
        )
        assertEquals(gateGames, filter.games(tevetFast))
        assertEquals(setOf(Difficulty.LITTLE), filter.levelsFor(Game.GATES))
        assertEquals(setOf(Difficulty.LITTLE, Difficulty.TEEN), filter.levelsFor(Game.TOUR))
        assertEquals(setOf(Difficulty.TEEN), filter.levelsFor(Game.TEMPLE))
        assertEquals(setOf(Difficulty.LITTLE, Difficulty.TEEN), filter.levelsFor(Game.FRACTIONS))
    }

    @Test
    fun categoryAgeAndSeasonMustAllMatchEvenWhenThatLeavesNoGames() {
        val byCategory = GameFilter(
            selected = true,
            categories = setOf(Category.MATH, Category.MISHNA, Category.READING),
        )
        assertEquals(listOf(Game.GATES, Game.TEMPLE, Game.FRACTIONS), byCategory.games(tevetFast))
        val younger = byCategory.copy(ages = setOf(Difficulty.BABY, Difficulty.LITTLE))
        assertEquals(listOf(Game.GATES, Game.FRACTIONS), younger.games(tevetFast))
        assertEquals(emptySet<Difficulty>(), younger.levelsFor(Game.TEMPLE))
        val combined = younger.copy(seasonal = true)
        assertEquals(listOf(Game.GATES), combined.games(tevetFast))
        val shavuot = HebrewDay(HebrewCalendar.SIVAN, 6)
        assertEquals(listOf(Game.FRACTIONS), combined.games(shavuot))
        assertEquals(emptyList<Game>(), combined.copy(ages = setOf(Difficulty.BABY)).games(shavuot))
    }
}
