package com.doradsoft.ulpan.matching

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
    fun eachPairAppearsOnceAcrossAllBoardsInTwoDifferentOrders() {
        repeat(100) { seed ->
            val seen = mutableListOf<Char>()
            for (page in 0 until game.pages) {
                val state = MatchState(seed, page)
                val first = game.first(state)
                val second = game.second(state)
                assertEquals(4, first.size)
                assertEquals(first.sorted(), second.sorted())
                assertNotEquals(first, second)
                seen += first
            }
            assertEquals(items, seen.sorted())
        }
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
        assertTrue(game.solved(game.pickSecond(restored, 0)))
    }

    @Test
    fun rejectsEmptyOrAmbiguousGames() {
        fun create(items: List<Char>, size: Int) = object : MatchingGame<Char>(items, size) {}
        assertThrows(IllegalArgumentException::class.java) { create(emptyList(), 4) }
        assertThrows(IllegalArgumentException::class.java) { create(listOf('a', 'a'), 2) }
        assertThrows(IllegalArgumentException::class.java) { create(items, 0) }
    }
}
