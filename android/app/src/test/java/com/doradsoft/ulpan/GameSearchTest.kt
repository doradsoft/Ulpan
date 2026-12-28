package com.doradsoft.ulpan

import android.icu.util.HebrewCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSearchTest {
    private val tevet = HebrewDay(HebrewCalendar.TEVET, 10)

    @Test
    fun matchingIgnoresMarksCaseAndExtraWhitespaceOnEitherSide() {
        assertEquals("שערי ירושלים", "  שַׁעֲרֵי\t יְרוּשָׁלַיִם ".titleSearchKey())
        assertEquals("hello world", "  Hello  \u00a0WORLD ".titleSearchKey())
        val games = GameFilter().games(tevet)
        assertEquals(listOf(Game.GATES), games.matchingTitles("שַׁעֲרֵי יְרוּשָׁלַיִם"))
        assertEquals(listOf(Game.GATES), games.matchingTitles("  עֲרֵי    יְרוּ "))
        assertTrue(games.matchingTitles("חברו בקו כל שער לשמו").isEmpty()) // Subtitle
        for (empty in listOf("", "   ", "\u05B7\u05BC \u0591")) assertEquals(games, games.matchingTitles(empty))
    }

    @Test
    fun searchFindsSeriesMembersAndUsesTheFilteredCatalogBeforeGrouping() {
        val math = GameFilter(selected = true, subcategories = setOf(Subcategory.ARITHMETIC))
        val games = math.games(tevet)
        assertEquals(GameSeries.SHELF_MATH.games, games.matchingTitles("עַל הַמַּדָּף"))
        assertTrue(games.matchingTitles("שערי ירושלים").isEmpty())
        assertEquals(listOf(Game.SHELF_NUMBERS, Game.SHELF_ADD),
            math.copy(age = Difficulty.LITTLE).games(tevet).matchingTitles("המדף"))
        val seasonal = GameFilter(seasonal = true)
        assertEquals(listOf(Game.GATES), seasonal.games(tevet).matchingTitles("שערי ירושלים"))
        assertTrue(seasonal.games(HebrewDay(HebrewCalendar.TEVET, 12)).matchingTitles("שערי ירושלים").isEmpty())
        val otherLanguage = GameFilter(languages = LanguageSelection(StudyLanguage.RUSSIAN))
        assertTrue(otherLanguage.games(tevet).matchingTitles("אנגלית").isEmpty())
        assertTrue(GameFilter().games(tevet, setOf(Game.TOUR)).matchingTitles("שערי ירושלים").isEmpty())
    }
}
