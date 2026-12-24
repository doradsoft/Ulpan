package com.doradsoft.ulpan

import com.doradsoft.ulpan.recycling.Bin
import com.doradsoft.ulpan.recycling.recyclingRounds
import com.doradsoft.ulpan.recycling.things
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecyclingTest {
    @Test fun everyYardCanBeCleaned() {
        for (level in Difficulty.entries) for (seed in 0..200) for (round in recyclingRounds(level, Random(seed))) {
            var done: Boolean? = null
            for (whole in round.dealt.filter { it.parts.isNotEmpty() }) {
                assertEquals(false, round.bring(whole, Bin.GREEN))
                assertEquals("קודם מפרקים", round.missReading?.text)
                assertNull(round.bring(whole, Bin.HELPER))
            }
            val waiting = round.tray.filterNotNull()
            assertEquals(round.tray.size, waiting.size)
            // The boy takes things apart from BIG, and the pile of prunings is there from LITTLE.
            assertEquals(level >= Difficulty.BIG, Bin.HELPER in round.bins)
            assertTrue(level == Difficulty.BABY || Bin.PRUNE in round.bins)
            assertTrue(waiting.map { it.bin }.toSet().size >= 2)
            for (thing in waiting) {
                assertNull(done)
                val bin = checkNotNull(thing.bin)
                assertTrue(thing.id, bin in round.bins)
                val wrong = round.bins.first { it != bin }
                assertEquals(false, round.bring(thing, wrong))
                assertEquals(wrong.rule, round.missReading)
                done = round.bring(thing, bin)
            }
            assertEquals(true, done)
        }
    }

    @Test fun holyBooksAreNeverWaste() {
        for (id in listOf("siddur", "chumash", "sheet")) assertEquals(Bin.GENIZA, things.single { it.id == id }.bin)
        assertEquals(3, things.count { it.bin == Bin.GENIZA })
    }
}
