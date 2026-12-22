package com.doradsoft.ulpan

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class DealHistoryTest {
    @Before
    fun reset() {
        DealHistory.clear()
    }

    @Test
    fun dealFreshAvoidsRepeatingRecentOpeningSignaturesWhenAlternativesExist() {
        val seen = mutableListOf<String>()
        val pool = listOf("A", "B", "C", "D", "E")
        var counter = 0
        repeat(4) {
            val (_, value) = DealHistory.dealFresh(
                key = "TEST:GAME",
                attempts = 32,
                signature = { it },
            ) { _ ->
                // Deterministically cycle so collisions would happen without history filtering.
                pool[(counter++) % pool.size]
            }
            seen += value
        }
        assertEquals(4, seen.distinct().size)
    }

    @Test
    fun pickGameAvoidsImmediateRepeatsAcrossLaunches() {
        val games = listOf(Game.ADDITION, Game.CIRCUIT, Game.CLOCK, Game.ODD_ONE)
        val picks = List(20) { DealHistory.pickGame(games) }
        assertTrue(picks.all { it in games })
        assertTrue(picks.zipWithNext().all { (a, b) -> a != b })
    }

    @Test
    fun pickGameHandlesSingleEligibleGameGracefully() {
        val only = listOf(Game.ADDITION)
        repeat(5) {
            assertEquals(Game.ADDITION, DealHistory.pickGame(only))
        }
    }
}
