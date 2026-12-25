package com.doradsoft.ulpan

import com.doradsoft.ulpan.sticks.Exercise
import com.doradsoft.ulpan.sticks.Fish
import com.doradsoft.ulpan.sticks.StickRound
import com.doradsoft.ulpan.sticks.Task
import com.doradsoft.ulpan.sticks.bits
import com.doradsoft.ulpan.sticks.squares
import com.doradsoft.ulpan.sticks.stickRounds
import com.doradsoft.ulpan.sticks.triangles
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SticksTest {
    @Test fun theHintSolvesEveryPuzzleInItsMoves() {
        for (level in Game.MATCHSTICKS.levels) for (seed in 0..40) for (round in stickRounds(level, Random(seed)).filterIsInstance<StickRound>()) {
            val task = round.task
            assertFalse("$level $seed", task.field.right(task.start))
            assertTrue("$level $seed", task.field.right(task.goal))
            assertTrue(round.question.text.isNotEmpty())
            if (task.field is Exercise) assertTrue(task.field.legible(task.start))
            var last: Boolean? = null
            repeat(task.moves) {
                if (last == true) return@repeat
                val (stick, place) = round.next()
                assertTrue(round.lift(stick!!))
                last = round.lay(if (task.removes) -1 else place!!)
            }
            assertEquals("$level $seed", true, last)
        }
    }

    @Test fun everyTrueExerciseIsRight() {
        val field = Exercise(listOf(1, 1, 1), times = false)
        // 6 + 4 = 4 is mended as 8 - 4 = 4 and as 0 + 4 = 4.
        val start = field.write(listOf(6, 4, 4), minus = false)
        assertTrue(field.legible(start) && !field.right(start))
        assertTrue(field.right(field.write(listOf(8, 4, 4), minus = true)))
        assertTrue(field.right(field.write(listOf(0, 4, 4), minus = false)))
        // A sign with only its upright stick is no sign, and 9 may be written without its bottom.
        assertFalse(field.legible(field.write(listOf(8, 4, 4), minus = false) xor bits(21)))
        assertTrue(field.right(field.write(listOf(5, 4, 9), minus = false) xor bits(14 + 3)))
        assertNull(Exercise(listOf(2, 1, 1), times = false).numbers(Exercise(listOf(1, 1, 1, 1), times = false).write(listOf(0, 5, 4, 1), minus = false)))
    }

    @Test fun shapesAreCountedLargeAndSmall() {
        val net = squares(2, 2)
        val all = net.faces.fold(0L, Long::or)
        assertEquals(12, net.places)
        assertEquals(5, net.clean(all))
        assertEquals(0, net.clean(net.faces[0] or bits((0 until net.places).first { net.faces[0] shr it and 1 == 0L })))
        assertEquals(13, triangles(3).let { it.clean(it.faces.fold(0L, Long::or)) })
        assertEquals(3, Fish().let { (it.start and it.goal.inv()).countOneBits() })
    }

    @Test fun onlyAsManySticksAsAllowedAreMoved() {
        val field = Exercise(listOf(1, 1, 1), times = false)
        val round = StickRound(Task(field, field.write(listOf(6, 4, 4), minus = false), field.write(listOf(0, 4, 4), minus = false), 1))
        val free = (0 until field.places).filter { round.sticks shr it and 1 == 0L }
        assertTrue(round.lift(0))
        assertEquals(false, round.lay(free[1]))
        assertEquals(0, round.progressValue)
        assertFalse(round.lift(1))
        // The one that was moved may be moved again.
        assertTrue(round.lift(0))
        assertNull(round.lay(0))
        assertEquals(0, round.moved)
    }
}
