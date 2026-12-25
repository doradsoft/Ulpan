package com.doradsoft.ulpan

import com.doradsoft.ulpan.hanoi.HanoiRound
import com.doradsoft.ulpan.hanoi.Towers
import com.doradsoft.ulpan.hanoi.hanoiRounds
import com.doradsoft.ulpan.hanoi.largeOnSmall
import com.doradsoft.ulpan.hanoi.onlyNeighbor
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HanoiTest {
    @Test fun theHintBuildsEveryTowerInTheFewestMoves() {
        for (level in Game.TOWER_OF_HANOI.levels) for (seed in 0..100) for (round in hanoiRounds(level, Random(seed)).filterIsInstance<HanoiRound>()) {
            assertTrue("$level $seed", round.towers.best >= 2)
            var last: Boolean? = null
            while (last != true) {
                val (ring, after) = round.next()!!
                last = round.move(ring, after[ring])
                assertTrue("$level $seed", last != false)
            }
            assertEquals(round.towers.best, round.made)
        }
    }

    @Test fun wholeTowersTakeTheKnownNumberOfMoves() {
        for ((rings, moves) in listOf(3 to 7, 4 to 15, 5 to 31)) assertEquals(moves, Towers(List(rings) { 0 }, 2).best)
        // Between neighbors only, from one end to the other.
        assertEquals(26, Towers(List(3) { 0 }, 2, neighbors = true).best)
    }

    @Test fun aRingThatMayNotMoveStays() {
        val round = HanoiRound(Towers(listOf(0, 0, 1), 1))
        assertNull(round.move(1, 1))
        assertNull(round.move(0, 1))
        assertEquals(false, round.move(1, 1))
        assertEquals(largeOnSmall, round.missReading)
        assertEquals(listOf(1, 0, 1), round.at)
        assertEquals(1, round.progressValue)
        val line = HanoiRound(Towers(listOf(0, 1), 1, neighbors = true))
        assertEquals(false, line.move(0, 2))
        assertEquals(onlyNeighbor, line.missReading)
    }
}
