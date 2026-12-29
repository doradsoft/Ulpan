package com.doradsoft.ulpan.shofar

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ShofarTest {
    private val sets = listOf(ShofarSet.TASHRAT, ShofarSet.TASHAT, ShofarSet.TARAT)
    private var time = 0L

    private fun ShofarRun.blow(length: Long): Blown? {
        time += 5000 // Pauses are free.
        assertTrue(press(time))
        time += length
        return release(time)
    }

    private fun ShofarRun.blowMiddle(share: (Blast) -> Long) {
        while (parts[part] != Blast.TEKIAH) assertEquals(Blown.NOTE, blow(share(parts[part])))
    }

    @Test
    fun levelsDealSetsOfDifferentKinds() {
        assertEquals(Difficulty.entries.toSet(), Game.SHOFAR.levels)
        for (level in Difficulty.entries) for (seed in 0..40) {
            val rounds = shofarRounds(level, Random(seed)).map { it as ShofarRound }
            val modes = rounds.map { it.mode }
            val plain = rounds.filter { it.mode != ShofarMode.ECHO }.map { it.set }
            assertEquals(plain.distinct(), plain)
            when (level) {
                Difficulty.BABY -> {
                    assertEquals(ShofarSet.TEKIAH, plain.first())
                    assertEquals(setOf(ShofarSet.TEKIAH, ShofarSet.SHEVARIM, ShofarSet.TERUAH), plain.toSet())
                }
                Difficulty.LITTLE -> {
                    assertEquals(setOf(ShofarSet.TASHAT, ShofarSet.TARAT), rounds.map { it.set }.toSet())
                    assertEquals(listOf(ShofarMode.GUIDED, ShofarMode.GUIDED, ShofarMode.ECHO), modes)
                }
                Difficulty.BIG -> {
                    assertEquals(sets.toSet(), plain.toSet())
                    assertEquals(List(3) { ShofarMode.GUIDED } + ShofarMode.ECHO, modes)
                }
                Difficulty.TEEN -> {
                    assertEquals(sets.toSet(), plain.toSet())
                    assertEquals(List(3) { ShofarMode.MEMORY } + List(2) { ShofarMode.ECHO }, modes)
                    assertNotEquals(rounds[3].set, rounds[4].set)
                }
            }
            assertEquals(listOf(true), rounds.map { it.first }.distinct().filter { it })
        }
    }

    @Test
    fun aTekiahIsNeverShorterThanTheLongestMiddleTheGameAccepts() {
        for (level in Difficulty.entries - Difficulty.BABY) for (set in sets) {
            val run = ShofarRun(set, level)
            assertEquals(if (set == ShofarSet.TASHRAT) 18 else 9, run.targetUnits)
            assertEquals(Blown.SHORT, run.blow(run.target - 1))
            assertEquals(0, run.part)
            assertEquals(Blown.NOTE, run.blow(run.target))
            run.blowMiddle { it.units * run.unit }
            val middle = run.parts.indices.filter { run.parts[it] != Blast.TEKIAH }.sumOf { run.notes[it].sum() }
            assertEquals(run.target, middle)
            // A short closing תקיעה loses nothing that was earned.
            val kept = run.notes
            assertEquals(Blown.SHORT, run.blow(run.target - 1))
            assertEquals(kept, run.notes)
            assertEquals(Blown.DONE, run.blow(run.target))
            assertTrue(run.notes.last().single() >= middle)
            assertFalse(run.press(time))
            assertTrue(run.target < BREATH)
        }
    }

    @Test
    fun aLongSoundResetsTheWholeMiddleAndKeepsTheFirstTekiah() {
        val run = ShofarRun(ShofarSet.TASHRAT, Difficulty.BIG)
        run.blow(run.target)
        repeat(2) { assertEquals(Blown.NOTE, run.blow(run.unit * 2)) }
        assertEquals(Blown.LONG, run.blow(run.unit * 3 + 1))
        assertEquals(listOf(1, 0, 0, 0), run.notes.map { it.size })
        assertEquals(1, run.part)
        repeat(3) { run.blow(run.unit * 2) }
        repeat(8) { run.blow(100) }
        assertEquals(listOf(1, 3, 8, 0), run.notes.map { it.size })
        assertEquals(Blown.LONG, run.blow(run.unit + 1))
        assertEquals(listOf(1, 0, 0, 0), run.notes.map { it.size })
        assertEquals(1, run.part)
        run.blowMiddle { it.units * run.unit }
        assertEquals(Blown.DONE, run.blow(run.target))
    }

    @Test
    fun theResetHappensWhileTheFingerIsStillDownAndOnlyOnce() {
        val run = ShofarRun(ShofarSet.TARAT, Difficulty.TEEN)
        run.blow(run.target)
        run.blow(90)
        assertTrue(run.press(100_000))
        assertFalse(run.press(100_010))
        assertNull(run.tick(100_250))
        assertEquals(Blown.LONG, run.tick(100_251))
        assertNull(run.tick(100_300))
        assertNull(run.release(100_400))
        assertEquals(listOf(1, 0, 0), run.notes.map { it.size })
    }

    @Test
    fun aGroanIsLongerThanASobAndMoreThanNineSobsAreWelcome() {
        val run = ShofarRun(ShofarSet.TASHAT, Difficulty.LITTLE)
        run.blow(run.target)
        run.blow(run.unit * 2)
        assertEquals(Blown.SHORT, run.blow(run.unit))
        assertEquals(1, run.notes[1].size)
        assertEquals(Blown.NOTE, run.blow(run.unit + 1))
        val sobs = ShofarRun(ShofarSet.TARAT, Difficulty.LITTLE)
        sobs.blow(sobs.target)
        repeat(9) { sobs.blow(80) }
        assertEquals(Blown.EXTRA, sobs.blow(80))
        assertEquals(9, sobs.notes[1].size)
        assertEquals(Blown.DONE, sobs.blow(sobs.target))
    }

    @Test
    fun forToddlersALongSoundEndsByItselfAndCounts() {
        for (set in listOf(ShofarSet.SHEVARIM, ShofarSet.TERUAH)) {
            val run = ShofarRun(set, Difficulty.BABY)
            val kind = set.parts.single()
            repeat(kind.count - 1) { assertEquals(Blown.NOTE, run.blow(4000)) }
            assertEquals(Blown.DONE, run.blow(20))
            assertEquals(List(kind.count - 1) { kind.units * run.unit } + 20L, run.notes.single())
        }
        assertEquals(Blown.DONE, ShofarRun(ShofarSet.TEKIAH, Difficulty.BABY).blow(1800))
    }

    @Test
    fun anInterruptedSoundDoesNotCountAndABreathEndsByItself() {
        val run = ShofarRun(ShofarSet.TARAT, Difficulty.BIG)
        run.press(0)
        run.cancel()
        assertNull(run.release(5000))
        assertEquals(0, run.part)
        run.press(10_000)
        assertEquals(Blown.NOTE, run.tick(10_000 + BREATH + 1))
        assertEquals(listOf(BREATH), run.notes[0])
    }

    @Test
    fun theExampleIsASetThatTheGameWouldAccept() {
        for (level in Difficulty.entries) for (set in ShofarSet.entries) {
            val run = ShofarRun(set, level)
            var end = 0L
            while (!run.example(end).ended) end += 10
            assertFalse(run.example(end).sounding)
            assertTrue(run.example(0).sounding)
            for (length in run.example(end).notes.flatten()) assertNotEquals(Blown.LONG, run.blow(length))
            assertTrue("$set $level", run.done)
        }
    }
}
