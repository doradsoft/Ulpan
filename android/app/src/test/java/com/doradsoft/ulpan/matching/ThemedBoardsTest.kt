package com.doradsoft.ulpan.matching

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.colors.*
import com.doradsoft.ulpan.counting.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ThemedBoardsTest {
    @Test
    fun variableBoardSizesPreserveGroupIdentityProgressAndReplay() {
        val pages = listOf(listOf(1, 2), listOf(1, 2, 3), listOf(2, 4, 6, 8))
        val game = object : MatchingGame<Int>(pages) {}
        var state = MatchState(29)
        repeat(10) {
            var count = 0
            val opening = game.first(state)
            for ((i, group) in pages.withIndex()) {
                assertEquals(i, state.page)
                val first = game.first(state)
                assertEquals(group, first.sorted())
                assertEquals(first, game.first(state.copy()))
                for ((slot, value) in first.withIndex()) {
                    state = game.pickFirst(state, slot)
                    state = game.pickSecond(state, game.second(state).indexOf(value))
                    assertEquals(++count, game.matchedCount(state))
                }
                assertTrue(game.solved(state))
                state = game.advance(state)
            }
            assertNotEquals(opening, game.first(state))
            assertEquals(game.total, count)
            assertEquals(MatchState(state.seed), state)
        }
        for (invalid in listOf(listOf(listOf(1, 1)), listOf(listOf(1), emptyList()))) {
            assertThrows(IllegalArgumentException::class.java) { object : MatchingGame<Int>(invalid) {} }
        }
    }

    @Test
    fun theIllustrationsKeepTheirExactCountsAndQualifications() {
        val groups = mapOf(
            1 to "SHAMASH ETROG LULAV",
            2 to "TABLETS WILLOWS TRUMPETS SHAVUOT EPHOD",
            3 to "HADAS MATZOT ROW_STONES",
            4 to "CORNERS CUPS ROWS RINGS HORNS",
            5 to "BOOKS BARS PILLARS",
            6 to "SIDE_BRANCHES WAGONS STACK",
            7 to "LAMPS OMER SHOFARS",
            8 to "THREADS HANUKKAH BOARDS",
            10 to "CURTAINS", 11 to "GOAT_CURTAINS", 12 to "STONES SHOWBREAD_LOAVES GILGAL",
        )
        val scores = groups.flatMap { (amount, names) -> names.split(" ").map { it to amount } }.toMap()
        assertEquals(scores, CountItem.entries.associate { it.name to it.amount })
        assertTrue(CountItem.entries.all {
            it.source.isNotBlank() && it.clue.text.isNotBlank() && it.spokenNumber.text.isNotBlank()
        })
        assertTrue("האחרון בלי שמש" in CountItem.HANUKKAH.clue.text)
        assertTrue("בלי תוספות" in CountItem.HADAS.clue.text)
        assertTrue("שולחן ערוך" in CountItem.MATZOT.clue.text)
    }

    @Test
    fun countSessionsSampleTheFullAgePoolWithoutRepeatingAClueOrOfferingTwoValidPartners() {
        for (age in Difficulty.entries) {
            val sessions = mutableSetOf<Set<CountItem>>()
            val seen = mutableSetOf<CountItem>()
            repeat(128) { seed ->
                val pages = countingBoards(age, Random(seed))
                val game = NumbersGame(age, Random(seed))
                assertEquals(listOf(4, 2, 2, 3)[age.ordinal], game.pages)
                assertEquals(pages.flatten().size, game.selection.size)
                sessions += game.selection
                for ((index, page) in pages.withIndex()) {
                    assertEquals(page.toSet(), game.first(MatchState(31, index)).toSet())
                    assertEquals(listOf(2, 3, 4, 4)[age.ordinal], page.size)
                    assertEquals(page.size, page.distinctBy { it.amount }.size)
                    if (age == Difficulty.TEEN) assertEquals(1, page.count { it.amount >= 10 })
                    assertTrue(page.all { it.source in game.prompts[index].sources.single() })
                    seen += page
                }
            }
            assertTrue(sessions.size > 100)
            assertEquals(CountItem.entries.filter { age >= Difficulty.BIG || it.amount <= 8 }.toSet(), seen)
        }
    }

    @Test
    fun everyPaintHasBothAHebrewNameAndAUniqueObject() {
        for (age in com.doradsoft.ulpan.Game.COLORS.levels) {
            val boards = colorBoards(age, Random(15))
            val game = ColorsGame(age, Random(15))
            assertEquals(boards.first().toSet(), game.opening)
            assertTrue((0..30).map { ColorsGame(age, Random(it)).opening }.distinct().size >= 5)
            assertEquals(4, game.pages)
            for ((page, cards) in boards.withIndex()) {
                val pictures = cards.first().picture
                assertTrue(cards.all { it.picture == pictures })
                assertEquals(cards.size, cards.distinctBy { it.paint.ink }.size)
                assertEquals(cards.size, cards.distinctBy { it.clue.text }.size)
                assertEquals(cards.size, cards.distinctBy { it.paint.drawable }.size)
                assertTrue(game.questions[page].instruction.text.contains(if (pictures) "חפץ" else "שם"))
            }
            val pairs = boards.flatten().groupBy { it.paint }
            assertTrue(pairs.values.all { pair -> pair.map { it.picture }.sorted() == listOf(false, true) })
            if (age >= Difficulty.BIG) assertEquals(Paint.entries.toSet(), pairs.keys)
        }
    }
}
