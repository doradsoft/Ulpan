package com.doradsoft.ulpan

import com.doradsoft.ulpan.road.CrossRound
import com.doradsoft.ulpan.road.Junction
import com.doradsoft.ulpan.road.PressRound
import com.doradsoft.ulpan.road.PriorityRound
import com.doradsoft.ulpan.road.SignRound
import com.doradsoft.ulpan.road.Spot
import com.doradsoft.ulpan.road.roadRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Difficulty.entries) for (seed in 0..100) for (round in roadRounds(level, Random(seed))) when (round) {
            is CrossRound -> {
                if (round.at < 0) assertNull(round.walk(round.spots.indexOfFirst { it.safe }))
                round.clock = 6f
                if (round.bike) {
                    assertFalse(round.go())
                    assertEquals("יורדים מהאופניים", round.missReading?.text)
                    round.getDown()
                }
                if (Spot.ZEBRA in round.spots) {
                    assertFalse(round.go())
                    for (left in listOf(true, false, true)) round.look(left)
                }
                round.clock = 11f
                assertFalse(round.go())
                assertFalse(round.crossing)
                round.clock = 15f
                assertTrue(round.go())
            }
            is SignRound -> {
                assertEquals(round.signs.toSet(), round.tray.toSet())
                assertEquals(false, round.put(round.signs[0], round.signs[1]))
                assertEquals(true, round.signs.map { round.put(it, it) }.last())
            }
            is PressRound -> {
                assertNull(round.choose(round.order.shape))
                assertEquals(false, round.choose(round.symbols.first { it != round.order.symbol }))
                assertEquals(true, round.choose(round.order.symbol))
            }
            is PriorityRound -> Unit
            else -> error(round)
        }
    }

    @Test fun theGreenManAlwaysLetsTheWalkersGo() {
        for (tenth in 0..200) {
            val round = roadRounds(Difficulty.LITTLE, Random(1)).filterIsInstance<CrossRound>().first { Spot.LIGHT in it.spots && !it.bike }
            if (round.at < 0) round.walk(round.spots.indexOf(Spot.LIGHT))
            round.clock = tenth / 10f
            val green = round.green
            assertEquals("$tenth", green, round.go())
        }
    }

    @Test fun everyJunctionHasAnOrderAndAReason() {
        for (junction in Junction.all) {
            val round = PriorityRound(junction, 0)
            for (before in junction.order) {
                assertEquals(false, round.send(before.second))
                assertEquals(junction.order.first { it.second == before.second }.rule, round.missReading)
            }
            var done: Boolean? = null
            repeat(junction.roads.size) {
                val next = junction.roads.first { road -> road.mover !in round.gone && junction.order.none { it.second == road.mover && it.first !in round.gone } }
                done = round.send(next.mover)
            }
            assertEquals(true, done)
        }
    }

    @Test fun lookingStartsOverInAnotherOrder() {
        val round = CrossRound(listOf(Spot.ZEBRA))
        round.look(false)
        assertTrue(round.looks.isEmpty())
        round.look(true)
        round.look(true)
        assertEquals(listOf(true), round.looks)
        assertEquals(false, CrossRound(listOf(Spot.BUS, Spot.LIGHT)).walk(0))
    }
}
