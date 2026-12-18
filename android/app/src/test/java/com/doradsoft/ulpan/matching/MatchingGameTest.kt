package com.doradsoft.ulpan.matching

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.gates.Gate
import com.doradsoft.ulpan.gates.JerusalemGatesGame
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchingGameTest {
    private val items = ('a'..'h').toList()
    private val game = object : MatchingGame<Char>(items, boardSize = 4) {}

    @Test
    fun gateDifficultyChangesGroupSizeButStillDealsEveryGate() {
        for ((level, counts) in mapOf(
            Difficulty.BABY to listOf(2, 2, 2, 2),
            Difficulty.LITTLE to listOf(3, 3, 2),
            Difficulty.BIG to listOf(4, 4),
        )) {
            val gates = JerusalemGatesGame(level)
            val pages = List(gates.pages) { gates.first(MatchState(seed = 7, page = it)) }
            assertEquals(counts, pages.map { it.size })
            assertEquals(Gate.entries.toSet(), pages.flatten().toSet())
        }
    }

    @Test
    fun twoPairBoardsCanUseEitherLinePattern() {
        val tiny = object : MatchingGame<Char>(items, boardSize = 2) {}
        val patterns = (0 until 50).map { seed ->
            val state = MatchState(seed)
            tiny.second(state).map(tiny.first(state)::indexOf)
        }
        assertEquals(setOf(listOf(0, 1), listOf(1, 0)), patterns.toSet())
    }

    @Test
    fun eachPairAppearsOnceAcrossAllBoardsInTwoDifferentOrders() {
        val openings = mutableSetOf<Set<Char>>()
        repeat(100) { seed ->
            val seen = mutableListOf<Char>()
            var previous = emptyList<Int>()
            for (page in 0 until game.pages) {
                val state = MatchState(seed, page)
                val first = game.first(state)
                val second = game.second(state)
                if (page == 0) openings += first.toSet()
                assertEquals(4, first.size)
                assertEquals(first.sorted(), second.sorted())
                assertNotEquals(first, second)
                val pattern = second.map(first::indexOf)
                assertNotEquals(previous, pattern)
                previous = pattern
                seen += first
            }
            assertEquals(items, seen.sorted())
        }
        assertTrue(openings.size > 1)
    }

    @Test
    fun replayDealsNewGroupsInsteadOfRepeatingOrSwappingTheSameBoards() {
        fun pattern(state: MatchState) = game.second(state).map(game.first(state)::indexOf)
        var state = MatchState(seed = 31)
        repeat(50) {
            val opening = game.first(state).toSet()
            val last = state.copy(page = 1, matched = setOf(0, 1, 2, 3))
            state = game.advance(last)
            assertEquals(0, state.page)
            assertNotEquals(opening, game.first(state).toSet())
            assertNotEquals(game.first(last).toSet(), game.first(state).toSet())
            assertNotEquals(pattern(last), pattern(state))
        }
    }

    @Test
    fun smallGamesReplayEvenWhenOnlyOnePatternIsPossible() {
        for (count in 1..3) {
            val tiny = object : MatchingGame<Char>(items.take(count), boardSize = 4) {}
            val done = MatchState(seed = 14, matched = (0 until count).toSet())
            val replay = tiny.advance(done)
            assertFalse(tiny.solved(replay))
            if (count > 1) {
                assertNotEquals(tiny.first(done), tiny.first(replay))
                assertNotEquals(tiny.second(done), tiny.second(replay))
            }
        }
        val singles = object : MatchingGame<Char>(items.take(2), boardSize = 1) {}
        val first = MatchState(seed = 11)
        val replay = singles.advance(first.copy(page = 1, matched = setOf(0)))
        assertNotEquals(singles.first(first), singles.first(replay))
    }

    @Test
    fun matchingUsesItemIdentityEvenWhenBothPicksHaveTheSameSlotNumber() {
        val state = MatchState(seed = 7)
        val first = game.first(state)
        val second = game.second(state)
        val slot = first.indices.first { first[it] != second[it] }
        val miss = game.pickFirst(game.pickSecond(state, slot), slot)
        assertTrue(miss.mismatch)
        assertEquals(state.copy(first = slot, second = slot), miss)
        assertEquals(miss, game.advance(miss))
        assertEquals(state.copy(first = slot), game.pickFirst(miss, slot))
        assertEquals(state.copy(second = slot), game.pickSecond(miss, slot))
    }

    @Test
    fun invalidAndAlreadyMatchedSlotsAreIgnoredOnBothSides() {
        val state = MatchState(seed = 13)
        val first = game.first(state)
        val second = game.second(state)
        val firstSlot = first.indices.first { first[it] != second[it] }
        val secondSlot = second.indexOf(first[firstSlot])
        val matched = game.pickSecond(game.pickFirst(state, firstSlot), secondSlot)
        assertEquals(setOf(firstSlot), matched.matched)
        val next = game.pickFirst(matched, secondSlot)
        assertEquals(secondSlot, next.first)
        assertEquals(next, game.pickFirst(next, firstSlot))
        assertEquals(next, game.pickSecond(next, secondSlot))
        assertEquals(next, game.pickFirst(next, -1))
        assertEquals(next, game.pickSecond(next, 4))
        assertEquals(next, game.advance(next))
    }

    @Test
    fun advanceCountsCompletedPagesAndHandlesASingleRemainingPair() {
        val game = object : MatchingGame<Int>((1..7).toList(), boardSize = 3) {}
        assertEquals(3, game.pages)
        var state = MatchState(seed = 42)
        var count = 0
        for (page in 0..2) {
            assertEquals(MatchState(42, page), state)
            assertEquals(if (page == 2) 1 else 3, game.first(state).size)
            for ((slot, item) in game.first(state).withIndex()) {
                assertFalse(game.solved(state))
                assertEquals(count, game.matchedCount(state))
                val partner = game.second(state).indexOf(item)
                state = if (page == 0) game.pickSecond(game.pickFirst(state, slot), partner)
                else game.pickFirst(game.pickSecond(state, partner), slot)
                assertTrue(slot in state.matched)
                assertNull(state.first)
                assertNull(state.second)
                count++
            }
            assertTrue(game.solved(state))
            assertEquals(count, game.matchedCount(state))
            state = game.advance(state)
        }
        assertEquals(game.total, count)
        assertEquals(0, state.page)
        assertEquals(0, game.matchedCount(state))
    }

    @Test
    fun savedStateRestoresOrderAndSelectionWithoutSerializingItems() {
        val game = object : MatchingGame<Any>(List(5) { Any() }, boardSize = 3) {}
        val state = MatchState(seed = 21, page = 1, matched = setOf(0), first = 1)
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(state) }
        val restored = ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use {
            it.readObject() as MatchState
        }
        assertEquals(state, restored)
        assertEquals(game.first(state), game.first(restored))
        assertEquals(game.second(state), game.second(restored))
        // A two-pair board can now have either order.
        val remaining = game.first(restored)[requireNotNull(restored.first)]
        val partner = game.second(restored).indexOf(remaining)
        assertTrue(game.solved(game.pickSecond(restored, partner)))
    }

    @Test
    fun rejectsEmptyOrAmbiguousGames() {
        fun create(items: List<Char>, size: Int) = object : MatchingGame<Char>(items, size) {}
        assertThrows(IllegalArgumentException::class.java) { create(emptyList(), 4) }
        assertThrows(IllegalArgumentException::class.java) { create(listOf('a', 'a'), 2) }
        assertThrows(IllegalArgumentException::class.java) { create(items, 0) }
    }
}
