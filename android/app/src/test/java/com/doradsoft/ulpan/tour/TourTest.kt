package com.doradsoft.ulpan.tour

import com.doradsoft.ulpan.gates.Gate
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TourTest {
    @Test
    fun everyRouteFollowsTheWallsInOneDirectionFromAnyGate() {
        val clockwise = listOf(Gate.JAFFA, Gate.NEW, Gate.DAMASCUS, Gate.FLOWERS,
            Gate.LIONS, Gate.MERCY, Gate.DUNG, Gate.ZION)
        val loop = clockwise + clockwise
        val forward = loop.windowed(8).toSet()
        val expected = forward + forward.map { it.reversed() }
        val routes = (0..255).map { seed ->
            val tour = Tour(seed)
            assertEquals(tour.route in forward, tour.clockwise)
            tour.route
        }.toSet()
        assertEquals(expected, routes)
        val points = clockwise.map { it.location }
        assertEquals(8, points.distinct().size)
        assertTrue(points.all { it.latitude in 31.77..31.79 && it.longitude in 35.22..35.24 })
    }

    @Test
    fun aWrongAnswerSurvivesRecreationAndCanBeRetried() {
        val tour = Tour(seed = 72, index = 3)
        assertEquals(tour, tour.pick(Gate.entries.first { it !in tour.options }))
        val miss = tour.pick(tour.options.first { it != tour.gate })
        assertTrue(miss.mistake)
        assertEquals(miss, miss.advance())
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(miss) }
        val restored = ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use {
            it.readObject() as Tour
        }
        assertEquals(miss, restored)
        assertEquals(tour.clockwise, restored.clockwise)
        assertEquals(tour.route, restored.route)
        assertEquals(tour.options, restored.options)
        assertSame(restored.route, restored.route)
        assertSame(restored.options, restored.options)
        val solved = restored.pick(tour.gate)
        assertTrue(solved.solved)
        assertFalse(solved.mistake)
        assertEquals(solved, solved.pick(miss.selection!!))
    }

    @Test
    fun allEightStopsHaveFourChoicesAndTheLastCorrectPickCompletesTheTour() {
        var tour = Tour(seed = 35)
        val route = tour.route
        for ((index, gate) in route.withIndex()) {
            assertEquals(index, tour.index)
            assertEquals(gate, tour.gate)
            assertNull(tour.selection)
            assertEquals(4, tour.options.size)
            assertEquals(4, tour.options.distinct().size)
            assertTrue(gate in tour.options)
            assertFalse(tour.complete)
            val solved = tour.pick(gate)
            assertEquals(index == route.lastIndex, solved.complete)
            tour = solved.advance()
        }
        assertEquals(0, tour.index)
        assertNull(tour.selection)
        assertNotEquals(route, tour.route)
    }
}
