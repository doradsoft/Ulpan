package com.doradsoft.ulpan.listening

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ListeningTest {
    private fun call(target: Int, hold: Long = 1000) = Call(Reading("ים", "jˈam"), target, hold, rest = 400)
    private fun sea(vararg targets: Int, window: Long = 1000) = CallRun(Calls(targets.map(::call), Pace(window), LAND))
    private fun haman(vararg targets: Int, window: Long = 1000, hush: Long = 1000) =
        CallRun(Calls(targets.map { call(it, 300) }, Pace(window, 1500, hush), SEA))

    private fun CallRun.hear() {
        open()
        spoken()
    }

    private fun CallRun.wait(millis: Long) = repeat((millis / 40).toInt()) { tick(40) }

    @Test
    fun jumpAndStayUntilTheRunEnds() {
        val run = sea(SEA, SEA, LAND)
        run.move(SEA)
        assertEquals("Nothing was called yet", CallPhase.READY, run.phase)
        run.start()
        assertEquals(LAND, run.place)
        run.hear()
        run.move(SEA)
        assertEquals(CallPhase.REST, run.phase)
        run.wait(400)
        assertEquals(1, run.index)
        run.hear()
        assertEquals(CallPhase.REACT, run.phase)
        run.wait(1000)
        assertEquals("Staying was right", 2, run.index)
        run.open()
        run.move(LAND)
        assertEquals("An early jump waits for the end of the call", CallPhase.OPEN, run.phase)
        run.spoken()
        run.wait(400)
        assertEquals(CallPhase.DONE, run.phase)
    }

    @Test
    fun everyMistakeAtSeaSendsThePlayerBack() {
        val late = sea(LAND, SEA)
        late.start()
        late.hear()
        late.wait(1000)
        late.hear()
        late.wait(960)
        assertEquals(CallPhase.REACT, late.phase)
        late.wait(40)
        assertEquals(CallPhase.MISSED, late.phase)
        late.retry()
        assertEquals(0, late.index)
        assertEquals(CallPhase.LISTEN, late.phase)

        val hasty = sea(LAND, SEA)
        hasty.start()
        hasty.hear()
        hasty.move(SEA)
        assertEquals("The player had to stay", CallPhase.MISSED, hasty.phase)
        hasty.retry()
        assertEquals("Every run starts on dry land", LAND, hasty.place)

        val restless = sea(SEA, SEA)
        restless.start()
        restless.hear()
        restless.move(SEA)
        restless.move(LAND)
        assertEquals("Out of the sea before the next call", CallPhase.MISSED, restless.phase)
    }

    @Test
    fun noiseOnlyAtHamanAndThenQuiet() {
        val run = haman(SEA, LAND, SEA)
        run.start()
        run.hear()
        run.wait(320)
        assertEquals(1, run.index)
        run.hear()
        run.move(LAND)
        assertEquals(CallPhase.NOISE, run.phase)
        run.move(SEA)
        run.move(LAND)
        run.wait(1520)
        assertEquals("The noise may pause and go on", CallPhase.HUSH, run.phase)
        run.wait(800)
        assertEquals(1, run.index)
        run.move(SEA)
        run.wait(400)
        assertEquals("Quiet again", 2, run.index)
        assertEquals(CallPhase.LISTEN, run.phase)
        run.move(LAND)
        assertEquals("Noise at another word", CallPhase.MISSED, run.phase)
        run.retry()
        assertEquals(0, run.index)
    }

    @Test
    fun noiseThatDoesNotStopAndSilenceAtHamanAreMistakes() {
        val loud = haman(LAND)
        loud.start()
        loud.hear()
        loud.move(LAND)
        loud.wait(1520 + 1000)
        assertEquals(CallPhase.MISSED, loud.phase)

        val silent = haman(LAND)
        silent.start()
        silent.hear()
        silent.wait(1000)
        assertEquals(CallPhase.MISSED, silent.phase)

        val early = haman(LAND)
        early.start()
        early.move(LAND)
        assertEquals("Before the word itself", CallPhase.MISSED, early.phase)
    }

    @Test
    fun toddlersAreWaitedForAndNeverStartOver() {
        val run = haman(SEA, LAND, window = 0, hush = 0)
        run.start()
        run.hear()
        run.wait(320)
        run.hear()
        run.wait(60_000)
        assertEquals(CallPhase.REACT, run.phase)
        run.move(LAND)
        run.wait(60_000)
        assertEquals("The game waits for quiet", CallPhase.HUSH, run.phase)
        run.move(SEA)
        run.wait(400)
        assertEquals(CallPhase.DONE, run.phase)

        val wrong = sea(SEA, LAND, window = 0)
        wrong.start()
        wrong.hear()
        wrong.move(SEA)
        wrong.wait(400)
        wrong.move(LAND)
        assertEquals("A jump before the call", CallPhase.MISSED, wrong.phase)
        wrong.retry()
        assertEquals(1, wrong.index)
        assertEquals(SEA, wrong.place)
    }

    @Test
    fun aCallThatWasCutIsHeardAgainFromTheSamePlace() {
        val run = sea(SEA)
        run.start()
        run.open()
        run.move(SEA)
        run.rewind()
        assertEquals(CallPhase.LISTEN, run.phase)
        assertEquals(LAND, run.place)
        run.hear()
        run.wait(1000)
        assertEquals("The old jump does not count", CallPhase.MISSED, run.phase)
    }

    @Test
    fun onlyRepeatedTurnsMakeNoise() {
        val rattle = Rattle()
        rattle.pulse(1000)
        assertFalse(rattle.on(1001))
        rattle.pulse(1600)
        assertFalse("Too slow", rattle.on(1601))
        rattle.pulse(1900)
        assertTrue(rattle.on(1901))
        assertFalse(rattle.on(2320))
        rattle.burst(3000)
        assertTrue(rattle.on(3799))
        assertFalse(rattle.on(3800))
        for (step in 0..20) rattle.follow(0, step * 30f, 22f, 5000L + step * 10)
        assertFalse("One way only", rattle.on(5201))
        for (step in 0..6) rattle.follow(0, if (step % 2 == 0) 0f else 60f, 22f, 6000L + step * 100)
        assertTrue(rattle.on(6601))
    }

    @Test
    fun onlyWhatWasHeardIsWritten() {
        val call = Reading("י|ב… י|ב|שה", "ja|bˈa, ja|ba|ʃˈa")
        assertEquals("", call.heard(-1))
        assertEquals("יב…", call.heard(1))
        assertEquals("יב… יב", call.heard(3))
        assertEquals("יב… יבשה", call.heard(5))
    }

    @Test
    fun runsMixStayingWithJumping() {
        val data = ListeningData(emptyList(), emptyList(), ListeningData.Lures(emptyList(), emptyList(), emptyList()), emptyList(), emptyList(), 0, emptyList(), emptyList())
        assertEquals(listOf(SEA, LAND, SEA, LAND), data.dealSides(4, Difficulty.BABY, Random(1)))
        val seen = mutableSetOf<List<Int>>()
        for (seed in 0..200) for ((level, count) in mapOf(Difficulty.LITTLE to 6, Difficulty.BIG to 8, Difficulty.TEEN to 10)) {
            val sides = data.dealSides(count, level, Random(seed))
            val stays = (listOf(LAND) + sides).zipWithNext { a, b -> a == b }
            assertEquals(count, sides.size)
            assertTrue(stays.count { it } >= 2 && stays.count { !it } >= 3)
            assertFalse(stays.windowed(3).any { run -> run.all { it } })
            seen += sides
        }
        assertTrue(seen.size > 100)
    }
}
