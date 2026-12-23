package com.doradsoft.ulpan

import com.doradsoft.ulpan.clock.DialRound
import com.doradsoft.ulpan.clock.Missing
import com.doradsoft.ulpan.clock.dialRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DialTest {
    @Test fun everyDialCanBeTurnedOrFilled() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) for (seed in 0..200) {
            val rounds = dialRounds(level, Random(seed)).map { it as DialRound }
            assertEquals(5, rounds.size)
            for (round in rounds) with(round.trip) {
                round.autoReadings + round.completionReading
                // There is always room to go too far.
                assertTrue(from < goal && goal < to)
                if (missing == Missing.LENGTH) {
                    var done: Boolean? = null
                    while (done == null) done = lay(pieces.first { at + it <= end })
                    assertEquals(true, done)
                } else {
                    val way = if (missing == Missing.START) -1 else 1
                    assertNull(round.letGo())
                    hold((goal + way * step).toFloat())
                    assertEquals(false, round.letGo())
                    hold(goal.toFloat())
                    assertEquals(true, round.letGo())
                }
            }
        }
    }
}
