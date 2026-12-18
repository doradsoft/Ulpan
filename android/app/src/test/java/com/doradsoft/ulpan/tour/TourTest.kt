package com.doradsoft.ulpan.tour

import com.doradsoft.ulpan.Difficulty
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
    private fun restore(tour: Tour): Tour {
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(tour) }
        return ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use {
            it.readObject() as Tour
        }
    }

    @Test
    fun eachLevelVariesDistractorsAndAnswerPositionsAndPersistsThroughReplay() {
        for ((level, count) in mapOf(Difficulty.LITTLE to 2, Difficulty.BIG to 4, Difficulty.TEEN to 6)) {
            val choices = (0..127).map { seed ->
                Tour(seed, difficulty = level).jump(Gate.JAFFA).options.also {
                    assertEquals(count, it.size)
                    assertEquals(count, it.toSet().size)
                    assertTrue(Gate.JAFFA in it)
                }
            }
            assertEquals(Gate.entries.toSet(), choices.flatten().toSet())
            assertEquals((0 until count).toSet(), choices.map { it.indexOf(Gate.JAFFA) }.toSet())

            var tour = Tour(seed = 9, difficulty = level)
            for (gate in tour.route) {
                assertEquals(count, tour.options.size)
                assertTrue(gate in tour.options)
                tour = tour.pick(gate).advance()
            }
            assertEquals(level, tour.difficulty)
            assertEquals(count, tour.options.size)
            assertTrue(tour.completed.isEmpty())
        }
    }

    @Test
    fun changingDifficultyKeepsVisitedGatesAndWalkingProgressAndClearsWrongPicks() {
        val first = Tour(seed = 55, difficulty = Difficulty.LITTLE)
        val solved = first.pick(first.gate).withDifficulty(Difficulty.TEEN)
        assertEquals(first.gate, solved.selection)
        assertEquals(first.route, solved.route)
        val second = solved.advance()
        val miss = second.pick(second.options.first { it != second.gate })
        val easier = restore(miss.withDifficulty(Difficulty.LITTLE))
        assertEquals(second.gate, easier.gate)
        assertEquals(first.gate, easier.walkingFrom)
        assertEquals(setOf(0), easier.walked)
        assertEquals(setOf(first.gate), easier.completed)
        assertNull(easier.selection)
        assertEquals(2, easier.options.size)
        assertEquals(second.options, easier.withDifficulty(Difficulty.TEEN).options)
    }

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
        val restored = restore(miss)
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

    @Test
    fun jumpsKeepSolvedAnswersAndChoicesButClearMistakes() {
        val start = Tour(seed = 9)
        val stop = start.jump(start.route[4])
        val wrong = stop.pick(stop.options.first { it != stop.gate })
        assertTrue(wrong.mistake)
        val back = wrong.jump(start.gate)
        assertNull(back.selection)
        assertFalse(back.jump(stop.gate).mistake)
        val solved = back.pick(start.gate)
        val adjacent = solved.jump(start.route[1])
        assertNull(adjacent.walkingFrom)
        assertTrue(adjacent.walked.isEmpty())
        val revisit = adjacent.jump(start.gate)
        assertTrue(revisit.solved)
        assertEquals(start.gate, revisit.selection)
        assertEquals(start.options, revisit.options)
        assertEquals(stop.options, revisit.jump(stop.gate).options)
        assertEquals(setOf(start.gate), revisit.completed)
    }

    @Test
    fun advancingSkipsSolvedGatesAndRestoresOnlyLegsActuallyWalked() {
        val start = Tour(seed = 41)
        val route = start.route
        val second = start.jump(route[1]).pick(route[1])
        val skipped = second.jump(route[0]).pick(route[0]).advance()
        assertEquals(route[2], skipped.gate)
        assertNull(skipped.walkingFrom)
        assertTrue(skipped.walked.isEmpty())
        val walked = skipped.pick(route[2]).advance()
        val restored = restore(walked)
        assertEquals(walked, restored)
        assertEquals(route, restored.route)
        assertEquals(route[3], restored.gate)
        assertEquals(route[2], restored.walkingFrom)
        assertEquals(setOf(2), restored.walked)
        assertEquals(route.take(3).toSet(), restored.completed)
        val jumped = restored.jump(route[6])
        assertNull(jumped.walkingFrom)
        assertEquals(setOf(2, 6), jumped.pick(route[6]).advance().walked)
    }

    @Test
    fun solvingLastMarkerFirstWrapsAndReplayRequiresAllEightAnswers() {
        val start = Tour(seed = 26)
        val route = start.route
        val last = start.jump(route.last()).pick(route.last())
        assertFalse(last.complete)
        var tour = last.advance()
        assertEquals(0, tour.index)
        assertNull(tour.walkingFrom)
        assertTrue(tour.walked.isEmpty())
        for (gate in route.dropLast(1)) {
            assertEquals(gate, tour.gate)
            assertFalse(tour.complete)
            tour = tour.pick(gate)
            if (!tour.complete) tour = tour.advance()
        }
        assertTrue(tour.complete)
        assertEquals(route.toSet(), tour.completed)
        val replay = tour.advance()
        assertTrue(replay.completed.isEmpty())
        assertTrue(replay.walked.isEmpty())
        assertNull(replay.walkingFrom)
        assertNull(replay.selection)
        assertNotEquals(route, replay.route)
    }
}
