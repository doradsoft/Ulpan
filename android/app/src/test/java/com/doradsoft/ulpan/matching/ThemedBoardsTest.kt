package com.doradsoft.ulpan.matching

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.colors.*
import com.doradsoft.ulpan.counting.*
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
    fun numbersNeverHaveTwoValidPartnersAndEveryAgeGetsTheMainExamples() {
        val required = mapOf(CountItem.THREADS to 8, CountItem.CORNERS to 4,
            CountItem.SIDE_BRANCHES to 6, CountItem.HANUKKAH to 8)
        for (age in Difficulty.entries) {
            val pages = countingBoards(age)
            val game = NumbersGame(age)
            assertEquals(pages.size, game.pages)
            val cards = pages.flatten()
            required.forEach { (item, count) ->
                assertTrue(item in cards)
                assertEquals(count, item.amount)
            }
            for (page in pages) {
                assertEquals(page.size, page.distinctBy { it.amount }.size)
                assertTrue(page.size in 2..4)
                assertTrue(page.all { it.clue.text.isNotBlank() && it.spokenNumber.text.isNotBlank() })
            }
        }
    }

    @Test
    fun everyPaintHasBothAHebrewNameAndAUniqueObject() {
        for (age in com.doradsoft.ulpan.Game.COLORS.levels) {
            val boards = colorBoards(age)
            val game = ColorsGame(age)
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
