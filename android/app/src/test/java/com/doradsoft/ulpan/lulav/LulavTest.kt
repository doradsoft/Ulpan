package com.doradsoft.ulpan.lulav

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.lulav.Way.*
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LulavTest {
    private fun LulavRun.waves(vararg ways: Way) = ways.fold(this) { run, way -> run.wave(way) }

    @Test fun eachCustomFinishesWithItsOwnOrder() {
        assertEquals(listOf(EAST, SOUTH, WEST, NORTH, UP, DOWN), Custom.ASHKENAZ.order)
        assertEquals(listOf(SOUTH, NORTH, EAST, UP, DOWN, WEST), Custom.SEPHARAD.order)
        for (custom in Custom.entries) {
            val run = custom.order.fold(LulavRun(custom)) { run, way -> run.waves(way, way, way) }
            assertEquals(LulavRun(custom, step = 6), run)
            assertSame(run, run.wave(UP))
            assertEquals(1, LulavRun(custom).wave(Custom.entries.first { it != custom }.order.first()).mistakes)
        }
    }

    @Test fun aMistakeKeepsWhatWasDone() {
        val wrong = LulavRun(Custom.ASHKENAZ).waves(EAST, SOUTH, SOUTH)
        assertEquals(LulavRun(Custom.ASHKENAZ, waved = 1, mistakes = 2, misses = 2), wrong)
        assertEquals(LulavRun(Custom.ASHKENAZ, waved = 2, mistakes = 2), wrong.wave(EAST))
    }

    @Test fun nobodyWavesAtTheName() {
        val name = LulavRun(Custom.SEPHARAD, hallel = true).waves(SOUTH, SOUTH, SOUTH)
        assertTrue(name.resting)
        assertSame(name, name.wave(NORTH))
        assertEquals(1, name.rested().wave(NORTH).waved)
    }

    @Test fun oneTouchHoldsManyWaves() {
        fun follow(next: Way?, points: List<Offset>): List<Way> {
            var swing = Swing()
            return points.mapNotNull { point -> swing.move(point, next).also { swing = it.first }.second }
        }
        val out = Offset(100f, -58f)
        assertEquals(listOf(EAST, EAST), follow(EAST, listOf(out, Offset.Zero, out, Offset.Zero, out)))
        assertEquals(emptyList<Way>(), follow(EAST, listOf(out / 2f, Offset.Zero)))
        assertEquals(listOf(EAST), follow(EAST, listOf(out, Offset.Zero, -out, Offset.Zero)))
        assertEquals(listOf(WEST), follow(EAST, listOf(-out, -out, Offset.Zero)))
        assertEquals(emptyList<Way>(), follow(null, listOf(out, Offset.Zero)))
        for (way in Way.entries) assertEquals(way, Way.nearest(Offset(way.x * 100 + way.y * 40, way.y * 100 - way.x * 40)))
    }

    @Test fun theCustomsComeInPairsAndTheOrderFinishesEveryRound() {
        assertEquals(setOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN), Game.LULAV.levels)
        for (level in Game.LULAV.levels) for (seed in 1..6) {
            val rounds = lulavRounds(level, Random(seed)).map { it as LulavRound }
            assertEquals(if (level == Difficulty.BIG) 4 else 2, rounds.size)
            for (pair in rounds.chunked(2)) assertEquals(Custom.entries.toSet(), pair.map { it.custom }.toSet())
            for (round in rounds) {
                assertEquals(level == Difficulty.TEEN, round.hallel)
                val answers = round.custom.order.flatMap { way ->
                    List(3) { round.wave(way) }.also { round.rested() }
                }
                answers.dropLast(1).forEach { assertNull(it) }
                assertEquals(true, answers.last())
            }
        }
    }
}
