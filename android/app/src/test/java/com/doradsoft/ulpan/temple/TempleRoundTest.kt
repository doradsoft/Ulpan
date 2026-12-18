package com.doradsoft.ulpan.temple

import com.doradsoft.ulpan.Difficulty
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TempleRoundTest {
    private fun recreate(round: TempleRound): TempleRound {
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(round) }
        return ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use {
            it.readObject() as TempleRound
        }
    }

    @Test
    fun teenVariesAllSixSlotsAndKeepsSixChoicesOnEveryStepAndReplay() {
        val choices = (0..127).map { seed ->
            TempleRound(seed, difficulty = Difficulty.TEEN).jump(CourtGate.WATER).options
        }
        assertEquals(CourtGate.entries.toSet(), choices.flatten().toSet())
        assertEquals((0..5).toSet(), choices.map { it.indexOf(CourtGate.WATER) }.toSet())

        var round = TempleRound(seed = 14, difficulty = Difficulty.TEEN)
        for (gate in round.order) {
            assertEquals(6, round.options.size)
            assertEquals(6, round.options.toSet().size)
            assertTrue(gate in round.options)
            round = round.pick(gate).advance()
        }
        assertEquals(Difficulty.TEEN, round.difficulty)
        assertEquals(6, round.options.size)
        assertTrue(round.completed.isEmpty())
    }

    @Test
    fun changingDifficultyPreservesOrderAndProgressAndClearsWrongPicks() {
        val first = TempleRound(seed = 33)
        val solved = first.pick(first.gate).withDifficulty(Difficulty.TEEN)
        assertEquals(first.gate, solved.selection)
        assertEquals(first.order, solved.order)
        val second = solved.advance()
        val miss = second.pick(second.options.first { it != second.gate })
        val easier = recreate(miss.withDifficulty(Difficulty.BIG))
        assertEquals(second.gate, easier.gate)
        assertEquals(setOf(first.gate), easier.completed)
        assertNull(easier.selection)
        assertEquals(4, easier.options.size)
        assertEquals(second.options, easier.withDifficulty(Difficulty.TEEN).options)
    }

    @Test
    fun diagramOrdersAllThirteenOpeningsAndMarksOnlyTheSixAdditionalOnes() {
        val labels = mapOf(
            Wall.NORTH to listOf("שער הניצוץ", "שער הקרבן", "(שער הנשים)", "שער בית המוקד"),
            Wall.SOUTH to listOf("(שער העליון)", "שער הדלק", "שער הבכורות", "שער המים"),
            Wall.EAST to listOf("(פשפש צפוני)", "שער ניקנור", "(פשפש דרומי)"),
            Wall.WEST to listOf("(פתח מערבי צפוני)", "(פתח מערבי דרומי)"),
        )
        assertEquals(labels, byWall.mapValues { (_, gates) -> gates.map { it.label } })
        assertEquals(13, CourtGate.entries.size)
        assertEquals(6, CourtGate.entries.count { it.extra })
        for (gate in CourtGate.entries) {
            val direction = when (gate.wall) {
                Wall.NORTH, Wall.SOUTH -> "ממערב למזרח"
                Wall.EAST, Wall.WEST -> "מצפון לדרום"
            }
            assertEquals(direction, gate.wall.direction)
            assertEquals(gate.label.startsWith("("), gate.extra)
        }
    }

    @Test
    fun northernAliasesBelongToExistingGates() {
        val aliases = CourtGate.entries.mapNotNull { gate ->
            gate.alias?.let { gate.label to it.text }
        }.toMap()
        assertEquals(mapOf("שער הניצוץ" to "שער יכניה", "שער בית המוקד" to "שער השיר"), aliases)
    }

    @Test
    fun wrongAnswerSurvivesRecreationAndOnlyTheCorrectRetryUnlocksAdvance() {
        val round = TempleRound(seed = 42)
        val outside = CourtGate.entries.first { it !in round.options }
        assertEquals(round, round.pick(outside))
        val wrong = round.options.first { it != round.gate }
        val miss = round.pick(wrong)
        assertFalse(miss.solved)
        assertEquals(miss, miss.advance())
        val restored = recreate(miss)
        assertEquals(wrong, restored.selection)
        assertEquals(round.order, restored.order)
        assertEquals(round.options, restored.options)
        val solved = restored.pick(round.gate)
        assertTrue(solved.solved)
        assertEquals(solved, solved.pick(wrong))
        assertEquals(round.index + 1, solved.advance().index)
    }

    @Test
    fun jumpingBetweenAnsweredAndUnansweredGatesPreservesProgressAcrossRecreation() {
        val start = TempleRound(seed = 21)
        val last = start.order.last()
        val visited = start.pick(start.gate).jump(last)
        assertEquals(last, visited.gate)
        assertFalse(visited.solved)
        assertNull(visited.selection)
        val review = recreate(visited.jump(start.gate))
        assertTrue(review.solved)
        assertEquals(start.gate, review.selection)
        assertEquals(start.options, review.options)
        assertEquals(setOf(start.gate), review.completed)

        val resumed = recreate(review.jump(last))
        assertEquals(last, resumed.gate)
        assertNull(resumed.selection)
        assertEquals(visited.options, resumed.options)
        val solved = resumed.pick(last)
        assertFalse(solved.complete)
        assertEquals(setOf(start.gate, last), solved.completed)
        assertEquals(start.order[1], solved.advance().gate)
    }

    @Test
    fun eachGateHasFourDistinctChoicesAndReplayStartsAFreshRound() {
        var round = TempleRound(seed = 17)
        val order = round.order
        assertEquals(CourtGate.entries.toSet(), order.toSet())
        assertEquals(13, order.size)
        for ((index, gate) in order.withIndex()) {
            assertEquals(index, round.index)
            assertEquals(gate, round.gate)
            assertNull(round.selection)
            assertEquals(4, round.options.size)
            assertEquals(4, round.options.distinct().size)
            assertTrue(gate in round.options)
            assertFalse(round.complete)
            val solved = round.pick(gate)
            assertEquals(index == order.lastIndex, solved.complete)
            round = solved.advance()
        }
        assertEquals(0, round.index)
        assertTrue(round.completed.isEmpty())
        assertNull(round.selection)
        assertNotEquals(order, round.order)
        assertNotEquals(order.last(), round.gate)
    }
}
